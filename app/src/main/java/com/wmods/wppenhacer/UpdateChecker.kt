package com.wmods.wppenhacer

import android.app.Activity
import com.wmods.wppenhacer.xposed.core.WppCore
import com.wmods.wppenhacer.xposed.core.components.AlertDialogWpp
import com.wmods.wppenhacer.xposed.utils.Utils
import com.wmods.wppenhacer.xposed.utils.WaeLog
import io.noties.markwon.Markwon
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

class UpdateChecker(private val mActivity: Activity) : Runnable {

    data class UpdateInfo(
        val tagName: String,
        val hash: String,
        val changelog: String,
        val publishedAt: String,
        val releaseUrl: String,
    )

    data class UpdateCheckResult(
        val info: UpdateInfo?,
        val failed: Boolean,
    )

    companion object {
        const val REPOSITORY = "BhargavPalan/WaEnhancerZygisk"
        const val RELEASE_PAGE_URL = "https://github.com/$REPOSITORY/releases"
        private const val LATEST_RELEASE_API =
            "https://api.github.com/repos/$REPOSITORY/releases/latest"
        private const val TAGS_API =
            "https://api.github.com/repos/$REPOSITORY/tags?per_page=100"

        private val httpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .writeTimeout(10, TimeUnit.SECONDS)
                .build()
        }

        private fun hashFromTag(tagName: String): String {
            val parts = tagName.split("-", limit = 2)
            return parts.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() } ?: tagName.trim()
        }

        fun fetchLatestReleaseInfo(): UpdateCheckResult {
            val releaseRequest = Request.Builder()
                .url(LATEST_RELEASE_API)
                .header("Accept", "application/vnd.github+json")
                .build()
            httpClient.newCall(releaseRequest).execute().use { response ->
                if (response.isSuccessful) {
                    val release = JSONObject(response.body.string())
                    val tagName = release.optString("tag_name", "").trim()
                    if (tagName.isNotEmpty()) {
                        return UpdateCheckResult(
                            info = UpdateInfo(
                                tagName = tagName,
                                hash = hashFromTag(tagName),
                                changelog = release.optString("body", "No changelog available.").trim(),
                                publishedAt = release.optString("published_at", ""),
                                releaseUrl = release.optString("html_url", "").trim()
                                    .takeIf { it.isNotEmpty() } ?: RELEASE_PAGE_URL,
                            ),
                            failed = false,
                        )
                    }
                } else if (response.code != 404) {
                    return UpdateCheckResult(null, failed = true)
                }
            }

            // Repositories that publish tags without a GitHub Release still support updates.
            val tagsRequest = Request.Builder()
                .url(TAGS_API)
                .header("Accept", "application/vnd.github+json")
                .build()
            httpClient.newCall(tagsRequest).execute().use { response ->
                if (!response.isSuccessful) return UpdateCheckResult(null, failed = true)
                val tags = JSONArray(response.body.string())
                val names = ArrayList<String>(tags.length())
                for (i in 0 until tags.length()) {
                    val name = tags.optJSONObject(i)?.optString("name", "")?.trim().orEmpty()
                    if (name.isNotEmpty()) names.add(name)
                }
                val tagName = selectLatestTag(names)
                    ?: return UpdateCheckResult(null, failed = false)
                return UpdateCheckResult(
                    info = UpdateInfo(
                        tagName = tagName,
                        hash = hashFromTag(tagName),
                        changelog = "",
                        publishedAt = "",
                        releaseUrl = RELEASE_PAGE_URL,
                    ),
                    failed = false,
                )
            }
        }

        private fun normalizeTag(tag: String): String =
            tag.trim().removePrefix("v").removePrefix("V")

        private fun compareVersions(a: String, b: String): Int {
            val pa = normalizeTag(a).substringBefore("-").substringBefore("+")
                .split(".").map { it.toIntOrNull() ?: 0 }
            val pb = normalizeTag(b).substringBefore("-").substringBefore("+")
                .split(".").map { it.toIntOrNull() ?: 0 }
            for (i in 0 until maxOf(pa.size, pb.size)) {
                val diff = pa.getOrElse(i) { 0 } - pb.getOrElse(i) { 0 }
                if (diff != 0) return diff
            }
            return 0
        }

        private fun isVersionTag(name: String): Boolean {
            val normalized = normalizeTag(name)
            return normalized.isNotEmpty() && normalized[0].isDigit()
        }

        private fun selectLatestTag(names: List<String>): String? {
            var latest: String? = null
            for (name in names) {
                if (!isVersionTag(name)) continue
                if (latest == null || compareVersions(name, latest) > 0) latest = name
            }
            return latest
        }

        fun isNewerVersion(tagName: String): Boolean {
            val normalized = normalizeTag(tagName)
            val parts = normalized.split("-", limit = 2)
            val tagVersion = parts[0].trim()
            val tagHash = parts.getOrNull(1)?.trim().orEmpty()
            val cmp = compareVersions(tagVersion, BuildConfig.VERSION_NAME)
            if (cmp > 0) return true
            if (cmp < 0) return false
            if (tagHash.isEmpty()) return false
            val installedHash = BuildConfig.GIT_COMMIT
            if (installedHash.isNotEmpty()) {
                return !(tagHash.startsWith(installedHash, ignoreCase = true) ||
                        installedHash.startsWith(tagHash, ignoreCase = true))
            }
            return !BuildConfig.VERSION_NAME.lowercase().contains(tagHash.lowercase())
        }
    }

    override fun run() {
        try {
            val info = fetchLatestReleaseInfo().info ?: return
            if (info.hash.isBlank()) return

            val isIgnored = WppCore.getPrivString("ignored_version", "") == info.hash
            if (isNewerVersion(info.tagName) && !isIgnored) {
                mActivity.runOnUiThread {
                    showUpdateDialog(info)
                }
            }
        } catch (e: Exception) {
            WaeLog.log(e)
        }
    }

    private fun showUpdateDialog(info: UpdateInfo) {
        try {
            val markwon = Markwon.create(mActivity)
            val dialog = AlertDialogWpp(mActivity)

            val formattedDate = formatPublishedDate(info.publishedAt)

            val message = buildString {
                append("**Version:** `").append(info.tagName).append("`\n")
                if (formattedDate.isNotEmpty()) {
                    append("**Released:** ").append(formattedDate).append("\n")
                }
                if (info.changelog.isNotEmpty()) {
                    append("\n### What's New\n\n").append(info.changelog)
                }
                append("\n\n[View Release](").append(info.releaseUrl).append(")")
            }

            dialog.setTitle("New Update Available!")
            dialog.setMessage(markwon.toMarkdown(message))
            dialog.setNegativeButton("Ignore") { dialog, _ ->
                WppCore.setPrivString("ignored_version", info.hash)
                dialog.dismiss()
            }
            dialog.setPositiveButton("Update Now") { dialog, _ ->
                Utils.openLink(mActivity, info.releaseUrl)
                dialog.dismiss()
            }
            dialog.show()
        } catch (e: Exception) {
            WaeLog.log(e)
        }
    }

    private fun formatPublishedDate(isoDate: String?): String {
        if (isoDate.isNullOrEmpty()) return ""

        return try {
            val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            val date = isoFormat.parse(isoDate)
            if (date != null) {
                val displayFormat = SimpleDateFormat("MMM dd, yyyy", Locale.US)
                displayFormat.format(date)
            } else ""
        } catch (e: Exception) {
            WaeLog.log(e)
            ""
        }
    }
}
