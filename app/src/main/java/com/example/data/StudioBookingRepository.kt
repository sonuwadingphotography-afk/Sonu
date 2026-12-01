package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AdminConfig
import com.example.model.BookingRecord
import com.example.model.BookingStatus
import com.example.model.ServiceType
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StudioBookingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    // Always initialize with the provisioned named database ID from firebase_applet_config.xml
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "User must be signed in before accessing Firestore."
        }
        return uid
    }

    private fun requireAdmin(): String {
        val user = auth.currentUser
        check(user != null && AdminConfig.isAuthorizedAdmin(user)) {
            "Only the authorized studio admin can perform this action."
        }
        return user.uid
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user profile observation." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String?,
        phone: String?,
        authProvider: String,
        photoUrl: String?,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch for profile sync." }

            val trimmedName = displayName.trim().take(100)
            val safeCreateName = trimmedName.ifBlank { "Sonu Studio Client" }
            val safeEmail = email?.trim()?.take(254)?.takeIf { it.isNotEmpty() }
            val safePhone = phone?.trim()?.take(30)?.takeIf { it.isNotEmpty() }
            val safePhoto = photoUrl?.trim()?.take(500)?.takeIf { it.isNotEmpty() }
            val safeProvider = if (authProvider == "google") "google" else "phone"

            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val createPayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeCreateName,
                    "authProvider" to safeProvider,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).apply {
                    safeEmail?.let { put("email", it) }
                    safePhone?.let { put("phone", it) }
                    safePhoto?.let { put("photoUrl", it) }
                }
                docRef.set(createPayload).await()
            } else {
                val existingName = existing.getString("displayName").orEmpty().trim()
                val existingPhone = existing.getString("phone").orEmpty().trim()
                val updatePayload = mutableMapOf<String, Any>(
                    "authProvider" to safeProvider,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).apply {
                    if (trimmedName.isNotEmpty()) {
                        put("displayName", trimmedName)
                    } else if (existingName.isEmpty()) {
                        put("displayName", safeCreateName)
                    }
                    safeEmail?.let { put("email", it) }
                    if (safePhone != null && (safeProvider == "phone" || existingPhone.isEmpty())) {
                        put("phone", safePhone)
                    }
                    safePhoto?.let { put("photoUrl", it) }
                }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserPhone(userId: String, phone: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch for phone update." }
            val safePhone = phone.trim().take(30)
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "phone" to safePhone,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfileDetails(
        userId: String,
        displayName: String,
        phone: String,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch for profile update." }
            val safeName = displayName.trim().take(100)
            val safePhone = phone.trim().take(30)
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp(),
            ).apply {
                if (safeName.isNotEmpty()) put("displayName", safeName)
                if (safePhone.isNotEmpty()) put("phone", safePhone)
            }
            db.collection("users").document(uid)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Customer-scoped query aligned with `allow list: if existing().userId == request.auth.uid`.
     * Sorted locally to avoid requiring composite Firestore indexes.
     */
    fun observeUserBookings(userId: String): Flow<List<BookingRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user bookings observation." }
        val path = "bookings"
        emitAll(
            db.collection("bookings")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BookingRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Admin-only real-time listener observing all customer bookings ordered by newest first.
     */
    fun observeAllBookingsForAdmin(): Flow<List<BookingRecord>> = flow {
        val adminUid = requireAdmin()
        val path = "bookings"
        emitAll(
            db.collection("bookings")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BookingRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == adminUid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveBooking(
        userId: String,
        customerName: String,
        phoneNumber: String,
        eventType: ServiceType,
        packageName: String,
        totalAmount: Long,
        eventDate: String?,
        eventDateMillis: Long?,
        details: String?,
    ): Result<String> {
        var docPath = "bookings"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch for booking creation." }

            val cleanName = customerName.trim().take(100)
            val cleanPhone = phoneNumber.trim().take(25)
            val cleanPackage = packageName.trim().take(80).ifBlank { "Standard Package" }
            val safeTotal = totalAmount.coerceIn(0L, 100_000_000L)
            require(cleanName.isNotEmpty()) { "Customer name is required." }
            require(cleanPhone.length in 7..25) { "Phone number must be between 7 and 25 characters." }

            val cleanDate = eventDate?.trim()?.take(40)?.takeIf { it.isNotEmpty() }
            val safeDateMillis = eventDateMillis?.takeIf { it >= 0L }
            val cleanDetails = details?.trim()?.take(500)?.takeIf { it.isNotEmpty() }

            val docRef = db.collection("bookings").document()
            docPath = docRef.path

            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "customerName" to cleanName,
                "phoneNumber" to cleanPhone,
                "eventType" to eventType.bookingValue,
                "packageName" to cleanPackage,
                "eventDate" to cleanDate,
                "eventDateMillis" to safeDateMillis,
                "details" to cleanDetails,
                "totalAmount" to safeTotal,
                "advancePayment" to 0L,
                "remainingBalance" to safeTotal,
                "status" to BookingStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Customer cancels their own PENDING booking (rules enforce ownership + PENDING -> CANCELLED).
     */
    suspend fun cancelOwnBooking(bookingId: String): Result<Unit> {
        val docPath = "bookings/$bookingId"
        return try {
            requireUserId()
            require(bookingId.isNotBlank()) { "Booking ID cannot be blank." }
            db.collection("bookings").document(bookingId)
                .update(
                    mapOf(
                        "status" to BookingStatus.CANCELLED.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Admin updates booking status (Confirm, Reject, Cancel).
     */
    suspend fun adminUpdateBookingStatus(
        bookingId: String,
        status: BookingStatus,
    ): Result<Unit> {
        val docPath = "bookings/$bookingId"
        return try {
            requireAdmin()
            require(bookingId.isNotBlank()) { "Booking ID cannot be blank." }
            db.collection("bookings").document(bookingId)
                .update(
                    mapOf(
                        "status" to status.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Admin updates total package price, advance payment, and remaining balance atomically.
     */
    suspend fun adminUpdateBookingPayment(
        bookingId: String,
        totalAmount: Long,
        advancePayment: Long,
    ): Result<Unit> {
        val docPath = "bookings/$bookingId"
        return try {
            requireAdmin()
            require(bookingId.isNotBlank()) { "Booking ID cannot be blank." }
            require(totalAmount in 0L..100_000_000L) { "Total amount is out of range." }
            require(advancePayment in 0L..totalAmount) { "Advance payment cannot exceed total amount." }
            val remaining = totalAmount - advancePayment

            db.collection("bookings").document(bookingId)
                .update(
                    mapOf(
                        "totalAmount" to totalAmount,
                        "advancePayment" to advancePayment,
                        "remainingBalance" to remaining,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBooking(bookingId: String): Result<Unit> {
        val docPath = "bookings/$bookingId"
        return try {
            requireUserId()
            require(bookingId.isNotBlank()) { "Booking ID cannot be blank." }
            db.collection("bookings").document(bookingId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
