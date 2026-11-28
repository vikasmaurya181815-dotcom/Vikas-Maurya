package com.example.auth

import com.example.config.SchoolConfig
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Central access-control, cryptographic password verification, and OTP service
 * for the School Management Portal.
 */
object AccessControl {

    /**
     * Exclusive Principal / Admin Google account email.
     * Nobody else can become Admin (enforced here AND in server-side firestore.rules).
     */
    const val ADMIN_EMAIL: String = "vikasmauraji15@gmail.com"

    /**
     * Standard message displayed for unknown mobile numbers and unknown Google accounts.
     */
    const val UNKNOWN_USER_MESSAGE: String = "Contact your class teacher."

    /**
     * Default password assigned to demo-seeded staff records so Admin can immediately
     * test Staff ID + password login after seeding demo data.
     */
    const val DEMO_STAFF_DEFAULT_PASSWORD: String = SchoolConfig.DEMO_STAFF_DEFAULT_PASSWORD

    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val PBKDF2_ITERATIONS = 65_536
    private const val PBKDF2_KEY_BITS = 256
    private const val SALT_BYTES = 16
    private const val OTP_TTL_MS = 5 * 60 * 1000L
    private const val OTP_MAX_ATTEMPTS = 5
    private const val STAFF_MAX_FAILED_ATTEMPTS = 5
    private const val STAFF_LOCKOUT_MS = 60_000L

    private val secureRandom = SecureRandom()

    fun isAuthorizedAdminEmail(email: String?): Boolean {
        if (email.isNullOrBlank()) return false
        return email.trim().equals(ADMIN_EMAIL, ignoreCase = true)
    }

    /**
     * Normalizes Indian mobile numbers to the trailing 10 digits (digits only),
     * so "+91 98765-43210", "919876543210", and "9876543210" link reliably.
     */
    fun normalizeMobile(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length > 10) digits.takeLast(10) else digits
    }

    private fun ByteArray.toHex(): String =
        joinToString(separator = "") { b -> "%02x".format(b.toInt() and 0xff) }

    private fun String.fromHex(): ByteArray {
        require(length % 2 == 0) { "Invalid hex length" }
        return ByteArray(length / 2) { idx ->
            substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
        }
    }

    data class PasswordHashResult(
        val saltHex: String,
        val hashHex: String
    )

    fun hashStaffPassword(
        plainPassword: String,
        existingSaltHex: String? = null
    ): PasswordHashResult {
        val salt = if (!existingSaltHex.isNullOrBlank()) {
            existingSaltHex.fromHex()
        } else {
            ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        }
        val spec = PBEKeySpec(plainPassword.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
        val derived = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).encoded
        spec.clearPassword()
        return PasswordHashResult(
            saltHex = salt.toHex(),
            hashHex = derived.toHex()
        )
    }

    fun verifyStaffPassword(
        plainPassword: String,
        saltHex: String,
        expectedHashHex: String
    ): Boolean {
        if (plainPassword.isEmpty() || saltHex.isBlank() || expectedHashHex.isBlank()) {
            return false
        }
        return runCatching {
            val computed = hashStaffPassword(plainPassword, saltHex)
            val expectedBytes = expectedHashHex.fromHex()
            val computedBytes = computed.hashHex.fromHex()
            MessageDigest.isEqual(expectedBytes, computedBytes)
        }.getOrDefault(false)
    }

    data class OtpChallenge(
        val normalizedMobile: String,
        val otpCode: String,
        val expiresAtMs: Long,
        val attempts: Int = 0
    )

    sealed class OtpVerificationResult {
        data object Verified : OtpVerificationResult()
        data class Invalid(val remainingAttempts: Int) : OtpVerificationResult()
        data object Expired : OtpVerificationResult()
        data object Locked : OtpVerificationResult()
    }

    fun generateOtpChallenge(
        mobile: String,
        nowMs: Long = System.currentTimeMillis()
    ): OtpChallenge {
        val codeInt = secureRandom.nextInt(900_000) + 100_000
        return OtpChallenge(
            normalizedMobile = normalizeMobile(mobile),
            otpCode = codeInt.toString(),
            expiresAtMs = nowMs + OTP_TTL_MS,
            attempts = 0
        )
    }

    fun verifyOtp(
        challenge: OtpChallenge,
        submittedOtp: String,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<OtpVerificationResult, OtpChallenge> {
        if (nowMs > challenge.expiresAtMs) {
            return OtpVerificationResult.Expired to challenge
        }
        if (challenge.attempts >= OTP_MAX_ATTEMPTS) {
            return OtpVerificationResult.Locked to challenge
        }
        val cleanInput = submittedOtp.filter { it.isDigit() }
        val matches = cleanInput.length == challenge.otpCode.length &&
            MessageDigest.isEqual(
                cleanInput.toByteArray(Charsets.UTF_8),
                challenge.otpCode.toByteArray(Charsets.UTF_8)
            )
        if (matches) {
            return OtpVerificationResult.Verified to challenge
        }
        val updated = challenge.copy(attempts = challenge.attempts + 1)
        val remaining = (OTP_MAX_ATTEMPTS - updated.attempts).coerceAtLeast(0)
        return if (remaining == 0) {
            OtpVerificationResult.Locked to updated
        } else {
            OtpVerificationResult.Invalid(remaining) to updated
        }
    }

    data class StaffLockoutState(
        val failedAttempts: Int = 0,
        val lockedUntilMs: Long = 0L
    )

    fun isStaffLockedOut(state: StaffLockoutState?, nowMs: Long = System.currentTimeMillis()): Boolean {
        return state != null && state.lockedUntilMs > nowMs
    }

    fun recordStaffFailure(
        previous: StaffLockoutState?,
        nowMs: Long = System.currentTimeMillis()
    ): StaffLockoutState {
        val nextCount = (previous?.failedAttempts ?: 0) + 1
        return if (nextCount >= STAFF_MAX_FAILED_ATTEMPTS) {
            StaffLockoutState(failedAttempts = 0, lockedUntilMs = nowMs + STAFF_LOCKOUT_MS)
        } else {
            StaffLockoutState(failedAttempts = nextCount, lockedUntilMs = 0L)
        }
    }
}
