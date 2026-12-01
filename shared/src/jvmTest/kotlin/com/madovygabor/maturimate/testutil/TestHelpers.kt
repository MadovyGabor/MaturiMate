package com.madovygabor.maturimate.testutil

import com.madovygabor.maturimate.core.domain.error.OperationResult
import com.madovygabor.maturimate.core.domain.error.RootError
import java.lang.reflect.Proxy
import kotlin.test.fail

/** A stand-in that rejects every call; a test overrides the one call it needs. */
internal inline fun <reified T : Any> unsupported(): T =
    Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
        throw UnsupportedOperationException(method.name)
    } as T

/** Unwraps [OperationResult.Success] or fails the test with the unexpected error. */
internal fun <D, E : RootError> OperationResult<D, E>.data(): D = when (this) {
    is OperationResult.Success -> data
    is OperationResult.Error -> fail("expected success, got $error")
}
