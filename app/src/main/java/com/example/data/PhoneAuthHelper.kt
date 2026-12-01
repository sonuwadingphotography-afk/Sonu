package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthMissingActivityForRecaptchaException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val PHONE_AUTH_TAG = "PhoneAuth"

/**
 * Pure Kotlin validation & formatting for +91 India 10-digit mobile numbers and 6-digit OTPs.
 */
object PhoneAuthValidator {
    const val COUNTRY_CODE_INDIA = "+91"
    const val MOBILE_LENGTH = 10
    const val OTP_LENGTH = 6
    const val RESEND_COOLDOWN_SECONDS = 60

    private val INDIAN_MOBILE_REGEX = Regex("^[6-9][0-9]{9}$")

    fun sanitizeDigits(raw: String, maxLength: Int = MOBILE_LENGTH): String {
        return raw.filter { it.isDigit() }.take(maxLength)
    }

    fun isValidIndianMobile(tenDigitNumber: String): Boolean {
        return INDIAN_MOBILE_REGEX.matches(tenDigitNumber.trim())
    }

    fun toE164India(tenDigitNumber: String): String {
        val clean = sanitizeDigits(tenDigitNumber, MOBILE_LENGTH)
        require(isValidIndianMobile(clean)) {
            "Invalid 10-digit Indian mobile number."
        }
        return "$COUNTRY_CODE_INDIA$clean"
    }

    fun formatIndianDisplay(tenDigitNumber: String): String {
        val clean = sanitizeDigits(tenDigitNumber, MOBILE_LENGTH)
        return if (clean.length == MOBILE_LENGTH) {
            "$COUNTRY_CODE_INDIA ${clean.substring(0, 5)} ${clean.substring(5)}"
        } else {
            "$COUNTRY_CODE_INDIA $clean"
        }
    }

    fun isValidOtp(otp: String): Boolean {
        val clean = otp.trim()
        return clean.length == OTP_LENGTH && clean.all { it.isDigit() }
    }
}

enum class PhoneAuthErrorType {
    INVALID_PHONE,
    INVALID_OTP,
    EXPIRED_OTP,
    TOO_MANY_REQUESTS,
    NETWORK_ERROR,
    PROVIDER_NOT_ENABLED,
    APP_VERIFICATION_FAILED,
    MISSING_ACTIVITY,
    GENERIC,
}

private tailrec fun Context.findPhoneAuthActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findPhoneAuthActivity()
    else -> null
}

/**
 * Native Firebase Phone Authentication helper using real SMS OTP + Play Integrity / App Verification.
 * Never generates or accepts fake OTP codes.
 */
object FirebasePhoneAuthManager {

    fun sendOtp(
        context: Context,
        tenDigitMobile: String,
        resendToken: PhoneAuthProvider.ForceResendingToken? = null,
        onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
        onAutoVerified: (PhoneAuthCredential) -> Unit,
        onError: (PhoneAuthErrorType, String?) -> Unit,
    ) {
        val cleanDigits = PhoneAuthValidator.sanitizeDigits(tenDigitMobile)
        if (!PhoneAuthValidator.isValidIndianMobile(cleanDigits)) {
            onError(PhoneAuthErrorType.INVALID_PHONE, null)
            return
        }
        val activity = context.findPhoneAuthActivity()
        if (activity == null) {
            onError(PhoneAuthErrorType.MISSING_ACTIVITY, null)
            return
        }

        val e164Number = PhoneAuthValidator.toE164India(cleanDigits)
        val auth: FirebaseAuth = Firebase.auth

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                Log.i(PHONE_AUTH_TAG, "Phone verification auto-completed for customer.")
                onAutoVerified(credential)
            }

            override fun onVerificationFailed(exception: FirebaseException) {
                Log.w(PHONE_AUTH_TAG, "Phone verification failed: ${exception.message}", exception)
                val mapped = mapException(exception)
                onError(mapped, exception.localizedMessage)
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken,
            ) {
                Log.i(PHONE_AUTH_TAG, "Firebase SMS OTP sent successfully.")
                onCodeSent(verificationId, token)
            }
        }

        val optionsBuilder = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(e164Number)
            .setTimeout(PhoneAuthValidator.RESEND_COOLDOWN_SECONDS.toLong(), TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)

        if (resendToken != null) {
            optionsBuilder.setForceResendingToken(resendToken)
        }

        try {
            PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
        } catch (e: Exception) {
            Log.e(PHONE_AUTH_TAG, "Error launching verifyPhoneNumber", e)
            onError(mapException(e), e.localizedMessage)
        }
    }

    fun verifyOtpAndSignIn(
        verificationId: String,
        otpCode: String,
        customerName: String?,
        onSuccess: () -> Unit,
        onError: (PhoneAuthErrorType, String?) -> Unit,
        scope: CoroutineScope,
    ) {
        val cleanOtp = PhoneAuthValidator.sanitizeDigits(otpCode, PhoneAuthValidator.OTP_LENGTH)
        if (!PhoneAuthValidator.isValidOtp(cleanOtp)) {
            onError(PhoneAuthErrorType.INVALID_OTP, null)
            return
        }
        if (verificationId.isBlank()) {
            onError(PhoneAuthErrorType.EXPIRED_OTP, null)
            return
        }

        val credential = PhoneAuthProvider.getCredential(verificationId, cleanOtp)
        signInWithPhoneCredential(
            credential = credential,
            customerName = customerName,
            onSuccess = onSuccess,
            onError = onError,
            scope = scope,
        )
    }

    fun signInWithPhoneCredential(
        credential: PhoneAuthCredential,
        customerName: String?,
        onSuccess: () -> Unit,
        onError: (PhoneAuthErrorType, String?) -> Unit,
        scope: CoroutineScope,
    ) {
        scope.launch {
            try {
                val result = Firebase.auth.signInWithCredential(credential).await()
                val user = result.user
                val trimmedName = customerName?.trim()?.take(100).orEmpty()
                if (user != null && trimmedName.isNotEmpty()) {
                    try {
                        val profileUpdate = userProfileChangeRequest {
                            displayName = trimmedName
                        }
                        user.updateProfile(profileUpdate).await()
                    } catch (profileEx: Exception) {
                        Log.w(PHONE_AUTH_TAG, "Optional displayName update skipped: ${profileEx.message}")
                    }
                }
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(PHONE_AUTH_TAG, "Phone credential sign-in failed: ${e.message}", e)
                onError(mapException(e), e.localizedMessage)
            }
        }
    }

    internal fun mapException(exception: Throwable): PhoneAuthErrorType {
        if (exception is FirebaseNetworkException) {
            return PhoneAuthErrorType.NETWORK_ERROR
        }
        if (exception is FirebaseTooManyRequestsException) {
            return PhoneAuthErrorType.TOO_MANY_REQUESTS
        }
        if (exception is FirebaseAuthMissingActivityForRecaptchaException) {
            return PhoneAuthErrorType.MISSING_ACTIVITY
        }
        if (exception is FirebaseAuthInvalidCredentialsException) {
            return when (exception.errorCode) {
                "ERROR_INVALID_PHONE_NUMBER" -> PhoneAuthErrorType.INVALID_PHONE
                "ERROR_SESSION_EXPIRED" -> PhoneAuthErrorType.EXPIRED_OTP
                "ERROR_INVALID_VERIFICATION_CODE",
                "ERROR_INVALID_VERIFICATION_ID" -> PhoneAuthErrorType.INVALID_OTP
                else -> PhoneAuthErrorType.INVALID_OTP
            }
        }
        if (exception is FirebaseAuthException) {
            return when (exception.errorCode) {
                "ERROR_OPERATION_NOT_ALLOWED" -> PhoneAuthErrorType.PROVIDER_NOT_ENABLED
                "ERROR_APP_NOT_AUTHORIZED",
                "ERROR_CAPTCHA_CHECK_FAILED",
                "ERROR_MISSING_CLIENT_IDENTIFIER",
                "ERROR_WEB_CONTEXT_CANCELED",
                "ERROR_INTERNAL_ERROR" -> PhoneAuthErrorType.APP_VERIFICATION_FAILED
                "ERROR_TOO_MANY_REQUESTS",
                "ERROR_QUOTA_EXCEEDED" -> PhoneAuthErrorType.TOO_MANY_REQUESTS
                "ERROR_SESSION_EXPIRED" -> PhoneAuthErrorType.EXPIRED_OTP
                "ERROR_INVALID_PHONE_NUMBER" -> PhoneAuthErrorType.INVALID_PHONE
                "ERROR_INVALID_VERIFICATION_CODE" -> PhoneAuthErrorType.INVALID_OTP
                else -> PhoneAuthErrorType.GENERIC
            }
        }
        val msg = exception.message.orEmpty()
        return when {
            msg.contains("BILLING_NOT_ENABLED", ignoreCase = true) ||
                msg.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) -> PhoneAuthErrorType.PROVIDER_NOT_ENABLED
            msg.contains("PLAY_INTEGRITY", ignoreCase = true) ||
                msg.contains("reCAPTCHA", ignoreCase = true) ||
                msg.contains("app verification", ignoreCase = true) -> PhoneAuthErrorType.APP_VERIFICATION_FAILED
            msg.contains("network", ignoreCase = true) -> PhoneAuthErrorType.NETWORK_ERROR
            else -> PhoneAuthErrorType.GENERIC
        }
    }
}
