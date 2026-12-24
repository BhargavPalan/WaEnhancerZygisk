package com.wmods.wppenhacer.zygisk

import android.app.Application
import android.app.Instrumentation
import android.os.Build
import android.view.Window
import android.view.WindowManager
import com.highcapable.kavaref.KavaRef.Companion.resolve
import com.v7878.zygisk.ZygoteLoader
import com.wmods.wppenhacer.App
import com.wmods.wppenhacer.BuildConfig
import com.wmods.wppenhacer.hook.HookBridge
import com.wmods.wppenhacer.hook.HookEnv
import com.wmods.wppenhacer.hook.PackageParam
import com.wmods.wppenhacer.hook.injectModuleResources
import com.wmods.wppenhacer.xposed.AntiUpdater
import com.wmods.wppenhacer.xposed.anti.AntiDetection
import com.wmods.wppenhacer.xposed.bridge.ScopeHook
import com.wmods.wppenhacer.xposed.core.FeatureLoader
import com.wmods.wppenhacer.xposed.core.patch.GlobalResourceHooker
import com.wmods.wppenhacer.xposed.downgrade.Patch
import com.wmods.wppenhacer.xposed.utils.WaeLog
import org.lsposed.hiddenapibypass.HiddenApiBypass

/**
 * ZygoteLoader entry point for the WaEnhancer Zygisk module.
 *
 * The module classes are loaded by ZygoteLoader before process specialization;
 * premain() runs before specialization and main() after specialization.
 */
object ZygiskEntry {

    private const val PACKAGE_WPP = FeatureLoader.PACKAGE_WPP
    private const val PACKAGE_BUSINESS = FeatureLoader.PACKAGE_BUSINESS
    private const val PACKAGE_SYSTEM = "android"

    @JvmStatic
    fun premain() {
        // Nothing to prepare before process specialization; module classes are loaded by ZygoteLoader.
    }

    @JvmStatic
    fun main() {
        forcePanamaArtVersion()
        try {
            HiddenApiBypass.addHiddenApiExemptions("L")
        } catch (_: Throwable) {
        }
        val packageName = runCatching { ZygoteLoader.getPackageName() }.getOrDefault("")
        val processName = runCatching { ZygoteLoader.getProcessName() }.getOrDefault("")
        HookEnv.packageName = packageName
        HookEnv.processName = processName

        if (ModuleSafety.isSafeMode()) {
            ModuleSafety.logSafeMode(packageName, processName)
            return
        }

        val process = processName.ifEmpty { packageName.ifEmpty { "unknown" } }
        WaeLog.log("WaEnhancer ${BuildConfig.VERSION_NAME} starting in $process")

        if (packageName == PACKAGE_SYSTEM) {
            installSystemServerHooks()
            return
        }
        if (packageName != PACKAGE_WPP && packageName != PACKAGE_BUSINESS) return

        HookBridge.installZygisk { pkg, classLoader ->
            onPackageReady(pkg, classLoader)
        }
    }

    /**
     * Some Android 16 images expose the Java classes PanamaPort uses to detect newer ART
     * releases, causing it to select an ART 17 layout on an Android 16 runtime. Keep the
     * version selection accurate before any other PanamaPort class is initialized.
     */
    private fun forcePanamaArtVersion() {
        try {
            val sdk = Build.VERSION.SDK_INT
            if (sdk != 36) return
            // Newer ART images with the updated field layout are detected as A17 QPR2 by
            // PanamaPort through javax.crypto.KEM; leave those alone.
            if (runCatching { Class.forName("javax.crypto.KEM") }.isSuccess) return
            // Android 16 QPR/future-API runtimes may expose Java 22+ classes such as
            // MemoryLayout/ToDecimal without the matching ART field layout. Check the
            // Android 16 API markers first.
            val hasGatherer = runCatching { Class.forName("java.util.stream.Gatherer") }.isSuccess
            val target = if (hasGatherer) 11 else 10
            val field = Class.forName("com.v7878.unsafe.ArtVersion").getDeclaredField("ART_INDEX")
            field.isAccessible = true
            if (field.getInt(null) != target) {
                field.setInt(null, target)
            }
        } catch (_: Throwable) {
        }
    }

    private fun installSystemServerHooks() {
        HookEnv.hostEnvironment = true
        HookEnv.classLoader = resolveSystemServerClassLoader()
        HookBridge.installSystem()
        runCatching { AntiDetection.loadSystem() }
            .onFailure { HookBridge.logError("AntiDetection.loadSystem (system) failed", it) }
        runCatching { Patch.onHook() }
            .onFailure { HookBridge.logError("System Patch hooks failed", it) }
        runCatching { ScopeHook.onHook() }
            .onFailure { HookBridge.logError("ScopeHook failed", it) }
    }

    private fun resolveSystemServerClassLoader(): ClassLoader? {
        runCatching {
            val zygoteInit = Class.forName("com.android.internal.os.ZygoteInit")
            val method = zygoteInit.getDeclaredMethod("getOrCreateSystemServerClassLoader")
            method.isAccessible = true
            val loader = method.invoke(null) as? ClassLoader
            if (loader != null) return loader
        }
        return runCatching { Thread.currentThread().contextClassLoader }.getOrNull()
            ?: ClassLoader.getSystemClassLoader()
    }

    private fun onPackageReady(packageName: String, classLoader: ClassLoader) {
        if (packageName != PACKAGE_WPP && packageName != PACKAGE_BUSINESS) return
        if (HookEnv.hostEnvironment) return
        val processName = runCatching { ZygoteLoader.getProcessName() }.getOrDefault(packageName)
        HookEnv.classLoader = classLoader
        HookEnv.packageName = packageName
        HookEnv.processName = processName
        HookEnv.hostEnvironment = true

        // Process-wide, low-risk hooks.
        runCatching { AntiDetection.loadSystem() }
            .onFailure { HookBridge.logError("AntiDetection.loadSystem failed", it) }

        runCatching { AntiUpdater.onHook() }
            .onFailure { HookBridge.logError("AntiUpdater hook failed", it) }

        val isMainProcess = processName == packageName
        if (!isMainProcess) return

        // The business build only targets WhatsApp Business; the regular build only targets WhatsApp.
        if (packageName == PACKAGE_WPP && !App.isOriginalPackage) return

        runCatching { GlobalResourceHooker().onHook() }
            .onFailure { HookBridge.logError("GlobalResourceHooker failed", it) }

        runCatching { installAppHooks() }
            .onFailure { HookBridge.logError("Failed to install app hooks", it) }
    }

    private fun installAppHooks() {
        with(PackageParam()) {
            // Hook the secure flag toggles (same behavior as the old entry).
            Window::class.resolve().firstMethod {
                name = "setFlags"
                parameters(Int::class, Int::class)
            }.hook {
                before {
                    args[0] = (args[0] as Int) and WindowManager.LayoutParams.FLAG_SECURE.inv()
                    args[1] = (args[1] as Int) and WindowManager.LayoutParams.FLAG_SECURE.inv()
                }
            }
            Window::class.resolve().firstMethod {
                name = "addFlags"
                parameters(Int::class)
            }.hook {
                before {
                    val newFlags = (args[0] as Int) and WindowManager.LayoutParams.FLAG_SECURE.inv()
                    args[0] = newFlags
                    if (newFlags == 0) result = null
                }
            }

            Instrumentation::class.resolve().firstMethod {
                name = "callApplicationOnCreate"
                parameters(Application::class)
            }.hook {
                before {
                    val application = args[0] as? Application ?: return@before
                    startFeatures(application)
                }
            }
        }
    }

    private fun startFeatures(application: Application) {
        if (HookEnv.application != null) return
        HookEnv.application = application
        runCatching { HookEnv.resolveModuleApkPath() }
            .onFailure { HookBridge.logError("Failed to resolve module APK path", it) }
        runCatching { application.injectModuleResources() }
            .onFailure { HookBridge.logError("Failed to inject module resources", it) }
        val loader = HookEnv.classLoader ?: application.classLoader
        FeatureLoader.start(loader, application, application.applicationInfo.sourceDir)
        // Install anti-detection after FeatureLoader has created the module Context; the
        // package-query hooks intentionally hide com.wmods.wppenhacer from the host.
        runCatching { AntiDetection.loadApp(PackageParam(), loader) }
            .onFailure { HookBridge.logError("AntiDetection.loadApp failed", it) }
    }
}
