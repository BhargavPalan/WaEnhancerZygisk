package com.wmods.wppenhacer.xposed.bridge.service

import android.content.Context
import android.os.Environment
import android.os.ParcelFileDescriptor
import androidx.preference.PreferenceManager
import com.wmods.wppenhacer.provider.ProviderCallerGuard
import com.wmods.wppenhacer.xposed.bridge.WaeIIFace
import java.io.File
import java.io.FileNotFoundException

object HookBinder : WaeIIFace.Stub() {

    @Volatile
    private var appContext: Context? = null

    fun attach(context: Context) {
        appContext = context.applicationContext
    }

    private fun policy(): BridgePathPolicy? {
        val context = appContext ?: return null
        return runCatching {
            val prefs = PreferenceManager.getDefaultSharedPreferences(context)
            val downloads = Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS
            )
            val roots = ArrayList<File>()
            context.filesDir?.let(roots::add)
            context.cacheDir?.let(roots::add)
            context.noBackupFilesDir?.let(roots::add)
            context.codeCacheDir?.let(roots::add)
            context.externalCacheDirs?.filterNotNull()?.forEach(roots::add)
            context.getExternalFilesDirs(null)?.filterNotNull()?.forEach(roots::add)

            // Themes and shared module files.
            roots += File(downloads, "WaEnhancer")

            val downloadLocal = prefs.getString("download_local", null)
                ?.takeIf { it.isNotBlank() }
                ?: "/sdcard/Download"
            roots += File(downloadLocal, "WhatsApp")

            val recordingPath = prefs.getString("call_recording_path", null)
                ?.takeIf { it.isNotBlank() }
                ?: downloads.absolutePath
            roots += File(recordingPath, "WA Call Recordings")

            val readOnlyFiles = ArrayList<File>()
            prefs.getString("wallpaper_file", null)
                ?.takeIf { it.isNotBlank() }
                ?.let { readOnlyFiles += File(it) }

            BridgePathPolicy(roots, readOnlyFiles)
        }.getOrNull()
    }

    private fun allowed(): Boolean = ProviderCallerGuard.isAllowed(appContext)

    override fun openFile(path: String, create: Boolean): ParcelFileDescriptor? {
        if (!allowed()) return null
        val file = policy()?.resolve(path, allowWrite = create) ?: return null
        if (create && !file.exists()) {
            try {
                file.createNewFile()
            } catch (_: Exception) {
                return null
            }
        }
        return try {
            val mode = if (create) {
                ParcelFileDescriptor.MODE_READ_WRITE
            } else {
                ParcelFileDescriptor.MODE_READ_ONLY
            }
            ParcelFileDescriptor.open(file, mode)
        } catch (_: FileNotFoundException) {
            null
        }
    }

    override fun createDir(path: String): Boolean {
        if (!allowed()) return false
        val file = policy()?.resolve(path, allowWrite = true) ?: return false
        return file.mkdirs() || file.isDirectory
    }

    override fun exists(path: String): Boolean {
        if (!allowed()) return false
        return policy()?.resolve(path, allowWrite = false)?.exists() == true
    }

    override fun listFiles(path: String): List<File> {
        if (!allowed()) return emptyList()
        return policy()?.resolve(path, allowWrite = false)?.listFiles()?.toList()
            ?: emptyList()
    }
}
