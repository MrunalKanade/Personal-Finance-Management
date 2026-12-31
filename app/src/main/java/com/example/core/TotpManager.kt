package com.example.core

import java.net.URLEncoder
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Pure-Kotlin RFC 6238 Time-Based One-Time Password (TOTP) helper.
 * Compatible with Google Authenticator, Microsoft Authenticator, Authy, 1Password, etc.
 */
object TotpManager {

    const val TIME_STEP_SECONDS = 30L
    const val DIGITS = 6
    const val DEFAULT_WINDOW_STEPS = 1
    const val MAX_FAILED_ATTEMPTS = 5L
    const val BASE_LOCKOUT_MS = 60_000L
    private const val BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
    private const val RECOVERY_CHARSET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val secureRandom = SecureRandom()

    data class TotpCheckResult(
        val valid: Boolean,
        val matchedStep: Long? = null,
        val replayed: Boolean = false
    )

    /** Generates a cryptographically random 160-bit (20-byte) Base32-encoded TOTP secret. */
    fun generateSecretBase32(byteLength: Int = 20): String {
        val bytes = ByteArray(byteLength)
        secureRandom.nextBytes(bytes)
        return encodeBase32(bytes)
    }

    /** Formats a Base32 key into readable groups of 4 characters for manual entry. */
    fun formatSecretForDisplay(secretBase32: String): String =
        secretBase32.uppercase(Locale.US).replace(" ", "").chunked(4).joinToString(" ")

    /** Builds a standard otpauth:// URI scanned by authenticator apps. */
    fun buildOtpAuthUri(
        issuer: String = "WealthVault",
        accountLabel: String,
        secretBase32: String
    ): String {
        val cleanIssuer = URLEncoder.encode(issuer, "UTF-8").replace("+", "%20")
        val cleanAccount = URLEncoder.encode(accountLabel.ifBlank { "owner" }, "UTF-8").replace("+", "%20")
        val cleanSecret = secretBase32.uppercase(Locale.US).replace(" ", "").replace("=", "")
        return "otpauth://totp/$cleanIssuer:$cleanAccount?secret=$cleanSecret&issuer=$cleanIssuer&algorithm=SHA1&digits=$DIGITS&period=$TIME_STEP_SECONDS"
    }

    fun currentTimeStep(nowMs: Long = System.currentTimeMillis()): Long =
        (nowMs / 1000L) / TIME_STEP_SECONDS

    fun secondsRemainingInStep(nowMs: Long = System.currentTimeMillis()): Int =
        (TIME_STEP_SECONDS - ((nowMs / 1000L) % TIME_STEP_SECONDS)).toInt()

    /** Computes the 6-digit RFC 6238 code for a given Base32 secret and time step. */
    fun generateCodeForStep(secretBase32: String, timeStep: Long): String {
        val keyBytes = decodeBase32(secretBase32)
        val data = ByteBuffer.allocate(8).putLong(timeStep).array()
        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(keyBytes, "HmacSHA1"))
        val hash = mac.doFinal(data)
        val offset = hash[hash.size - 1].toInt() and 0x0F
        val binary =
            ((hash[offset].toInt() and 0x7F) shl 24) or
                ((hash[offset + 1].toInt() and 0xFF) shl 16) or
                ((hash[offset + 2].toInt() and 0xFF) shl 8) or
                (hash[offset + 3].toInt() and 0xFF)
        val otp = binary % 1_000_000
        return otp.toString().padStart(DIGITS, '0')
    }

    /**
     * Verifies a user-entered 6-digit code across [±windowSteps] using constant-time equality.
     * Rejects replayed codes whose matched time step is <= [lastUsedStep].
     */
    fun verifyCode(
        secretBase32: String,
        candidateCode: String,
        nowMs: Long = System.currentTimeMillis(),
        lastUsedStep: Long = 0L,
        windowSteps: Int = DEFAULT_WINDOW_STEPS
    ): TotpCheckResult {
        val cleaned = candidateCode.trim().replace(" ", "")
        if (cleaned.length != DIGITS || !cleaned.all { it.isDigit() }) {
            return TotpCheckResult(valid = false)
        }
        if (secretBase32.isBlank()) return TotpCheckResult(valid = false)

        val currentStep = currentTimeStep(nowMs)
        var replayDetected = false
        for (delta in -windowSteps..windowSteps) {
            val step = currentStep + delta
            if (step < 0L) continue
            val expected = try {
                generateCodeForStep(secretBase32, step)
            } catch (_: Exception) {
                return TotpCheckResult(valid = false)
            }
            if (constantTimeEquals(expected, cleaned)) {
                return if (lastUsedStep > 0L && step <= lastUsedStep) {
                    replayDetected = true
                    TotpCheckResult(valid = false, matchedStep = step, replayed = true)
                } else {
                    TotpCheckResult(valid = true, matchedStep = step, replayed = false)
                }
            }
        }
        return TotpCheckResult(valid = false, replayed = replayDetected)
    }

    /** Generates [count] human-readable single-use recovery codes (e.g. `ABCD-EF23`). */
    fun generateRecoveryCodes(count: Int = 8): List<String> {
        return List(count) {
            val raw = CharArray(8) { RECOVERY_CHARSET[secureRandom.nextInt(RECOVERY_CHARSET.length)] }
            "${raw.sliceArray(0..3).concatToString()}-${raw.sliceArray(4..7).concatToString()}"
        }
    }

    /** Normalizes a recovery code by uppercasing and stripping dashes/spaces. */
    fun normalizeRecoveryCode(code: String): String =
        code.uppercase(Locale.US).replace("-", "").replace(" ", "").trim()

    /** Computes lowercase SHA-256 hex digest of a normalized recovery code. */
    fun hashRecoveryCode(code: String): String {
        val normalized = normalizeRecoveryCode(code)
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    /** Returns the matched stored hash (if any) using constant-time comparison. */
    fun findMatchingRecoveryHash(candidateCode: String, storedHashes: List<String>): String? {
        val normalized = normalizeRecoveryCode(candidateCode)
        if (normalized.length < 6) return null
        val candidateHash = hashRecoveryCode(normalized)
        for (stored in storedHashes) {
            if (constantTimeEquals(stored.lowercase(Locale.US), candidateHash)) {
                return stored
            }
        }
        return null
    }

    /** Calculates next lockout deadline after [failedAttempts] failed verifications. */
    fun computeLockoutUntilMs(failedAttempts: Long, nowMs: Long = System.currentTimeMillis()): Long {
        if (failedAttempts < MAX_FAILED_ATTEMPTS) return 0L
        val tier = (failedAttempts - MAX_FAILED_ATTEMPTS).coerceIn(0L, 4L)
        val durationMs = BASE_LOCKOUT_MS * (1L shl tier.toInt())
        return nowMs + durationMs
    }

    fun isLockedOut(lockoutUntilMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean =
        lockoutUntilMs > nowMs

    private fun constantTimeEquals(a: String, b: String): Boolean =
        MessageDigest.isEqual(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))

    fun encodeBase32(bytes: ByteArray): String {
        val output = StringBuilder((bytes.size * 8 + 4) / 5)
        var buffer = 0
        var bitsLeft = 0
        for (b in bytes) {
            buffer = (buffer shl 8) or (b.toInt() and 0xFF)
            bitsLeft += 8
            while (bitsLeft >= 5) {
                val index = (buffer shr (bitsLeft - 5)) and 0x1F
                output.append(BASE32_ALPHABET[index])
                bitsLeft -= 5
            }
        }
        if (bitsLeft > 0) {
            val index = (buffer shl (5 - bitsLeft)) and 0x1F
            output.append(BASE32_ALPHABET[index])
        }
        return output.toString()
    }

    fun decodeBase32(input: String): ByteArray {
        val cleaned = input.uppercase(Locale.US).replace("=", "").replace(" ", "").trim()
        require(cleaned.isNotEmpty()) { "Empty Base32 secret." }
        val out = ByteArray((cleaned.length * 5) / 8)
        var buffer = 0
        var bitsLeft = 0
        var outIdx = 0
        for (ch in cleaned) {
            val value = BASE32_ALPHABET.indexOf(ch)
            require(value >= 0) { "Invalid Base32 character." }
            buffer = (buffer shl 5) or value
            bitsLeft += 5
            if (bitsLeft >= 8) {
                if (outIdx < out.size) {
                    out[outIdx++] = ((buffer shr (bitsLeft - 8)) and 0xFF).toByte()
                }
                bitsLeft -= 8
            }
        }
        return out.copyOf(outIdx)
    }
}
