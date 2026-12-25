package com.wmods.wppenhacer.xposed.bridge

import android.content.ContentProvider
import android.content.Context
import android.content.pm.ProviderInfo
import android.os.Binder
import android.os.Build
import android.os.Bundle
import android.os.Process
import androidx.core.net.toUri
import com.highcapable.kavaref.KavaRef.Companion.resolve
import com.wmods.wppenhacer.hook.BaseHooker
import com.wmods.wppenhacer.xposed.utils.WaeLog
import com.wmods.wppenhacer.BuildConfig
import com.wmods.wppenhacer.provider.PrefsProvider
import com.wmods.wppenhacer.provider.ProviderCallerGuard
import com.wmods.wppenhacer.xposed.core.FeatureLoader
import com.wmods.wppenhacer.xposed.utils.ReflectionUtils
import com.wmods.wppenhacer.xposed.utils.Utils
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

object ScopeHook : BaseHooker() {

    private const val SETTINGS_PROVIDER_CLASS = "com.android.providers.settings.SettingsProvider"

    private val pmsRef = AtomicReference<Any?>(null)
    private val settingsHooked = AtomicBoolean(false)
    private val packageNameAccessors = ConcurrentHashMap<Class<*>, (Any) -> String?>()

    @Volatile
    private var getPackagesForUidMethod: Method? = null

    @Volatile
    private var scopeErrorLogged = false

    override fun onHook() {
        when (packageName) {
            // Zygisk reports system_server as "system"
            "android", "system" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                hookService()
                hookScope()
                hookSettings()
            }
        }
    }

    private fun hookSettings() {
        runCatching {
            ContentProvider::class.java.resolve()
                .firstMethod {
                    name = "attachInfo"
                    parameters(Context::class.java, ProviderInfo::class.java)
                }.hook {
                    after {
                        val providerClass = instance.javaClass
                        if (providerClass.name != SETTINGS_PROVIDER_CLASS) return@after
                        if (!settingsHooked.compareAndSet(false, true)) return@after
                        hookSettingsProvider(providerClass)
                    }
                }
        }.onFailure { WaeLog.error(e = it) }
    }

    private fun hookSettingsProvider(providerClass: Class<*>) {
        runCatching {
            providerClass.resolve()
                .firstMethod {
                    name = "call"
                    parameters(String::class.java, String::class.java, Bundle::class.java)
                }.hook {
                    before {
                        try {
                            val method = args[0] as? String ?: return@before
                            val arg = args[1] as? String ?: return@before
                            if (method != "WaEnhancer") return@before
                            val (authority, providerMethod) = when {
                                arg == "getHookBinder" ->
                                    "hookprovider" to "getHookBinder"
                                arg == "getPrefs" ->
                                    "preferences" to PrefsProvider.METHOD_GET_ALL
                                arg.startsWith("getSecret:") ->
                                    "preferences" to PrefsProvider.METHOD_GET_SECRET
                                else -> return@before
                            }
                            val providerArg = if (providerMethod == PrefsProvider.METHOD_GET_SECRET) {
                                arg.removePrefix("getSecret:")
                            } else {
                                null
                            }

                            val ctx = instance<ContentProvider>().context ?: return@before
                            if (!ProviderCallerGuard.isAllowed(ctx)) {
                                WaeLog.debug(msg = "Wa Enhancer: blocked unauthorized settings bridge call")
                                return@before
                            }
                            WaeLog.debug(msg = "Wa Enhancer: Trying to allow blocking")
                            runCatching {
                                Binder::class.java.getMethod("allowBlockingForCurrentThread")
                                    .invoke(null)
                            }
                            result = Utils.binderLocalScope<Bundle?> {
                                val uri =
                                    "content://${BuildConfig.APPLICATION_ID}.$authority".toUri()
                                ctx.contentResolver.call(uri, providerMethod, providerArg, null)
                            }
                            runCatching {
                                Binder::class.java.getMethod("defaultBlockingForCurrentThread")
                                    .invoke(null)
                            }
                            WaeLog.debug(msg = "Wa Enhancer: Bypass Scope using Provider Settings")
                        } catch (ex: Throwable) {
                            WaeLog.error(e = ex)
                        }
                    }
                }
            WaeLog.debug(msg = "Hooked SettingsProvider call in Android System")
        }.onFailure {
            settingsHooked.set(false)
            WaeLog.error(e = it)
        }
    }

    private fun hookService() {
        runCatching {
            "android.os.ServiceManager".toClass().resolve()
                .firstMethodOrNull { name = "addService" }
                ?.hook {
                    before {
                        val service = args[0] as? String ?: return@before
                        if (service == "package") {
                            pmsRef.compareAndSet(null, args[1])
                        }
                    }
                }
        }.onFailure { WaeLog.error(e = it) }
    }

    private fun hookScope() {
        // OEMs may override shouldFilterApplication in AppsFilterImpl on API 33+
        // Thanks to frknkrc44
        val classNames = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            listOf("com.android.server.pm.AppsFilterBase", "com.android.server.pm.AppsFilterImpl")
        } else {
            listOf("com.android.server.pm.AppsFilter")
        }
        var hooked = 0
        for (className in classNames) {
            runCatching {
                val clazz = className.toClass()
                if (clazz.declaredMethods.none { it.name == "shouldFilterApplication" }) return@runCatching
                val methods = clazz.resolve().method { name = "shouldFilterApplication" }
                methods.hookAll {
                    before {
                        try {
                            if (shouldAllowVisibility(args)) result = false
                        } catch (e: Throwable) {
                            if (!scopeErrorLogged) {
                                scopeErrorLogged = true
                                WaeLog.error(msg = "Error while hooking Android System", e = e)
                            }
                        }
                    }
                }
                hooked += methods.size
            }.onFailure { WaeLog.debug(msg = "Scope hook not applied on $className: ${it.message}") }
        }
        if (hooked > 0) {
            WaeLog.debug(msg = "Hooked visibility Scope in Android System ($hooked methods)")
        } else {
            WaeLog.error(msg = "Unable to hook visibility Scope in Android System")
        }
    }

    private fun shouldAllowVisibility(args: Array<Any?>): Boolean {
        if (args.size < 4) return false
        val targetApp = getPackageNameFromPackageSettings(args[args.size - 2])
        if (targetApp != BuildConfig.APPLICATION_ID) return false

        val tiramisu = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        val callingUid = (if (tiramisu) args[1] else args[0]) as? Int ?: return false
        if (callingUid == Process.SYSTEM_UID) return false

        val callingApps = getPackagesForUid(if (tiramisu) args[0] else pmsRef.get(), callingUid)
            ?: getPackagesForUid(packageService(), callingUid)
            ?: return false
        return callingApps.any { it == FeatureLoader.PACKAGE_WPP || it == FeatureLoader.PACKAGE_BUSINESS }
    }

    private fun packageService(): Any? {
        pmsRef.get()?.let { return it }
        return runCatching {
            val globals = Class.forName("android.app.AppGlobals")
            val method = globals.getDeclaredMethod("getPackageManager")
            method.isAccessible = true
            method.invoke(null)
        }.getOrNull()?.also { pmsRef.compareAndSet(null, it) }
    }

    @Suppress("UNCHECKED_CAST")
    private fun getPackagesForUid(computer: Any?, uid: Int): Array<String>? {
        if (computer == null) return null
        return runCatching {
            Utils.binderLocalScope {
                val method = getPackagesForUidMethod
                    ?.takeIf { it.declaringClass.isInstance(computer) }
                    ?: ReflectionUtils.findMethodUsingFilter(computer.javaClass) {
                        it.name == "getPackagesForUid" && it.parameterTypes.contentEquals(arrayOf(Int::class.java))
                    }.also { getPackagesForUidMethod = it }
                ReflectionUtils.callMethod(method, computer, uid) as? Array<String>
            }
        }.getOrNull()
    }

    private fun getPackageNameFromPackageSettings(packageSettings: Any?): String? {
        if (packageSettings == null) return null
        val accessor = packageNameAccessors.getOrPut(packageSettings.javaClass) {
            resolvePackageNameAccessor(packageSettings.javaClass)
        }
        return runCatching { accessor(packageSettings) }.getOrNull()
    }

    private fun resolvePackageNameAccessor(clazz: Class<*>): (Any) -> String? {
        runCatching { clazz.getMethod("getPackageName") }.getOrNull()?.let { method ->
            method.isAccessible = true
            return { method.invoke(it) as? String }
        }
        for (fieldName in arrayOf("name", "mName")) {
            findFieldOrNull(clazz, fieldName)?.takeIf { it.type == String::class.java }?.let { field ->
                return { field.get(it) as? String }
            }
        }
        return ::parsePackageNameFromString
    }

    private fun findFieldOrNull(clazz: Class<*>, fieldName: String): Field? {
        var current: Class<*>? = clazz
        while (current != null) {
            current.declaredFields.firstOrNull { it.name == fieldName }?.let {
                it.isAccessible = true
                return it
            }
            current = current.superclass
        }
        return null
    }

    private fun parsePackageNameFromString(packageSettings: Any): String? {
        val str = packageSettings.toString()
        val startIndex = str.lastIndexOf(' ') + 1
        val endIndex = str.lastIndexOf('/')
        if (endIndex < startIndex) return null
        return str.substring(startIndex, endIndex)
    }
}
