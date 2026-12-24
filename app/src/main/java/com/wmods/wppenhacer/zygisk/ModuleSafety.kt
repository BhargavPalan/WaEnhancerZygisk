package com.wmods.wppenhacer.zygisk

import android.util.Log
import com.wmods.wppenhacer.BuildConfig
import java.io.File

/**
 * Runtime view of the root-level bootloop guard scripts. If post-fs-data.sh
 * disabled the module after repeated incomplete boots, stay inert for the rest
 * of this boot as well.
 */
internal object ModuleSafety {
    private const val TAG = "WaEnhancer"
    private const val MODULE_DIR = "/data/adb/modules/com.wmods.wppenhacer"
    private const val SAFE_FLAG = ".wae_safe"
    private const val DISABLE_FLAG = "disable"

    fun isSafeMode(): Boolean = runCatching {
        File(MODULE_DIR, SAFE_FLAG).exists() || File(MODULE_DIR, DISABLE_FLAG).exists()
    }.getOrDefault(false)

    fun logSafeMode(packageName: String, processName: String) {
        val process = processName.ifEmpty { packageName.ifEmpty { "unknown" } }
        Log.w(
            TAG,
            "WaEnhancer ${BuildConfig.VERSION_NAME}: safe mode active; skipping hooks in $process. " +
                "Reflash the module ZIP or delete $SAFE_FLAG and $DISABLE_FLAG to reset."
        )
    }
}
