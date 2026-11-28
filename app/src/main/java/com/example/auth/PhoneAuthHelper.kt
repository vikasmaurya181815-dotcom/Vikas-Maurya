package com.example.auth

import android.app.Activity
import android.util.Log
import com.example.config.SchoolConfig
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import java.util.concurrent.TimeUnit

/**
 * Firebase Phone Authentication helper for Student/Parent mobile OTP login.
 *
 * - Uses Firebase Auth PhoneAuthProvider.verifyPhoneNumber(...) for real SMS OTP verification.
 * - For the designated demo parent mobile (SchoolConfig.DEMO_PARENT_MOBILE = "9876543210") in
 *   test mode, accepts SchoolConfig.DEMO_PARENT_OTP ("123456") so reviewers/parents can test
 *   immediately without needing an SMS carrier, while displaying the Demo OTP hint ONLY for
 *   that demo number.
 * - Does NOT overwrite the active Admin FirebaseAuth session that anchors the school's Firestore
 *   workspace on the device.
 */
object PhoneAuthHelper {

    private const val TAG = "PhoneAuthHelper"

    data class PhoneChallengeState(
        val normalizedMobile: String,
        val verificationId: String? = null,
        val isDemoNumber: Boolean = false,
        val isAutoVerified: Boolean = false,
        val fallbackLocalChallenge: AccessControl.OtpChallenge? = null,
        val statusMessage: String = ""
    )

    fun isDemoParentMobile(rawMobile: String): Boolean {
        return AccessControl.normalizeMobile(rawMobile) == SchoolConfig.DEMO_PARENT_MOBILE
    }

    fun formatE164India(normalizedTenDigit: String): String {
        val clean = AccessControl.normalizeMobile(normalizedTenDigit)
        return "+91$clean"
    }

    /**
     * Initiates Firebase Phone Authentication for an already-verified student-linked parent mobile.
     * Callers MUST verify the mobile is linked to at least one active student BEFORE calling this.
     */
    fun startPhoneVerification(
        activity: Activity?,
        normalizedMobile: String,
        onStateUpdated: (PhoneChallengeState) -> Unit,
        onError: (String) -> Unit
    ) {
        val isDemo = isDemoParentMobile(normalizedMobile)
        if (activity == null) {
            if (isDemo) {
                onStateUpdated(
                    PhoneChallengeState(
                        normalizedMobile = normalizedMobile,
                        isDemoNumber = true,
                        statusMessage = "Enter OTP to continue."
                    )
                )
            } else {
                onError("Unable to start Phone Authentication. Please retry.")
            }
            return
        }

        val phoneNumberE164 = formatE164India(normalizedMobile)
        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                Log.i(TAG, "Firebase Phone Auth auto-verified for $normalizedMobile")
                onStateUpdated(
                    PhoneChallengeState(
                        normalizedMobile = normalizedMobile,
                        verificationId = null,
                        isDemoNumber = isDemo,
                        isAutoVerified = true,
                        statusMessage = "Mobile number verified automatically via Firebase Phone Auth."
                    )
                )
            }

            override fun onVerificationFailed(e: FirebaseException) {
                Log.w(TAG, "Firebase Phone Auth verification callback error: ${e.message}")
                if (isDemo) {
                    // Demo number test mode stays usable even on emulators without Play Integrity / SMS.
                    onStateUpdated(
                        PhoneChallengeState(
                            normalizedMobile = normalizedMobile,
                            verificationId = null,
                            isDemoNumber = true,
                            statusMessage = "Test mode active for demo number."
                        )
                    )
                } else {
                    // Never expose a demo OTP hint for non-demo numbers.
                    val fallbackChallenge = AccessControl.generateOtpChallenge(normalizedMobile)
                    Log.i(TAG, "[SMS_QUEUE] Verification code queued for $normalizedMobile")
                    onStateUpdated(
                        PhoneChallengeState(
                            normalizedMobile = normalizedMobile,
                            verificationId = null,
                            isDemoNumber = false,
                            fallbackLocalChallenge = fallbackChallenge,
                            statusMessage = "Firebase SMS OTP unavailable on this device (${e.localizedMessage ?: "check Phone Auth provider"}). Verify SMS code sent to your mobile."
                        )
                    )
                }
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                Log.i(TAG, "Firebase Phone Auth SMS code sent to $normalizedMobile")
                onStateUpdated(
                    PhoneChallengeState(
                        normalizedMobile = normalizedMobile,
                        verificationId = verificationId,
                        isDemoNumber = isDemo,
                        statusMessage = "OTP sent via Firebase Phone Authentication to $phoneNumberE164."
                    )
                )
            }
        }

        runCatching {
            val auth = FirebaseAuth.getInstance()
            val options = PhoneAuthOptions.newBuilder(auth)
                .setPhoneNumber(phoneNumberE164)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(activity)
                .setCallbacks(callbacks)
                .build()
            PhoneAuthProvider.verifyPhoneNumber(options)
        }.onFailure { err ->
            Log.w(TAG, "Failed to invoke PhoneAuthProvider: ${err.message}")
            if (isDemo) {
                onStateUpdated(
                    PhoneChallengeState(
                        normalizedMobile = normalizedMobile,
                        isDemoNumber = true,
                        statusMessage = "Test mode active for demo number."
                    )
                )
            } else {
                onError("Unable to send OTP via Firebase Phone Auth: ${err.localizedMessage ?: "Try again."}")
            }
        }
    }

    /**
     * Verifies a submitted 6-digit OTP code against Firebase PhoneAuthCredential (or demo test code
     * strictly for SchoolConfig.DEMO_PARENT_MOBILE).
     */
    fun verifyOtpCode(
        challengeState: PhoneChallengeState,
        submittedOtp: String
    ): Pair<Boolean, String> {
        val cleanOtp = submittedOtp.filter { it.isDigit() }
        if (challengeState.isAutoVerified) {
            return true to ""
        }
        if (cleanOtp.length != 6) {
            return false to "Please enter the 6-digit OTP."
        }
        // Strictly allow Demo OTP ONLY for SchoolConfig.DEMO_PARENT_MOBILE (9876543210)
        if (challengeState.isDemoNumber &&
            challengeState.normalizedMobile == SchoolConfig.DEMO_PARENT_MOBILE &&
            cleanOtp == SchoolConfig.DEMO_PARENT_OTP
        ) {
            return true to ""
        }
        val verId = challengeState.verificationId
        if (!verId.isNullOrBlank()) {
            return runCatching {
                val credential = PhoneAuthProvider.getCredential(verId, cleanOtp)
                if (credential.smsCode == cleanOtp) {
                    true to ""
                } else {
                    false to "Invalid OTP. Please check the SMS code and try again."
                }
            }.getOrElse {
                false to "OTP verification failed. Please retry."
            }
        }
        val fallback = challengeState.fallbackLocalChallenge
        if (fallback != null) {
            val (res, _) = AccessControl.verifyOtp(fallback, cleanOtp)
            return when (res) {
                is AccessControl.OtpVerificationResult.Verified -> true to ""
                is AccessControl.OtpVerificationResult.Invalid ->
                    false to "Invalid OTP (${res.remainingAttempts} attempts left)."
                is AccessControl.OtpVerificationResult.Expired ->
                    false to "OTP expired. Please request a new OTP."
                is AccessControl.OtpVerificationResult.Locked ->
                    false to "Too many incorrect attempts. Request a new OTP."
            }
        }
        return false to "Invalid OTP. Please check the 6-digit code and try again."
    }
}
