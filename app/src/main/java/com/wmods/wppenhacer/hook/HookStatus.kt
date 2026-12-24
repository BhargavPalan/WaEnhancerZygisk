package com.wmods.wppenhacer.hook

/** Standalone module status (no framework service). */
object HookStatus {
    val isHostEnvironment: Boolean get() = HookEnv.hostEnvironment

    // The module is active whenever it has been installed and enabled in the
    // Zygisk manager; there is no framework binder to query.
    val isModuleActive: Boolean get() = true
}
