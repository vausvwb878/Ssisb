package com.example.cfproxytunnel.security

/**
 * Redacts credentials, tokens, and authorization headers from log messages
 * before writing to UI state, Room database, or exported log files.
 */
object LogRedactor {
    private val bearerRegex = Regex("(?i)(Bearer|Basic)\\s+[A-Za-z0-9+/=._-]+")
    private val keyValSecretRegex =
        Regex("(?i)(password|pass|token|auth_token|authToken|secret|proxy-authorization|authorization)\\s*[:=]\\s*[^\\s,;]+")

    fun redact(input: String): String {
        var out = bearerRegex.replace(input) { match ->
            val scheme = match.groupValues[1]
            "$scheme [REDACTED]"
        }
        out = keyValSecretRegex.replace(out) { match ->
            val key = match.groupValues[1]
            "$key=[REDACTED]"
        }
        return out
    }
}
