package com.uacspoofer.mobile.auto

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async

internal suspend fun <T> withoutWaiting(block: () -> T): T {
    val request = CoroutineScope(Dispatchers.IO).async { block() }
    try {
        return request.await()
    } finally {
        request.cancel()
    }
}
