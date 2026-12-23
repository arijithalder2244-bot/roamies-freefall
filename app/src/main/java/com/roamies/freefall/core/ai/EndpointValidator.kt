package com.roamies.freefall.core.ai

import java.net.URI

/**
 * Validates AI provider base URLs.
 *
 * Security policy:
 * - External hosts MUST use HTTPS.
 * - Cleartext HTTP is permitted ONLY for explicitly local/self-hosted endpoints
 *   (localhost, 127.0.0.1, 10.0.2.2, ::1, or private LAN when allowLocalHttp = true).
 * - Embedded userinfo (e.g. https://user:pass@host) and non-HTTP schemes are rejected.
 */
object EndpointValidator {

    sealed class Result {
        data class Valid(val normalizedUrl: String) : Result()
        data class Invalid(val reason: String) : Result()
    }

    fun validate(rawUrl: String?, allowLocalHttp: Boolean = false): Result {
        val trimmed = rawUrl?.trim()?.trimEnd('/').orEmpty()
        if (trimmed.isEmpty()) {
            return Result.Invalid("Endpoint URL cannot be empty.")
        }

        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            return Result.Invalid("Endpoint URL is malformed.")
        }

        val scheme = uri.scheme?.lowercase()
        val host = uri.host?.lowercase()

        if (host.isNullOrBlank()) {
            return Result.Invalid("Endpoint URL must include a valid host.")
        }
        if (!uri.rawUserInfo.isNullOrEmpty()) {
            return Result.Invalid("Embedded credentials in endpoint URLs are not allowed.")
        }

        return when (scheme) {
            "https" -> Result.Valid(trimmed)
            "http" -> {
                val isLoopback = isLoopbackHost(host)
                val isPrivateLan = allowLocalHttp && isPrivateLanHost(host)
                if (isLoopback || isPrivateLan) {
                    Result.Valid(trimmed)
                } else {
                    Result.Invalid(
                        "Cleartext HTTP is only allowed for local Ollama/LM Studio endpoints. Use HTTPS for remote servers."
                    )
                }
            }
            else -> Result.Invalid("Unsupported URL scheme '$scheme'. Use https:// (or local http://).")
        }
    }

    fun isLoopbackHost(host: String): Boolean {
        val clean = host.trim('[', ']').lowercase()
        return clean == "localhost" ||
            clean == "127.0.0.1" ||
            clean == "10.0.2.2" ||
            clean == "::1"
    }

    private fun isPrivateLanHost(host: String): Boolean {
        val parts = host.split(".")
        if (parts.size != 4) return false
        val octets = parts.map { it.toIntOrNull() ?: return false }
        if (octets.any { it !in 0..255 }) return false
        return octets[0] == 10 ||
            (octets[0] == 192 && octets[1] == 168) ||
            (octets[0] == 172 && octets[1] in 16..31)
    }
}
