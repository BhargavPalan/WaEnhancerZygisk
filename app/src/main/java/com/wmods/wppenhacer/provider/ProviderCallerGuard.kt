package com.wmods.wppenhacer.provider

import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Binder
import android.os.Process
import com.wmods.wppenhacer.xposed.core.FeatureLoader
import java.security.MessageDigest

/** Allows only the module itself, the system server bridge, and signed WhatsApp hosts. */
internal object ProviderCallerGuard {
    // Official WhatsApp and WhatsApp Business signing certificates (Play App Signing).
    private const val WHATSAPP_CURRENT_CERT_SHA256 =
        "fb920d381bee1b2093f27dc8f13d994da629dc91887d0529b35c9a2dc4f4a6c2"
    private const val WHATSAPP_LEGACY_CERT_SHA256 =
        "3987d043d10aefaf5a8710b3671418fe57e0e19b653c9df82558feb5ffce5d44"

    private val ALLOWED_SIGNATURES = mapOf(
        FeatureLoader.PACKAGE_WPP to setOf(
            WHATSAPP_CURRENT_CERT_SHA256,
            WHATSAPP_LEGACY_CERT_SHA256
        ),
        FeatureLoader.PACKAGE_BUSINESS to setOf(
            WHATSAPP_CURRENT_CERT_SHA256,
            WHATSAPP_LEGACY_CERT_SHA256
        )
    )

    fun isAllowed(context: Context?): Boolean {
        val uid = Binder.getCallingUid()
        if (uid == Process.myUid() || uid == Process.SYSTEM_UID || uid == 0) return true
        val ctx = context ?: return false
        val packages = runCatching { ctx.packageManager.getPackagesForUid(uid) }.getOrNull()
            ?: return false
        return packages.any { packageName ->
            val expected = ALLOWED_SIGNATURES[packageName] ?: return@any false
            hasExpectedSignature(ctx, packageName, expected)
        }
    }

    private fun hasExpectedSignature(
        context: Context,
        packageName: String,
        expectedFingerprints: Set<String>
    ): Boolean {
        val packageInfo = runCatching {
            context.packageManager.getPackageInfo(
                packageName,
                PackageManager.GET_SIGNING_CERTIFICATES
            )
        }.getOrNull() ?: return false
        val signingInfo = packageInfo.signingInfo ?: return false
        val signatures = ArrayList<Signature>()
        if (signingInfo.hasMultipleSigners()) {
            signingInfo.apkContentsSigners?.let(signatures::addAll)
        } else {
            signingInfo.signingCertificateHistory?.let(signatures::addAll)
            signingInfo.apkContentsSigners?.let(signatures::addAll)
        }
        return signatures.any { fingerprint(it) in expectedFingerprints }
    }

    private fun fingerprint(signature: Signature): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(signature.toByteArray())
        val hex = "0123456789abcdef"
        return buildString(digest.size * 2) {
            for (byte in digest) {
                val value = byte.toInt() and 0xff
                append(hex[value ushr 4])
                append(hex[value and 0x0f])
            }
        }
    }
}
