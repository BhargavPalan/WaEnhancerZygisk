package com.wmods.wppenhacer.hook

import android.os.Build
import com.highcapable.kavaref.resolver.processor.MemberProcessor
import org.lsposed.hiddenapibypass.HiddenApiBypass
import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.Method

/**
 * KavaRef member resolver that uses HiddenApiBypass so hidden Android APIs can be looked up.
 * Adapted from YukiHook's AndroidHiddenApiBypassResolver (Apache-2.0).
 */
class AndroidHiddenApiBypassResolver : MemberProcessor.Resolver() {
    override fun <T : Any> getDeclaredFields(declaringClass: Class<T>): List<Field> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            HiddenApiBypass.getStaticFields(declaringClass) + HiddenApiBypass.getInstanceFields(declaringClass)
        } else {
            super.getDeclaredFields(declaringClass)
        }

    override fun <T : Any> getDeclaredConstructors(declaringClass: Class<T>): List<Constructor<T>> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            HiddenApiBypass.getDeclaredMethods(declaringClass).filterIsInstance<Constructor<T>>().toList()
        } else {
            super.getDeclaredConstructors(declaringClass)
        }

    override fun <T : Any> getDeclaredMethods(declaringClass: Class<T>): List<Method> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            HiddenApiBypass.getDeclaredMethods(declaringClass).filterIsInstance<Method>().toList()
        } else {
            super.getDeclaredMethods(declaringClass)
        }
}
