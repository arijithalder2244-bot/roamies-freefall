package com.roamies.freefall.ai

import com.roamies.freefall.core.ai.EndpointValidator
import org.junit.Assert.assertTrue
import org.junit.Test

class EndpointValidatorTest {

    @Test
    fun allowsHttpsEndpoints() {
        assertTrue(EndpointValidator.validate("https://openrouter.ai/api/v1") is EndpointValidator.Result.Valid)
        assertTrue(EndpointValidator.validate("https://api.example.com/v1") is EndpointValidator.Result.Valid)
    }

    @Test
    fun allowsHttpOnlyForLoopbackOrExplicitLocalLan() {
        assertTrue(EndpointValidator.validate("http://127.0.0.1:11434", allowLocalHttp = true) is EndpointValidator.Result.Valid)
        assertTrue(EndpointValidator.validate("http://localhost:1234/v1", allowLocalHttp = true) is EndpointValidator.Result.Valid)
        assertTrue(EndpointValidator.validate("http://192.168.1.25:11434", allowLocalHttp = true) is EndpointValidator.Result.Valid)
        assertTrue(EndpointValidator.validate("http://192.168.1.25:11434", allowLocalHttp = false) is EndpointValidator.Result.Invalid)
    }

    @Test
    fun rejectsRemoteCleartextAndUnsafeSchemes() {
        assertTrue(EndpointValidator.validate("http://example.com/v1", allowLocalHttp = true) is EndpointValidator.Result.Invalid)
        assertTrue(EndpointValidator.validate("https://user:pass@example.com/v1") is EndpointValidator.Result.Invalid)
        assertTrue(EndpointValidator.validate("file:///etc/passwd") is EndpointValidator.Result.Invalid)
        assertTrue(EndpointValidator.validate("") is EndpointValidator.Result.Invalid)
    }
}
