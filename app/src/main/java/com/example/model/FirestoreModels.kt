package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object AdminConfig {
    const val ADMIN_EMAIL = "sonuwadingphotography@gmail.com"

    fun isAuthorizedAdmin(
        email: String?,
        isEmailVerified: Boolean,
        isGoogleProvider: Boolean = true,
    ): Boolean {
        return isGoogleProvider &&
            isEmailVerified &&
            email?.trim().equals(ADMIN_EMAIL, ignoreCase = true)
    }

    fun isAuthorizedAdmin(user: FirebaseUser?): Boolean {
        if (user == null) return false
        val hasGoogleProvider = user.providerData.any {
            it.providerId == GoogleAuthProvider.PROVIDER_ID
        }
        return isAuthorizedAdmin(
            email = user.email,
            isEmailVerified = user.isEmailVerified,
            isGoogleProvider = hasGoogleProvider,
        )
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class BookingStatus {
    PENDING,
    CONFIRMED,
    REJECTED,
    CANCELLED;

    companion object {
        fun fromRaw(raw: String?): BookingStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class AdminDateFilter {
    ALL,
    TODAY,
    UPCOMING,
    THIS_MONTH,
    CUSTOM_DATE,
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val authProvider: String = "",
    val photoUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BookingRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val phoneNumber: String = "",
    val eventType: String = ServiceType.WEDDING.bookingValue,
    val packageName: String = "",
    val eventDate: String = "",
    val eventDateMillis: Long = 0L,
    val details: String = "",
    val totalAmount: Long = 0L,
    val advancePayment: Long = 0L,
    val remainingBalance: Long = 0L,
    val status: String = BookingStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedStatus: BookingStatus
        get() = BookingStatus.fromRaw(status)

    val computedRemaining: Long
        get() = (totalAmount - advancePayment).coerceAtLeast(0L)
}
