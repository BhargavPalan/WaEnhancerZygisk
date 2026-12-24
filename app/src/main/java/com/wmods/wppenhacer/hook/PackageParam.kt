@file:Suppress("unused", "UNCHECKED_CAST")

package com.wmods.wppenhacer.hook

import android.app.Application
import android.content.Context
import android.content.res.AssetManager
import android.content.res.Resources
import com.highcapable.kavaref.resolver.base.MemberResolver
import com.wmods.wppenhacer.BuildConfig
import java.io.File
import java.lang.reflect.Executable
import java.lang.reflect.Member

/** Runtime environment shared by all hook classes in the injected process. */
object HookEnv {
    @Volatile
    var classLoader: ClassLoader? = null
    @Volatile
    var packageName: String = ""
    @Volatile
    var processName: String = ""
    @Volatile
    var application: Application? = null
    @Volatile
    var moduleApkPath: String? = null
    @Volatile
    var hostEnvironment: Boolean = false

    private val injectedAssetManagers = java.util.Collections.synchronizedSet(
        java.util.Collections.newSetFromMap(java.util.IdentityHashMap<AssetManager, Boolean>())
    )

    private fun claimAssetManager(assets: AssetManager): Boolean = injectedAssetManagers.add(assets)

    private fun releaseAssetManager(assets: AssetManager) {
        injectedAssetManagers.remove(assets)
    }

    fun resolveModuleApkPath(): String? {
        moduleApkPath?.let { return it }
        val ctx = application ?: return null
        return runCatching {
            val info = ctx.packageManager.getApplicationInfo(BuildConfig.APPLICATION_ID, 0)
            info.sourceDir?.takeIf { File(it).isFile }
        }.onFailure {
            HookBridge.logWarn("Failed to resolve installed module APK path: ${it.message}")
        }.getOrNull()?.also { moduleApkPath = it }
    }

    /** Adds the installed module APK to [assets] once and returns whether it is available. */
    fun injectModuleResources(assets: AssetManager): Boolean {
        val path = resolveModuleApkPath() ?: return false
        if (!claimAssetManager(assets)) return true
        return try {
            val method = AssetManager::class.java.getDeclaredMethod("addAssetPath", String::class.java)
            method.isAccessible = true
            method.invoke(assets, path)
            true
        } catch (th: Throwable) {
            releaseAssetManager(assets)
            HookBridge.logError("Failed to inject module resources into AssetManager", th)
            false
        }
    }
}

/**
 * Minimal PackageParam replacement for the hook DSL.
 * Provides the implicit receiver for hook DSL calls across the module.
 */
open class PackageParam {
    val hostClassLoader: ClassLoader? get() = HookEnv.classLoader
    val packageName: String get() = HookEnv.packageName
    val processName: String get() = HookEnv.processName

    // ---- hook DSL on KavaRef MemberResolver ----

    fun MemberResolver<*, *, *>.hook(priority: HookPriority = HookPriority.DEFAULT): HookCreator.ClassicMemberHooker =
        hookExecutable(self as Executable, priority)

    fun MemberResolver<*, *, *>.hook(
        priority: HookPriority = HookPriority.DEFAULT,
        hooker: HookCreator.ClassicMemberHooker.() -> Unit,
    ): HookCreator.ClassicMemberHooker.Handle {
        val h = hookExecutable(self as Executable, priority)
        h.apply(hooker)
        return h.handle
    }

    fun MemberResolver<*, *, *>.hookAll(priority: HookPriority = HookPriority.DEFAULT): HookCreator.ClassicMemberHooker =
        hook(priority)

    fun MemberResolver<*, *, *>.hookAll(
        priority: HookPriority = HookPriority.DEFAULT,
        hooker: HookCreator.ClassicMemberHooker.() -> Unit,
    ): HookCreator.ClassicMemberHooker.Handle = hook(priority, hooker)

    fun Collection<MemberResolver<*, *, *>>.hookAll(
        priority: HookPriority = HookPriority.DEFAULT,
    ): HookCreator.ClassicMemberHooker = hookExecutables(
        mapNotNull { it.self as? Executable },
        priority
    )

    fun Collection<MemberResolver<*, *, *>>.hookAll(
        priority: HookPriority = HookPriority.DEFAULT,
        hooker: HookCreator.ClassicMemberHooker.() -> Unit,
    ): HookCreator.ClassicMemberHooker.Handle {
        val h = hookAll(priority)
        h.apply(hooker)
        return h.handle
    }

    // ---- hook DSL on raw java.lang.reflect.Member (Method / Constructor) ----

    fun Member.hook(priority: HookPriority = HookPriority.DEFAULT): HookCreator.ClassicMemberHooker =
        hookExecutable(this as Executable, priority)

    fun Member.hook(
        priority: HookPriority = HookPriority.DEFAULT,
        hooker: HookCreator.ClassicMemberHooker.() -> Unit,
    ): HookCreator.ClassicMemberHooker.Handle {
        val h = hookExecutable(this as Executable, priority)
        h.apply(hooker)
        return h.handle
    }

    fun Member.hookAll(priority: HookPriority = HookPriority.DEFAULT): HookCreator.ClassicMemberHooker =
        hook(priority)

    fun Member.hookAll(
        priority: HookPriority = HookPriority.DEFAULT,
        hooker: HookCreator.ClassicMemberHooker.() -> Unit,
    ): HookCreator.ClassicMemberHooker.Handle = hook(priority, hooker)

    private fun hookExecutable(executable: Executable, priority: HookPriority): HookCreator.ClassicMemberHooker =
        HookCreator.ClassicMemberHooker(executable, priority)

    private fun hookExecutables(executables: List<Executable>, priority: HookPriority): HookCreator.ClassicMemberHooker =
        HookCreator.ClassicMemberHooker(executables, priority)

    // ---- class loading helpers ----

    fun String.toClass(loader: ClassLoader? = hostClassLoader, initialize: Boolean = false): Class<*> =
        Class.forName(this, initialize, loader ?: HookEnv.classLoader ?: javaClass.classLoader)

    fun String.toClassOrNull(loader: ClassLoader? = hostClassLoader, initialize: Boolean = false): Class<*>? =
        runCatching { toClass(loader, initialize) }.getOrNull()

}

abstract class BaseHooker : PackageParam() {
    abstract fun onHook()
}

// ---- Module resource injection ----

fun Resources.injectModuleResources() {
    HookEnv.injectModuleResources(assets)
}

fun Context.injectModuleResources() {
    HookEnv.injectModuleResources(resources.assets)
}
