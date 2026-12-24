package com.wmods.wppenhacer.xposed.utils

import android.util.Log

/** Logging facade used by the hook layer and features. */
object WaeLog {
    private const val TAG = "WaEnhancer"

    @JvmStatic
    fun log(obj: Any?) {
        if (obj is Throwable) {
            error(obj.message ?: obj.javaClass.name, obj)
        } else {
            info(obj.toString())
        }
    }

    @JvmStatic
    fun log(message: String, throwable: Throwable? = null) {
        if (throwable != null) error(message, throwable) else info(message)
    }

    @JvmStatic
    fun info(msg: String, e: Throwable? = null) {
        if (e != null) Log.i(TAG, msg, e) else Log.i(TAG, msg)
    }

    @JvmStatic
    fun debug(msg: String, e: Throwable? = null) {
        if (e != null) Log.d(TAG, msg, e) else Log.d(TAG, msg)
    }

    @JvmStatic
    fun warn(msg: String = "", e: Throwable? = null) {
        if (e != null) Log.w(TAG, msg, e) else Log.w(TAG, msg)
    }

    @JvmStatic
    fun error(msg: String = "", e: Throwable? = null) {
        if (e != null) Log.e(TAG, msg, e) else Log.e(TAG, msg)
    }

    @JvmStatic
    fun error(e: Throwable) {
        error(e.message ?: e.javaClass.name, e)
    }
}
