package com.wmods.wppenhacer.xposed.core.patch

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.AssetManager
import android.content.res.Resources
import com.highcapable.kavaref.KavaRef.Companion.asResolver
import com.highcapable.kavaref.KavaRef.Companion.resolve
import com.wmods.wppenhacer.hook.HookEnv
import com.wmods.wppenhacer.hook.HookStatus
import com.wmods.wppenhacer.hook.AndroidHiddenApiBypassResolver
import com.wmods.wppenhacer.hook.BaseHooker
import com.wmods.wppenhacer.hook.injectModuleResources
import com.wmods.wppenhacer.xposed.utils.WaeLog

class GlobalResourceHooker : BaseHooker() {

    @SuppressLint("DiscouragedPrivateApi")
    private fun injectIntoAssetManager(assetManager: AssetManager) {
        if (!HookStatus.isHostEnvironment) {
            WaeLog.error("You can only inject module resources in Zygisk environment")
            return
        }

        val pathToInject = HookEnv.resolveModuleApkPath() ?: return
        if (!HookEnv.claimAssetManager(assetManager)) return

        runCatching {
            assetManager.asResolver()
                .processor(AndroidHiddenApiBypassResolver())
                .optional(silent = true)
                .firstMethodOrNull {
                    name = "addAssetPath"
                    parameters(String::class)
                }?.invoke(pathToInject)
        }.onFailure {
            HookEnv.releaseAssetManager(assetManager)
            WaeLog.error("Failed to inject module resources into [$assetManager]", it)
        }
    }

    private fun assetsOf(resourcesImplClass: Class<*>, resourcesImpl: Any): AssetManager? =
        runCatching {
            resourcesImplClass.getDeclaredMethod("getAssets").apply { isAccessible = true }
                .invoke(resourcesImpl) as? AssetManager
        }.getOrNull()

    override fun onHook() {
        val resourcesImplClass = "android.content.res.ResourcesImpl".toClass()
        resourcesImplClass.resolve().constructor {}.hookAll {
            after {
                val assetManager = args.firstOrNull { it is AssetManager } as? AssetManager
                    ?: assetsOf(resourcesImplClass, instance)
                if (assetManager != null) {
                    injectIntoAssetManager(assetManager)
                } else {
                    WaeLog.error("AssetManager not found in ResourcesImpl arguments")
                }
            }
        }

        "android.content.res.Resources".toClass().resolve().constructor {}.hookAll {
            after {
                var assetManager: AssetManager? = null
                for (arg in args) {
                    if (arg is AssetManager) {
                        assetManager = arg
                        break
                    }
                }
                if (assetManager != null) {
                    injectIntoAssetManager(assetManager)
                }
            }
        }

        "android.app.ResourcesManager".toClassOrNull()?.resolve()?.apply {
            firstMethod {
                name = "getResources"
            }.hook {
                after {
                    (result as? Resources)?.injectModuleResources()
                }
            }
        }

        "android.app.ContextImpl".toClass().resolve().optional(silent = true).apply {
            firstMethodOrNull {
                name = "createResources"
            }?.hook {
                after {
                    (result as? Resources)?.injectModuleResources()
                }
            }
            firstMethodOrNull {
                name = "setResources"
            }?.hook {
                after {
                    (args[0] as? Resources)?.injectModuleResources()
                }
            }
            firstMethodOrNull {
                name = "createApplicationContext"
            }?.hook {
                after {
                    (result as? Context)?.injectModuleResources()
                }
            }
            firstMethodOrNull {
                name = "createConfigurationContext"
            }?.hook {
                after {
                    (result as? Context)?.injectModuleResources()
                }
            }
            firstMethodOrNull {
                name = "createDisplayContext"
            }?.hook {
                after {
                    (result as? Context)?.injectModuleResources()
                }
            }
            firstMethodOrNull {
                name = "createActivityContext"
            }?.hook {
                after {
                    (result as? Context)?.injectModuleResources()
                }
            }
        }
    }
}