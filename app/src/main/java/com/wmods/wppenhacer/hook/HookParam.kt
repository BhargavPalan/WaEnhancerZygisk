@file:Suppress("unused")

package com.wmods.wppenhacer.hook

import android.os.Bundle
import java.lang.reflect.Executable
import java.lang.reflect.Method
import java.util.ArrayDeque

enum class HookPriority {
    HIGHEST, HIGH, DEFAULT, LOW, LOWEST
}

/**
 * Invocation context passed to before/after/intercept callbacks.
 *
 * Arguments are materialized lazily so hooks that only read the result or instance
 * do not allocate an argument array on every call.
 */
class HookParam internal constructor(
    val executable: Executable,
    private val chain: HookChain?,
    initialArgs: Array<Any?>?,
    val dataExtra: Bundle,
) {
    private var cachedArgs: Array<Any?>? = initialArgs
    private var argsAccessed: Boolean = initialArgs != null

    var args: Array<Any?>
        get() {
            argsAccessed = true
            return cachedArgs ?: run {
                val c = chain ?: error("No invocation chain")
                Array(c.argCount) { c.arg(it) }.also { cachedArgs = it }
            }
        }
        set(value) {
            cachedArgs = value
            argsAccessed = true
        }

    internal fun hasAccessedArgs(): Boolean = argsAccessed

    var result: Any? = null
        set(value) {
            field = value
            resultSet = true
        }

    internal var resultSet: Boolean = false
    internal var hostThrowable: Throwable? = null

    val method: Method
        get() = executable as? Method ?: error("The current member is not a Method.")

    val instance: Any
        get() = instanceOrNull ?: error("The invocation instance is null (static method?), use instanceOrNull.")

    val instanceOrNull: Any? get() = chain?.thisObject

    inline fun <reified T> instance(): T = instance as T
    inline fun <reified T> instanceOrNull(): T? = instanceOrNull as? T

    fun invokeOriginal(vararg args: Any?): Any? {
        val c = chain ?: error("No invocation chain")
        val targetArgs = if (args.isEmpty()) this.args else Array(args.size) { args[it] }
        return c.invokeOriginal(targetArgs)
    }

    fun Throwable.throwToHost() {
        hostThrowable = this
    }
}

/**
 * Minimal hook creator object kept for source compatibility with existing hook code.
 */
object HookCreator {
    open class MemberHooker<T> {
        open inner class Handle {
            open fun remove(callback: (Boolean) -> Unit = {}) {
                callback(false)
            }
        }
    }

    class ClassicMemberHooker internal constructor(
        private val targets: List<Executable>,
        val priority: HookPriority = HookPriority.DEFAULT,
    ) : MemberHooker<HookParam>() {

        internal constructor(
            target: Executable,
            priority: HookPriority = HookPriority.DEFAULT,
        ) : this(listOf(target), priority)

        private var beforeCallback: (HookParam.() -> Unit)? = null
        private var afterCallback: (HookParam.() -> Unit)? = null
        private var interceptCallback: (HookParam.() -> Any?)? = null
        private val dataExtraPool = ThreadLocal.withInitial { ArrayDeque<Bundle>() }

        @Volatile
        private var active = true

        @Volatile
        private var installed = false

        inner class Handle internal constructor() : MemberHooker<HookParam>.Handle() {
            override fun remove(callback: (Boolean) -> Unit) {
                val wasActive = active
                active = false
                callback(wasActive)
            }
        }

        val handle: Handle = Handle()

        fun before(callback: HookParam.() -> Unit) {
            beforeCallback = callback
            ensureInstalled()
        }

        fun after(callback: HookParam.() -> Unit) {
            afterCallback = callback
            ensureInstalled()
        }

        fun intercept(callback: HookParam.() -> Any?) {
            interceptCallback = callback
            ensureInstalled()
        }

        fun intercept(value: Any? = null) = intercept { value }

        fun replaceAny(callback: HookParam.() -> Any?) = intercept(callback)
        fun replaceUnit(callback: HookParam.() -> Unit) = intercept { callback(); null }

        private fun acquireDataExtra(): Bundle = dataExtraPool.get().pollLast() ?: Bundle()

        private fun releaseDataExtra(data: Bundle) {
            data.clear()
            val pool = dataExtraPool.get()
            if (pool.size < 8) pool.addLast(data)
        }

        private fun ensureInstalled() {
            if (installed) return
            synchronized(this) {
                if (installed) return
                installed = true
                for (target in targets) {
                    try {
                        HookBridge.hook(target, HookInterceptor { chain -> onIntercept(target, chain) })
                    } catch (th: Throwable) {
                        HookBridge.logError("Failed to hook $target", th)
                    }
                }
            }
        }

        private fun onIntercept(target: Executable, chain: HookChain): Any? {
            if (!active) return chain.proceed()
            val dataExtra = acquireDataExtra()
            try {
                interceptCallback?.let { callback ->
                    val param = HookParam(target, chain, null, dataExtra)
                    var failure: Throwable? = null
                    try {
                        val value = callback(param)
                        param.hostThrowable?.let { throw it }
                        return value
                    } catch (th: Throwable) {
                        failure = th
                    }
                    param.hostThrowable?.let { throw it }
                    HookBridge.logError("intercept callback failed for $target", failure)
                    return if (param.hasAccessedArgs()) chain.proceed(param.args) else chain.proceed()
                }

                val before = beforeCallback
                var beforeParam: HookParam? = null
                if (before != null) {
                    val param = HookParam(target, chain, null, dataExtra)
                    beforeParam = param
                    try {
                        before(param)
                    } catch (th: Throwable) {
                        if (param.hostThrowable == null) {
                            HookBridge.logError("before callback failed for $target", th)
                        }
                    }
                    param.hostThrowable?.let { throw it }
                    if (param.resultSet) return param.result
                }

                val originalResult = if (beforeParam != null && beforeParam.hasAccessedArgs()) {
                    chain.proceed(beforeParam.args)
                } else {
                    chain.proceed()
                }

                val after = afterCallback
                if (after != null) {
                    val afterParam = HookParam(target, chain, null, dataExtra)
                    afterParam.resultSet = false
                    afterParam.result = originalResult
                    afterParam.resultSet = false
                    try {
                        after(afterParam)
                    } catch (th: Throwable) {
                        if (afterParam.hostThrowable == null) {
                            HookBridge.logError("after callback failed for $target", th)
                        }
                    }
                    afterParam.hostThrowable?.let { throw it }
                    return if (afterParam.resultSet) afterParam.result else originalResult
                }
                return originalResult
            } finally {
                releaseDataExtra(dataExtra)
            }
        }
    }
}
