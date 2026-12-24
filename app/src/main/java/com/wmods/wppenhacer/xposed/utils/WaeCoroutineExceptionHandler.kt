package com.wmods.wppenhacer.xposed.utils

import kotlinx.coroutines.CoroutineExceptionHandler

val WaeCoroutineExceptionHandler = CoroutineExceptionHandler { _, throwable ->
    WaeLog.log(throwable)
}
