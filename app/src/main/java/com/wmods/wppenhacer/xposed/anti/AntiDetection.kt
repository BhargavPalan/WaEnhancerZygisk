package com.wmods.wppenhacer.xposed.anti

import android.app.ActivityManager
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.highcapable.kavaref.KavaRef.Companion.resolve
import com.wmods.wppenhacer.hook.BaseHooker
import com.wmods.wppenhacer.hook.PackageParam
import com.wmods.wppenhacer.xposed.utils.WaeLog
import java.io.File

object AntiDetection : BaseHooker() {

    /** Root/Zygisk manager packages to hide from WhatsApp's package queries. */
    private val HIDDEN_PACKAGES = setOf(
        "com.topjohnwu.magisk",
        "com.topjohnwu.magisk.oss",
        "com.kr3.kernelsu",
        "com.kr3.kernelsu.rc",
        "com.zygisknext",
        "com.rezygisk",
        "me.weyye.zygiskassistant",
        "com.wmods.wppenhacer",
        "com.wmods.wppenhacer.w4b"
    )

    /** Root indicator paths WhatsApp may check. */
    private val ROOT_PATHS = listOf(
        "/data/adb/",
        "/sbin/su",
        "/system/xbin/su",
        "/system/bin/su",
        "/system/su",
        "/system/app/Superuser.apk",
        "/data/local/su",
        "/data/local/bin/su",
        "/data/local/xbin/su",
        "/data/app/com.topjohnwu.magisk*",
        "/data/app/com.kr3.kernelsu*",
        "/cache/su",
        "/dev/su",
    )

    private const val PM_IMPL = "android.app.ApplicationPackageManager"

    private val ROOT_PREFIXES = ROOT_PATHS.map { it.trimEnd('*') }

    override fun onHook() {
        // No per-package init needed; everything happens in loadSystem/loadApp below.
    }

    /** Called in the system_server process to protect against system-level detection. */
    fun loadSystem() {
        hideBuildTags()
    }

    /** Called in the WhatsApp main process to protect against app-level detection. */
    fun loadApp(param: PackageParam, loader: ClassLoader) {
        hideDebuggableFlag(loader)
        hideInstalledPackages(loader)
        hideRootPaths()
        hideSafetyNetAndIntegrity(loader)
        hideApplicationFlags(loader)
        hideZygiskDenyList(loader)
        hideLoadedLibraries()
        hideProcessNames()
    }

    private fun packageManagerImpl(loader: ClassLoader): Class<*> =
        runCatching { Class.forName(PM_IMPL, false, loader) }.getOrNull()
            ?: PackageManager::class.java

    private fun hideBuildTags() {
        runCatching {
            val systemProperties = Class.forName("android.os.SystemProperties")
            systemProperties.resolve().firstMethodOrNull {
                name = "get"
                parameters(String::class)
            }?.hook {
                before {
                    if (args[0] == "ro.build.tags") result = "release-keys"
                }
            }
            systemProperties.resolve().firstMethodOrNull {
                name = "get"
                parameters(String::class, String::class)
            }?.hook {
                before {
                    if (args[0] == "ro.build.tags") result = "release-keys"
                }
            }
        }.onFailure { WaeLog.log("AntiDetection: could not hook SystemProperties", it) }

        runCatching {
            val field = Build::class.java.getDeclaredField("TAGS")
            field.isAccessible = true
            field.set(null, "release-keys")
        }
    }

    private fun hideDebuggableFlag(loader: ClassLoader) {
        runCatching {
            packageManagerImpl(loader).resolve().firstMethod {
                name = "getApplicationInfo"
                parameters(String::class, Int::class)
            }.hook {
                after {
                    val info = result as? ApplicationInfo ?: return@after
                    info.flags = info.flags and ApplicationInfo.FLAG_DEBUGGABLE.inv()
                }
            }
        }.onFailure { WaeLog.log("AntiDetection: could not hook debuggable flag", it) }
    }

    private fun hideInstalledPackages(loader: ClassLoader) {
        val pm = packageManagerImpl(loader)
        val hooks = listOf(
            runCatching {
                pm.resolve().firstMethod {
                    name = "getInstalledPackages"
                    parameters(Int::class)
                }.hook {
                    after { filterPackages(result) }
                }
            },
            runCatching {
                pm.resolve().firstMethod {
                    name = "getInstalledPackages"
                    parameters(Int::class, Int::class)
                }.hook {
                    after { filterPackages(result) }
                }
            },
            runCatching {
                pm.resolve().firstMethod {
                    name = "getInstalledApplications"
                    parameters(Int::class)
                }.hook {
                    after {
                        val apps = result as? MutableList<ApplicationInfo> ?: return@after
                        apps.removeAll { isHiddenPackage(it.packageName) }
                    }
                }
            }
        )
        if (hooks.all { it.isFailure }) {
            WaeLog.log("AntiDetection: could not hook installed package queries", hooks.firstOrNull()?.exceptionOrNull())
        }
    }

    private fun filterPackages(result: Any?) {
        val pkgs = result as? MutableList<PackageInfo> ?: return
        pkgs.removeAll { isHiddenPackage(it.packageName) }
    }

    private fun isHiddenPackage(packageName: String?): Boolean {
        val name = packageName?.lowercase() ?: return false
        if (packageName in HIDDEN_PACKAGES) return true
        return name.contains("magisk") || name.contains("kernelsu") ||
                name.contains("zygisk") || name.contains("supersu") ||
                name.contains("kingroot") || name.contains("root")
    }

    private fun hideRootPaths() {
        runCatching {
            File::class.java.resolve().firstMethod {
                name = "exists"
                emptyParameters()
            }.hookAll {
                before {
                    val path = (instance as? File)?.path ?: return@before
                    if (isRootPath(path)) result = false
                }
            }

            File::class.java.resolve().firstMethod {
                name = "canRead"
                emptyParameters()
            }.hookAll {
                before {
                    val path = (instance as? File)?.path ?: return@before
                    if (isRootPath(path)) result = false
                }
            }

            File::class.java.resolve().firstMethod {
                name = "listFiles"
                emptyParameters()
            }.hookAll {
                after {
                    val dir = (instance as? File) ?: return@after
                    val abs = dir.path
                    if (abs == "/data/adb" || abs == "/data" || abs.startsWith("/data/app/")) {
                        val files = result as? Array<File> ?: return@after
                        result = files.filterNot { f ->
                            val name = f.name.lowercase()
                            name.contains("magisk") || name.contains("kernelsu") ||
                                    name.contains("zygisk") || name.contains("su")
                        }.toTypedArray()
                    }
                }
            }
        }.onFailure { WaeLog.log("AntiDetection: could not hook File checks", it) }
    }

    private fun isRootPath(path: String): Boolean {
        if (path.length < 5 || path[0] != '/') return false
        if (!path.startsWith("/data/") && !path.startsWith("/system/") &&
            !path.startsWith("/sbin/") && !path.startsWith("/cache/") &&
            !path.startsWith("/dev/")
        ) return false
        for (prefix in ROOT_PREFIXES) {
            if (path.startsWith(prefix)) return true
        }
        return false
    }

    private fun hideSafetyNetAndIntegrity(loader: ClassLoader) {
        runCatching {
            val safetyNet = Class.forName("com.google.android.gms.safetynet.SafetyNet", false, loader)
            safetyNet.resolve().firstMethodOrNull {
                name = "attest"
                parameters(
                    Class.forName("com.google.android.gms.common.api.GoogleApiClient", false, loader),
                    Array<Byte>::class.java,
                    Class.forName("com.google.android.gms.safetynet.SafetyNet\$ResultCallback", false, loader),
                    Class.forName("android.os.Handler", false, loader)
                )
            }?.hook { before { result = null } }
            safetyNet.resolve().firstMethodOrNull {
                name = "attest"
                parameters(
                    Array<Byte>::class.java,
                    Class.forName("com.google.android.gms.safetynet.SafetyNet\$ResultCallback", false, loader)
                )
            }?.hook { before { result = null } }
        }.onFailure {
            // SafetyNet classes may not exist; ignore.
        }

        runCatching {
            val requestClass = Class.forName(
                "com.google.android.play.integrity.model.IntegrityTokenRequest",
                false,
                loader
            )
            requestClass.resolve().firstMethodOrNull {
                name = "builder"
                emptyParameters()
            }?.hook { before { result = null } }

            val managerClass = Class.forName(
                "com.google.android.play.integrity.IntegrityManager",
                false,
                loader
            )
            val callbackClass = Class.forName(
                "com.google.android.play.integrity.model.IntegrityTokenResponse\$ResultCallback",
                false,
                loader
            )
            managerClass.resolve().firstMethodOrNull {
                name = "requestIntegrityToken"
                parameters(requestClass, callbackClass)
            }?.hook { before { result = null } }
        }.onFailure {
            // Play Integrity classes may not exist; ignore.
        }
    }

    private fun hideApplicationFlags(loader: ClassLoader) {
        runCatching {
            packageManagerImpl(loader).resolve().firstMethod {
                name = "getApplicationInfo"
                parameters(String::class, Int::class)
            }.hookAll {
                after {
                    val info = result as? ApplicationInfo ?: return@after
                    if (isHiddenPackage(info.packageName)) {
                        info.flags = info.flags and ApplicationInfo.FLAG_DEBUGGABLE.inv()
                        info.enabled = false
                    }
                }
            }
        }.onFailure { WaeLog.log("AntiDetection: could not hook getApplicationInfo", it) }
    }

    /** Hide our module and root-management packages from package queries. */
    private fun hideZygiskDenyList(loader: ClassLoader) {
        runCatching {
            packageManagerImpl(loader).resolve().firstMethodOrNull {
                name = "getPackageInfo"
                parameters(String::class, Int::class)
            }?.hook {
                after {
                    val info = result as? PackageInfo ?: return@after
                    if (isHiddenPackage(info.packageName)) {
                        PackageManager.NameNotFoundException(info.packageName ?: "").throwToHost()
                    }
                }
            }
        }.onFailure { WaeLog.log("AntiDetection: could not hook getPackageInfo", it) }

        runCatching {
            File::class.java.resolve().firstMethod {
                name = "listFiles"
                emptyParameters()
            }.hookAll {
                after {
                    val dir = (instance as? File) ?: return@after
                    val abs = dir.absolutePath
                    if (abs == "/data/adb/modules" || abs.startsWith("/data/adb/modules/")) {
                        val files = result as? Array<File> ?: return@after
                        result = files.filterNot { f ->
                            val name = f.name.lowercase()
                            name.contains("waenhancer") || name.contains("wae_") ||
                                    name.contains("magisk") || name.contains("kernelsu") ||
                                    name.contains("zygisk")
                        }.toTypedArray()
                    }
                }
            }
        }.onFailure { WaeLog.log("AntiDetection: could not hook modules dir listing", it) }
    }

    private fun hideLoadedLibraries() {
        runCatching {
            ClassLoader::class.java.resolve().firstMethod {
                name = "findLibrary"
                parameters(String::class)
            }.hookAll {
                after {
                    val libName = args[0] as? String ?: return@after
                    if (isHiddenLibrary(libName)) result = null
                }
            }
        }.onFailure { WaeLog.log("AntiDetection: could not hook findLibrary", it) }

        runCatching {
            Runtime::class.java.resolve().firstMethodOrNull {
                name = "loadLibrary0"
                parameters(Class::class, String::class)
            }?.hook {
                before {
                    val libName = args[1] as? String ?: return@before
                    if (isHiddenLibrary(libName)) {
                        UnsatisfiedLinkError("Library not found: $libName").throwToHost()
                    }
                }
            }
        }.onFailure { WaeLog.log("AntiDetection: could not hook Runtime.loadLibrary0", it) }
    }

    private fun isHiddenLibrary(name: String): Boolean {
        val lower = name.lowercase()
        return lower.contains("wae_") || lower.contains("waenhancer") ||
                lower.contains("zygisk") || lower.contains("kernelsu")
    }

    private fun hideProcessNames() {
        runCatching {
            ActivityManager::class.java.resolve().firstMethodOrNull {
                name = "getRunningAppProcesses"
                emptyParameters()
            }?.hookAll {
                after {
                    val procs = result as? MutableList<ActivityManager.RunningAppProcessInfo> ?: return@after
                    procs.removeAll { proc ->
                        val name = proc.processName ?: ""
                        name.contains("magisk") || name.contains("kernelsu") ||
                                name.contains("zygisk") || name.contains("ksud")
                    }
                }
            }
        }.onFailure { WaeLog.log("AntiDetection: could not hook running processes", it) }
    }
}
