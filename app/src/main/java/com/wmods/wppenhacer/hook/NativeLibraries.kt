package com.wmods.wppenhacer.hook

import android.os.Build
import com.wmods.wppenhacer.BuildConfig
import java.io.File

/**
 * Loads the module's bundled JNI libraries inside the host process.
 *
 * ZygoteLoader's attachNativeLibs points the module class loader at
 * /proc/self/fd/<module-dir>/lib/<abi>, but zygote closes that descriptor during
 * specialization, so System.loadLibrary cannot resolve the libraries afterwards.
 * Fall back to the installed module APK, whose uncompressed native libraries are
 * readable by the host process through the standard linker zip support.
 */
object NativeLibraries {
    private val SUPPORTED_ABIS = setOf("arm64-v8a", "armeabi-v7a", "x86_64", "x86")

    @JvmStatic
    fun load(name: String) {
        var failure: Throwable? = null
        try {
            System.loadLibrary(name)
            return
        } catch (e: Throwable) {
            failure = e
        }

        val apk = HookEnv.resolveModuleApkPath()
        if (apk != null) {
            val abis = (listOf(Build.SUPPORTED_ABIS.firstOrNull()) + Build.SUPPORTED_ABIS.toList())
                .filterNotNull()
                .filter { it in SUPPORTED_ABIS }
                .distinct()
            for (abi in abis) {
                val zipPath = "$apk!/lib/$abi/lib$name.so"
                try {
                    System.load(zipPath)
                    return
                } catch (e: Throwable) {
                    failure = e
                }
            }
            val nativeDir = runCatching {
                HookEnv.application?.packageManager
                    ?.getApplicationInfo(BuildConfig.APPLICATION_ID, 0)
                    ?.nativeLibraryDir
            }.getOrNull()
            if (!nativeDir.isNullOrEmpty()) {
                val direct = File(nativeDir, "lib$name.so")
                if (direct.isFile) {
                    try {
                        System.load(direct.absolutePath)
                        return
                    } catch (e: Throwable) {
                        failure = e
                    }
                }
            }
        }
        throw UnsatisfiedLinkError("Unable to load lib$name.so").also {
            if (failure != null) it.initCause(failure)
        }
    }
}
