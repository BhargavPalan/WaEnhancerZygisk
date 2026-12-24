package com.wmods.wppenhacer.provider

import android.content.Context
import android.os.Binder
import android.os.Process
import com.wmods.wppenhacer.xposed.core.FeatureLoader

/** Allows only the module itself, the system server bridge, and WhatsApp hosts. */
internal object ProviderCallerGuard {
    private val ALLOWED_HOST_PACKAGES = setOf(
        FeatureLoader.PACKAGE_WPP,
        FeatureLoader.PACKAGE_BUSINESS,
    )

    fun isAllowed(context: Context?): Boolean {
        val uid = Binder.getCallingUid()
        if (uid == Process.myUid() || uid == Process.SYSTEM_UID || uid == 0) return true
        val ctx = context ?: return false
        val packages = runCatching { ctx.packageManager.getPackagesForUid(uid) }.getOrNull()
            ?: return false
        return packages.any { it in ALLOWED_HOST_PACKAGES || it == ctx.packageName }
    }
}
