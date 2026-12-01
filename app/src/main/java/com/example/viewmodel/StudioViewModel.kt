package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.StudioBookingRepository
import com.example.model.AdminDateFilter
import com.example.model.BookingFormState
import com.example.model.BookingRecord
import com.example.model.BookingStatus
import com.example.model.PortfolioItem
import com.example.model.ServiceOffer
import com.example.model.ServiceType
import com.example.model.StudioCatalog
import com.example.model.StudioPackage
import com.example.model.StudioTab
import com.example.model.UiState
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StudioUiState(
    val selectedTab: StudioTab = StudioTab.STUDIO,
    val services: List<ServiceOffer> = StudioCatalog.services,
    val portfolioItems: List<PortfolioItem> = StudioCatalog.portfolioItems,
    val selectedGalleryFilter: ServiceType? = null,
    val activeServiceDetail: ServiceOffer? = null,
    val activeLightboxPhoto: PortfolioItem? = null,
    val bookingForm: BookingFormState = BookingFormState(),
    val isSubmittingBooking: Boolean = false,
    val adminSearchQuery: String = "",
    val adminStatusFilter: BookingStatus? = null,
    val adminDateFilter: AdminDateFilter = AdminDateFilter.ALL,
    val adminCustomDateMillis: Long? = null,
) {
    val filteredPortfolio: List<PortfolioItem>
        get() = if (selectedGalleryFilter == null) {
            portfolioItems
        } else {
            portfolioItems.filter { it.category == selectedGalleryFilter }
        }
}

class StudioViewModel(
    private val repository: StudioBookingRepository,
    private val currentUserId: String,
    val isAdmin: Boolean,
    initialDisplayName: String,
    initialEmail: String?,
    initialPhone: String?,
    authProvider: String,
    initialPhotoUrl: String?,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        StudioUiState(
            bookingForm = BookingFormState(
                customerName = initialDisplayName.trim(),
                phoneNumber = initialPhone.orEmpty().trim(),
            )
        )
    )
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    private val _newBookingAlerts = MutableSharedFlow<BookingRecord>(extraBufferCapacity = 8)
    val newBookingAlerts: SharedFlow<BookingRecord> = _newBookingAlerts.asSharedFlow()

    private var hasLoadedInitialAdminSnapshot = false
    private val seenAdminBookingIds = mutableSetOf<String>()

    val userProfileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { profile ->
            val savedPhone = profile?.phone.orEmpty()
            val savedName = profile?.displayName.orEmpty()
                .takeUnless { it == "Sonu Studio Client" }
                .orEmpty()
            _uiState.update { current ->
                val updatedPhone = if (savedPhone.isNotBlank() && current.bookingForm.phoneNumber.isBlank()) {
                    savedPhone
                } else {
                    current.bookingForm.phoneNumber
                }
                val updatedName = if (savedName.isNotBlank() && current.bookingForm.customerName.isBlank()) {
                    savedName
                } else {
                    current.bookingForm.customerName
                }
                if (updatedPhone != current.bookingForm.phoneNumber || updatedName != current.bookingForm.customerName) {
                    current.copy(
                        bookingForm = current.bookingForm.copy(
                            customerName = updatedName,
                            phoneNumber = updatedPhone,
                        )
                    )
                } else {
                    current
                }
            }
            UiState.Success(profile)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing user profile", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val userBookingsState: StateFlow<UiState<List<BookingRecord>>> = repository.observeUserBookings(currentUserId)
        .map<List<BookingRecord>, UiState<List<BookingRecord>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing user bookings", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load your bookings"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    // Strictly attaches global bookings listener ONLY for verified admin accounts
    val adminBookingsState: StateFlow<UiState<List<BookingRecord>>> = if (isAdmin) {
        repository.observeAllBookingsForAdmin()
            .onEach { list ->
                if (!hasLoadedInitialAdminSnapshot) {
                    seenAdminBookingIds.addAll(list.map { it.id })
                    hasLoadedInitialAdminSnapshot = true
                } else {
                    list.forEach { booking ->
                        if (booking.id.isNotBlank() && seenAdminBookingIds.add(booking.id)) {
                            if (booking.parsedStatus == BookingStatus.PENDING) {
                                _newBookingAlerts.tryEmit(booking)
                            }
                        }
                    }
                }
            }
            .map<List<BookingRecord>, UiState<List<BookingRecord>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing admin bookings", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load admin bookings"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )
    } else {
        MutableStateFlow(UiState.Success(emptyList()))
    }

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(
                userId = currentUserId,
                displayName = initialDisplayName,
                email = initialEmail,
                phone = initialPhone,
                authProvider = authProvider,
                photoUrl = initialPhotoUrl,
            )
        }
    }

    fun selectTab(tab: StudioTab) {
        if (tab == StudioTab.ADMIN && !isAdmin) return
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun openServiceDetail(offer: ServiceOffer) {
        _uiState.update { it.copy(activeServiceDetail = offer) }
    }

    fun dismissServiceDetail() {
        _uiState.update { it.copy(activeServiceDetail = null) }
    }

    fun selectGalleryFilter(category: ServiceType?) {
        _uiState.update { it.copy(selectedGalleryFilter = category) }
    }

    fun openLightbox(item: PortfolioItem) {
        _uiState.update { it.copy(activeLightboxPhoto = item) }
    }

    fun dismissLightbox() {
        _uiState.update { it.copy(activeLightboxPhoto = null) }
    }

    fun bookService(serviceType: ServiceType) {
        _uiState.update { current ->
            current.copy(
                activeServiceDetail = null,
                activeLightboxPhoto = null,
                selectedTab = StudioTab.BOOKING,
                bookingForm = current.bookingForm.copy(
                    selectedService = serviceType,
                    selectedPackage = StudioCatalog.defaultPackageFor(serviceType),
                ),
            )
        }
    }

    fun updateCustomerName(value: String) {
        _uiState.update { current ->
            current.copy(
                bookingForm = current.bookingForm.copy(
                    customerName = value.take(100),
                    showNameError = false,
                )
            )
        }
    }

    fun updatePhoneNumber(value: String) {
        _uiState.update { current ->
            current.copy(
                bookingForm = current.bookingForm.copy(
                    phoneNumber = value.take(25),
                    showPhoneError = false,
                )
            )
        }
    }

    fun updateSelectedService(serviceType: ServiceType) {
        _uiState.update { current ->
            current.copy(
                bookingForm = current.bookingForm.copy(
                    selectedService = serviceType,
                    selectedPackage = StudioCatalog.defaultPackageFor(serviceType),
                )
            )
        }
    }

    fun updateSelectedPackage(pkg: StudioPackage) {
        _uiState.update { current ->
            current.copy(
                bookingForm = current.bookingForm.copy(selectedPackage = pkg)
            )
        }
    }

    fun updateEventDate(dateMillis: Long?) {
        _uiState.update { current ->
            current.copy(
                bookingForm = current.bookingForm.copy(eventDateMillis = dateMillis)
            )
        }
    }

    fun updateDetails(value: String) {
        _uiState.update { current ->
            current.copy(
                bookingForm = current.bookingForm.copy(details = value.take(500))
            )
        }
    }

    // --- Admin Filters ---

    fun updateAdminSearchQuery(query: String) {
        _uiState.update { it.copy(adminSearchQuery = query) }
    }

    fun updateAdminStatusFilter(status: BookingStatus?) {
        _uiState.update { it.copy(adminStatusFilter = status) }
    }

    fun updateAdminDateFilter(filter: AdminDateFilter, customDateMillis: Long? = null) {
        _uiState.update {
            it.copy(
                adminDateFilter = filter,
                adminCustomDateMillis = if (filter == AdminDateFilter.CUSTOM_DATE) customDateMillis else null,
            )
        }
    }

    fun filterAdminBookings(bookings: List<BookingRecord>): List<BookingRecord> {
        val state = _uiState.value
        val query = state.adminSearchQuery.trim().lowercase(Locale.ROOT)
        val todayStart = startOfTodayUtcMillis()
        val tomorrowStart = todayStart + ONE_DAY_MILLIS
        val monthBounds = currentMonthUtcBounds()

        return bookings.filter { booking ->
            val matchesStatus = state.adminStatusFilter == null ||
                booking.parsedStatus == state.adminStatusFilter

            val matchesQuery = query.isEmpty() ||
                booking.customerName.lowercase(Locale.ROOT).contains(query) ||
                booking.phoneNumber.lowercase(Locale.ROOT).contains(query) ||
                booking.eventType.lowercase(Locale.ROOT).contains(query) ||
                booking.packageName.lowercase(Locale.ROOT).contains(query) ||
                booking.eventDate.lowercase(Locale.ROOT).contains(query) ||
                booking.details.lowercase(Locale.ROOT).contains(query)

            val eventMillis = booking.eventDateMillis
            val matchesDate = when (state.adminDateFilter) {
                AdminDateFilter.ALL -> true
                AdminDateFilter.TODAY -> eventMillis in todayStart until tomorrowStart
                AdminDateFilter.UPCOMING -> eventMillis >= todayStart
                AdminDateFilter.THIS_MONTH -> eventMillis in monthBounds.first until monthBounds.second
                AdminDateFilter.CUSTOM_DATE -> {
                    val target = state.adminCustomDateMillis
                    if (target == null) true
                    else {
                        val dayStart = normalizeUtcDayStart(target)
                        eventMillis in dayStart until (dayStart + ONE_DAY_MILLIS)
                    }
                }
            }

            matchesStatus && matchesQuery && matchesDate
        }
    }

    // --- Mutations ---

    fun submitBooking(
        onComplete: (
            whatsAppMessage: String,
            savedToCloud: Boolean,
            customerName: String,
            eventType: String,
            packageName: String,
        ) -> Unit,
    ) {
        val form = _uiState.value.bookingForm
        val trimmedName = form.customerName.trim().take(100)
        val trimmedPhone = form.phoneNumber.trim().take(25)
        val phoneDigitsCount = trimmedPhone.count { it.isDigit() }

        val nameInvalid = trimmedName.isEmpty()
        val phoneInvalid = phoneDigitsCount < 7 || trimmedPhone.length < 7

        if (nameInvalid || phoneInvalid) {
            _uiState.update { current ->
                current.copy(
                    bookingForm = current.bookingForm.copy(
                        showNameError = nameInvalid,
                        showPhoneError = phoneInvalid,
                    )
                )
            }
            return
        }

        val formattedDate = form.eventDateMillis?.let { formatDate(it) }
        val normalizedDateMillis = form.eventDateMillis?.let { normalizeUtcDayStart(it) }
        val trimmedDetails = form.details.trim().take(500)
        val packageName = form.selectedPackage.name
        val totalAmount = form.selectedPackage.priceInr

        val message = buildWhatsAppMessage(
            name = trimmedName,
            phone = trimmedPhone,
            service = form.selectedService.bookingValue,
            packageName = packageName,
            eventDate = formattedDate,
            details = trimmedDetails,
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingBooking = true) }
            val result = repository.saveBooking(
                userId = currentUserId,
                customerName = trimmedName,
                phoneNumber = trimmedPhone,
                eventType = form.selectedService,
                packageName = packageName,
                totalAmount = totalAmount,
                eventDate = formattedDate,
                eventDateMillis = normalizedDateMillis,
                details = trimmedDetails,
            )
            if (result.isSuccess) {
                repository.updateUserPhone(currentUserId, trimmedPhone)
                _uiState.update { current ->
                    current.copy(
                        isSubmittingBooking = false,
                        bookingForm = current.bookingForm.copy(
                            eventDateMillis = null,
                            details = "",
                        ),
                    )
                }
            } else {
                _uiState.update { it.copy(isSubmittingBooking = false) }
            }
            onComplete(
                message,
                result.isSuccess,
                trimmedName,
                form.selectedService.bookingValue,
                packageName,
            )
        }
    }

    fun updateProfileDetails(
        displayName: String,
        phone: String,
        onResult: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            val result = repository.updateUserProfileDetails(currentUserId, displayName, phone)
            if (result.isSuccess) {
                _uiState.update { current ->
                    current.copy(
                        bookingForm = current.bookingForm.copy(
                            customerName = displayName.trim().take(100)
                                .ifBlank { current.bookingForm.customerName },
                            phoneNumber = phone.trim().take(25)
                                .ifBlank { current.bookingForm.phoneNumber },
                        )
                    )
                }
            }
            onResult(result.isSuccess)
        }
    }

    fun cancelOwnBooking(
        bookingId: String,
        onResult: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            val result = repository.cancelOwnBooking(bookingId)
            onResult(result.isSuccess)
        }
    }

    fun deleteBooking(
        bookingId: String,
        onResult: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            val result = repository.deleteBooking(bookingId)
            onResult(result.isSuccess)
        }
    }

    fun adminSetStatus(
        bookingId: String,
        status: BookingStatus,
        onResult: (Boolean) -> Unit,
    ) {
        if (!isAdmin) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            val result = repository.adminUpdateBookingStatus(bookingId, status)
            onResult(result.isSuccess)
        }
    }

    fun adminUpdatePayment(
        bookingId: String,
        totalAmount: Long,
        advancePayment: Long,
        onResult: (Boolean) -> Unit,
    ) {
        if (!isAdmin) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            val result = repository.adminUpdateBookingPayment(bookingId, totalAmount, advancePayment)
            onResult(result.isSuccess)
        }
    }

    fun buildWhatsAppMessageForRecord(record: BookingRecord): String = buildWhatsAppMessage(
        name = record.customerName,
        phone = record.phoneNumber,
        service = record.eventType,
        packageName = record.packageName.ifBlank { "Standard Package" },
        eventDate = record.eventDate.takeIf { it.isNotBlank() },
        details = record.details,
    )

    private fun buildWhatsAppMessage(
        name: String,
        phone: String,
        service: String,
        packageName: String,
        eventDate: String?,
        details: String,
    ): String {
        val combinedDetails = buildString {
            if (!eventDate.isNullOrBlank()) {
                append(eventDate)
                if (details.isNotBlank()) {
                    append(" — ")
                }
            }
            append(details)
        }.ifBlank { "Not specified" }

        return buildString {
            appendLine("SONU PHOTOGRAPHY Booking")
            appendLine("Name: $name")
            appendLine("Phone: $phone")
            appendLine("Event Type: $service")
            appendLine("Package: $packageName")
            append("Details: $combinedDetails")
        }
    }

    fun formatDate(millis: Long): String {
        val formatter = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return formatter.format(Date(millis))
    }

    private fun normalizeUtcDayStart(millis: Long): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun startOfTodayUtcMillis(): Long {
        val localNow = Calendar.getInstance()
        val utcDay = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localNow.get(Calendar.YEAR),
                localNow.get(Calendar.MONTH),
                localNow.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0,
            )
        }
        return utcDay.timeInMillis
    }

    private fun currentMonthUtcBounds(): Pair<Long, Long> {
        val localNow = Calendar.getInstance()
        val start = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(localNow.get(Calendar.YEAR), localNow.get(Calendar.MONTH), 1, 0, 0, 0)
        }
        val end = (start.clone() as Calendar).apply {
            add(Calendar.MONTH, 1)
        }
        return start.timeInMillis to end.timeInMillis
    }

    private companion object {
        const val TAG = "StudioViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
        const val ONE_DAY_MILLIS = 86_400_000L
    }
}
