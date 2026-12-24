package com.wmods.wppenhacer.hook

import android.util.Log
import com.v7878.unsafe.invoke.EmulatedStackFrame
import com.v7878.unsafe.invoke.Transformers
import com.v7878.vmtools.Hooks
import com.v7878.vmtools.Hooks.EntryPointType
import com.v7878.vmtools.HookTransformer
import java.lang.invoke.MethodHandle
import java.lang.reflect.Executable
import java.lang.reflect.Field
import java.lang.reflect.Modifier

/** A hook callback listener receiving the host package name and its class loader. */
fun interface PackageReadyListener {
    fun onPackageReady(packageName: String, classLoader: ClassLoader)
}

/**
 * Invocation chain passed to [HookInterceptor].
 * Arguments never include `this`.
 */
interface HookChain {
    val executable: Executable
    val thisObject: Any?
    val argCount: Int
    fun arg(index: Int): Any?
    fun proceed(): Any?
    fun proceed(args: Array<Any?>): Any?
    /** Calls the original method handle directly; safe outside the interception callback. */
    fun invokeOriginal(args: Array<Any?>): Any?
}

fun interface HookInterceptor {
    @Throws(Throwable::class)
    fun intercept(chain: HookChain): Any?
}

/**
 * Hook bridge backed by AndroidVMTools' ART entry rewriting.
 * This is a standalone Zygisk implementation: no Xposed / LSPosed runtime is required.
 */
object HookBridge {
    private const val TAG = "WaEnhancer"

    @Volatile
    private var installed = false

    @JvmStatic
    fun installZygisk(listener: PackageReadyListener) {
        ZygiskBootstrap.install(listener)
        installed = true
    }

    /** Enables hooking without waiting for an app ClassLoader (used in system_server). */
    @JvmStatic
    fun installSystem() {
        installed = true
    }

    @JvmStatic
    fun hook(target: Executable, interceptor: HookInterceptor) {
        check(installed) { "HookBridge is not installed" }
        Hooks.hook(
            target,
            EntryPointType.DIRECT,
            HookTransformer { original: MethodHandle, frame: EmulatedStackFrame ->
                val chain = NativeHookChain(target, original, frame)
                val result = interceptor.intercept(chain)
                chain.setReturnValue(result)
            },
            EntryPointType.DIRECT,
        )
    }

    internal fun logError(message: String, throwable: Throwable? = null) {
        if (throwable != null) Log.e(TAG, message, throwable) else Log.e(TAG, message)
    }

    internal fun logWarn(message: String) {
        Log.w(TAG, message)
    }
}

/**
 * Waits until the host application's ClassLoader exists, then invokes the listener.
 * Adapted from hookbridge (MIT license, Copyright Night-stars-1).
 */
internal object ZygiskBootstrap {
    private const val TARGET = "createOrUpdateClassLoaderLocked"

    @Volatile
    private var listener: PackageReadyListener? = null
    private lateinit var packageNameField: Field
    private lateinit var classLoaderField: Field

    fun install(listener: PackageReadyListener) {
        val loadedApk = Class.forName("android.app.LoadedApk")
        packageNameField = loadedApk.getDeclaredField("mPackageName").apply { isAccessible = true }
        classLoaderField = loadedApk.getDeclaredField("mClassLoader").apply { isAccessible = true }
        this.listener = listener
        val target = loadedApk.declaredMethods.firstOrNull {
            it.name == TARGET && it.parameterCount == 1
        } ?: loadedApk.declaredMethods.first { it.name == TARGET }
        val hooker = ZygiskBootstrap::class.java.getDeclaredMethod(
            TARGET, Any::class.java, Any::class.java
        )
        Hooks.hookSwap(target, EntryPointType.CURRENT, hooker, EntryPointType.DIRECT)
    }

    @JvmStatic
    private fun createOrUpdateClassLoaderLocked(loadedApk: Any, addedPaths: Any?) {
        createOrUpdateClassLoaderLocked(loadedApk, addedPaths)
        try {
            val packageName = packageNameField.get(loadedApk) as? String ?: return
            val classLoader = classLoaderField.get(loadedApk) as? ClassLoader ?: return
            listener?.onPackageReady(packageName, classLoader)
        } catch (th: Throwable) {
            HookBridge.logError("Failed to notify package ready", th)
        }
    }
}

private class NativeHookChain(
    override val executable: Executable,
    private val original: MethodHandle,
    private val frame: EmulatedStackFrame,
) : HookChain {
    private val accessor = frame.accessor()
    private val hasReceiver = !Modifier.isStatic(executable.modifiers)
    private val offset = if (hasReceiver) 1 else 0
    private val isVoid = executable !is java.lang.reflect.Method || executable.returnType == Void.TYPE

    private var parameterTypes: Array<Class<*>>? = null
    private var receiverLoaded = false
    private var receiverValue: Any? = null

    override val argCount: Int
        get() = executable.parameterCount

    override val thisObject: Any?
        get() {
            if (!receiverLoaded) {
                receiverValue = if (offset == 0) null else accessor.getValue(0)
                receiverLoaded = true
            }
            return receiverValue
        }

    override fun arg(index: Int): Any? {
        if (index < 0 || index >= argCount) {
            throw IndexOutOfBoundsException("Argument $index out of range 0..<$argCount")
        }
        return accessor.getValue(index + offset)
    }

    override fun proceed(): Any? {
        Transformers.invokeExact(original, frame)
        return if (isVoid) {
            null
        } else {
            accessor.getValue(EmulatedStackFrame.RETURN_VALUE_IDX)
        }
    }

    override fun proceed(args: Array<Any?>): Any? {
        val types = parameterTypes ?: executable.parameterTypes.also { parameterTypes = it }
        require(args.size == types.size) { "Expected ${types.size} arguments, got ${args.size}" }
        for (i in args.indices) {
            val type = types[i]
            val value = args[i]
            if (type.isPrimitive) {
                requireNotNull(value) { "Argument $i is ${type.name} and cannot be null" }
            } else if (value != null && !type.isInstance(value)) {
                throw ClassCastException("Argument $i expected ${type.name}, got ${value.javaClass.name}")
            }
        }
        for (i in args.indices) accessor.setValue(i + offset, args[i])
        return proceed()
    }

    override fun invokeOriginal(args: Array<Any?>): Any? {
        val invocationArgs = ArrayList<Any?>(args.size + 1)
        if (hasReceiver) invocationArgs.add(thisObject)
        invocationArgs.addAll(args)
        return original.invokeWithArguments(invocationArgs)
    }

    fun setReturnValue(value: Any?) {
        if (isVoid) {
            accessor.setValue(EmulatedStackFrame.RETURN_VALUE_IDX, null)
        } else {
            accessor.setValue(EmulatedStackFrame.RETURN_VALUE_IDX, value)
        }
    }
}


