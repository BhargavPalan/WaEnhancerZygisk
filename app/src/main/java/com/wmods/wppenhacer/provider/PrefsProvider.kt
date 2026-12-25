package com.wmods.wppenhacer.provider

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import androidx.preference.PreferenceManager

class PrefsProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val context = context ?: return null
        if (!ProviderCallerGuard.isAllowed(context)) return null
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)

        return when (method) {
            METHOD_GET_ALL -> {
                val values = Bundle()
                val sets = Bundle()
                for ((key, value) in prefs.all) {
                    if (key !in HookPrefsAllowlist.PUBLIC_KEYS) continue
                    when (value) {
                        is Boolean -> values.putBoolean(key, value)
                        is Int -> values.putInt(key, value)
                        is Long -> values.putLong(key, value)
                        is Float -> values.putFloat(key, value)
                        is String -> values.putString(key, value)
                        is Set<*> -> sets.putStringArrayList(
                            key,
                            ArrayList(value.filterIsInstance<String>())
                        )
                    }
                }
                Bundle().apply {
                    putBundle(KEY_VALUES, values)
                    putBundle(KEY_SETS, sets)
                }
            }

            METHOD_GET_SECRET -> {
                val key = arg ?: return null
                if (key !in HookPrefsAllowlist.SECRET_KEYS) return null
                val value = prefs.getString(key, null) ?: return null
                Bundle().apply { putString(KEY_VALUE, value) }
            }

            else -> null
        }
    }

    override fun query(
        uri: Uri,
        projection: Array<String?>?,
        selection: String?,
        selectionArgs: Array<String?>?,
        sortOrder: String?
    ): Cursor? = null

    override fun getType(uri: Uri): String = ""

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String?>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<String?>?
    ): Int = 0

    companion object {
        const val METHOD_GET_ALL = "getAll"
        const val METHOD_GET_SECRET = "getSecret"
        const val KEY_VALUES = "values"
        const val KEY_SETS = "sets"
        const val KEY_VALUE = "value"
    }
}
