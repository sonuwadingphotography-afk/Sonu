package com.example

import android.Manifest
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.StudioBookingRepository
import com.example.data.authStateFlow
import com.example.data.signOutUser
import com.example.model.AdminConfig
import com.example.model.AppLanguage
import com.example.model.BookingStatus
import com.example.model.StudioTab
import com.example.ui.components.PhotoLightboxOverlay
import com.example.ui.components.ServiceDetailBottomSheet
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BookingScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.StudioHomeScreen
import com.example.ui.theme.SonuPhotographyTheme
import com.example.util.BookingNotificationHelper
import com.example.util.StudioIntents
import com.example.viewmodel.StudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BookingNotificationHelper.ensureNotificationChannel(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            SonuPhotographyTheme {
                SonuPhotographyRoot()
            }
        }
    }
}

private data class NavDestination(
    val tab: StudioTab,
    val labelGuRes: Int,
    val labelEnRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val customerDestinations = listOf(
    NavDestination(
        tab = StudioTab.STUDIO,
        labelGuRes = R.string.tab_studio_gu,
        labelEnRes = R.string.tab_studio_en,
        selectedIcon = Icons.Rounded.PhotoCamera,
        unselectedIcon = Icons.Outlined.PhotoCamera,
        testTag = "nav_tab_studio",
    ),
    NavDestination(
        tab = StudioTab.GALLERY,
        labelGuRes = R.string.tab_gallery_gu,
        labelEnRes = R.string.tab_gallery_en,
        selectedIcon = Icons.Rounded.Collections,
        unselectedIcon = Icons.Outlined.Collections,
        testTag = "nav_tab_gallery",
    ),
    NavDestination(
        tab = StudioTab.BOOKING,
        labelGuRes = R.string.tab_booking_gu,
        labelEnRes = R.string.tab_booking_en,
        selectedIcon = Icons.Rounded.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_tab_booking",
    ),
    NavDestination(
        tab = StudioTab.ACCOUNT,
        labelGuRes = R.string.tab_account_gu,
        labelEnRes = R.string.tab_account_en,
        selectedIcon = Icons.Rounded.AccountCircle,
        unselectedIcon = Icons.Outlined.AccountCircle,
        testTag = "nav_tab_account",
    ),
)

private val adminDestination = NavDestination(
    tab = StudioTab.ADMIN,
    labelGuRes = R.string.tab_admin_gu,
    labelEnRes = R.string.tab_admin_en,
    selectedIcon = Icons.Rounded.AdminPanelSettings,
    unselectedIcon = Icons.Outlined.AdminPanelSettings,
    testTag = "nav_tab_admin",
)

@Composable
fun SonuPhotographyRoot() {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val scope = rememberCoroutineScope()

    var language by rememberSaveable { mutableStateOf(AppLanguage.GUJARATI) }
    val isGujarati = language == AppLanguage.GUJARATI
    var externalAuthError by remember { mutableStateOf<String?>(null) }

    val toggleLanguage = {
        language = if (language == AppLanguage.GUJARATI) {
            AppLanguage.ENGLISH
        } else {
            AppLanguage.GUJARATI
        }
    }

    val adminDeniedMsg = stringResource(
        id = if (isGujarati) R.string.auth_admin_denied_gu else R.string.auth_admin_denied_en
    )

    val user = currentUser
    val isAuthorizedAdmin = remember(user) { AdminConfig.isAuthorizedAdmin(user) }
    val isPhoneCustomer = remember(user) {
        user != null && user.providerData.any { it.providerId == PhoneAuthProvider.PROVIDER_ID }
    }
    val isValidSession = user != null && (isAuthorizedAdmin || isPhoneCustomer)

    // Defense-in-depth: if a non-admin Google account ever lands here, sign out immediately
    LaunchedEffect(user?.uid, isValidSession) {
        if (user != null && !isValidSession) {
            externalAuthError = adminDeniedMsg
            signOutUser(
                credentialManager = credentialManager,
                scope = scope,
            )
        }
    }

    if (!isValidSession) {
        // Unauthenticated gate: Customer Mobile OTP Login + Separate Secure Admin Login
        AuthScreen(
            isGujarati = isGujarati,
            onToggleLanguage = toggleLanguage,
            onAuthSuccess = { externalAuthError = null },
            externalErrorMessage = externalAuthError,
            onClearExternalError = { externalAuthError = null },
        )
    } else {
        val validUser = checkNotNull(user)
        // Key composition & ViewModel strictly by uid so sign-out / account switches tear down cleanly.
        key(validUser.uid) {
            AuthenticatedStudioApp(
                firebaseUser = validUser,
                isAdmin = isAuthorizedAdmin,
                isGujarati = isGujarati,
                onToggleLanguage = toggleLanguage,
            )
        }
    }
}

@Composable
private fun AuthenticatedStudioApp(
    firebaseUser: FirebaseUser,
    isAdmin: Boolean,
    isGujarati: Boolean,
    onToggleLanguage: () -> Unit,
) {
    val currentUserId = firebaseUser.uid
    val displayName = firebaseUser.displayName.orEmpty()
    val email = firebaseUser.email
    val phoneNumber = firebaseUser.phoneNumber
    val photoUrl = firebaseUser.photoUrl?.toString()
    val authProvider = if (isAdmin) "google" else "phone"

    // Resolve R.string.firestore_database_id at the DI factory boundary
    val viewModel: StudioViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StudioViewModel(
                    repository = StudioBookingRepository(db),
                    currentUserId = currentUserId,
                    isAdmin = isAdmin,
                    initialDisplayName = displayName,
                    initialEmail = email,
                    initialPhone = phoneNumber,
                    authProvider = authProvider,
                    initialPhotoUrl = photoUrl,
                )
            }
        },
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val userBookingsState by viewModel.userBookingsState.collectAsStateWithLifecycle()
    val adminBookingsState by viewModel.adminBookingsState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var hasNotificationPermission by remember {
        mutableStateOf(BookingNotificationHelper.hasNotificationPermission(context))
    }

    val notificationsEnabledGu = stringResource(id = R.string.admin_notifications_enabled_gu)
    val notificationsEnabledEn = stringResource(id = R.string.admin_notifications_enabled_en)
    val noAppErrorGu = stringResource(id = R.string.msg_no_app_error_gu)
    val noAppErrorEn = stringResource(id = R.string.msg_no_app_error_en)
    val copiedGu = stringResource(id = R.string.msg_copied_phone_gu)
    val copiedEn = stringResource(id = R.string.msg_copied_phone_en)
    val whatsappOpeningGu = stringResource(id = R.string.msg_whatsapp_opening_gu)
    val whatsappOpeningEn = stringResource(id = R.string.msg_whatsapp_opening_en)
    val bookingSavedGu = stringResource(id = R.string.msg_booking_saved_gu)
    val bookingSavedEn = stringResource(id = R.string.msg_booking_saved_en)
    val phoneSavedGu = stringResource(id = R.string.account_phone_saved_gu)
    val phoneSavedEn = stringResource(id = R.string.account_phone_saved_en)
    val bookingCancelledGu = stringResource(id = R.string.msg_booking_cancelled_gu)
    val bookingCancelledEn = stringResource(id = R.string.msg_booking_cancelled_en)
    val bookingDeletedGu = stringResource(id = R.string.msg_booking_deleted_gu)
    val bookingDeletedEn = stringResource(id = R.string.msg_booking_deleted_en)
    val statusUpdatedGu = stringResource(id = R.string.admin_msg_status_updated_gu)
    val statusUpdatedEn = stringResource(id = R.string.admin_msg_status_updated_en)
    val paymentUpdatedGu = stringResource(id = R.string.admin_msg_payment_updated_gu)
    val paymentUpdatedEn = stringResource(id = R.string.admin_msg_payment_updated_en)
    val newBookingAlertGu = stringResource(id = R.string.admin_msg_new_booking_gu)
    val newBookingAlertEn = stringResource(id = R.string.admin_msg_new_booking_en)

    fun showFeedback(message: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotificationPermission = granted
        if (granted) {
            showFeedback(if (isGujarati) notificationsEnabledGu else notificationsEnabledEn)
        }
    }

    fun requestNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            showFeedback(if (isGujarati) notificationsEnabledGu else notificationsEnabledEn)
        }
    }

    // Request notification permission automatically once for verified admin on Android 13+
    LaunchedEffect(isAdmin) {
        if (isAdmin && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Real-time new booking notifications for verified admin
    LaunchedEffect(isAdmin, viewModel) {
        if (isAdmin) {
            viewModel.newBookingAlerts.collect { booking ->
                BookingNotificationHelper.notifyNewBookingForAdmin(context, booking)
                val prefix = if (isGujarati) newBookingAlertGu else newBookingAlertEn
                showFeedback("$prefix: ${booking.customerName} (${booking.eventType})")
            }
        }
    }

    val destinations = remember(isAdmin) {
        if (isAdmin) customerDestinations + adminDestination else customerDestinations
    }

    fun launchDirectWhatsApp() {
        val opened = StudioIntents.openWhatsAppDirect(context)
        if (!opened) {
            showFeedback(if (isGujarati) noAppErrorGu else noAppErrorEn)
        }
    }

    fun launchDialer() {
        val opened = StudioIntents.dialStudio(context)
        if (!opened) {
            showFeedback(if (isGujarati) noAppErrorGu else noAppErrorEn)
        }
    }

    fun submitBooking() {
        viewModel.submitBooking { whatsAppMessage, savedToCloud, customerName, eventType, packageName ->
            if (savedToCloud) {
                BookingNotificationHelper.notifyBookingSubmitted(
                    context = context,
                    customerName = customerName,
                    eventType = eventType,
                    packageName = packageName,
                )
            }
            val opened = StudioIntents.openWhatsAppWithMessage(context, whatsAppMessage)
            when {
                savedToCloud && opened -> showFeedback(if (isGujarati) bookingSavedGu else bookingSavedEn)
                opened -> showFeedback(if (isGujarati) whatsappOpeningGu else whatsappOpeningEn)
                else -> showFeedback(if (isGujarati) noAppErrorGu else noAppErrorEn)
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val useNavRail = maxWidth >= 600.dp
        val isExpandedWidth = maxWidth >= 840.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        actionColor = MaterialTheme.colorScheme.primary,
                    )
                }
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 0.dp,
                    ) {
                        destinations.forEach { dest ->
                            val selected = uiState.selectedTab == dest.tab
                            val label = stringResource(
                                id = if (isGujarati) dest.labelGuRes else dest.labelEnRes
                            )
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        destinations.forEach { dest ->
                            val selected = uiState.selectedTab == dest.tab
                            val label = stringResource(
                                id = if (isGujarati) dest.labelGuRes else dest.labelEnRes
                            )
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Crossfade(
                        targetState = uiState.selectedTab,
                        label = "studio_tab_crossfade",
                    ) { currentTab ->
                        when (currentTab) {
                            StudioTab.STUDIO -> StudioHomeScreen(
                                services = uiState.services,
                                isGujarati = isGujarati,
                                isExpandedWidth = isExpandedWidth,
                                onToggleLanguage = onToggleLanguage,
                                onShareStudio = {
                                    StudioIntents.shareStudioContact(context, isGujarati)
                                },
                                onServiceClick = viewModel::openServiceDetail,
                                onQuickWhatsApp = ::launchDirectWhatsApp,
                                onQuickCall = ::launchDialer,
                                onGoToBooking = { viewModel.selectTab(StudioTab.BOOKING) },
                            )

                            StudioTab.GALLERY -> GalleryScreen(
                                items = uiState.filteredPortfolio,
                                selectedFilter = uiState.selectedGalleryFilter,
                                isGujarati = isGujarati,
                                isExpandedWidth = isExpandedWidth,
                                onSelectFilter = viewModel::selectGalleryFilter,
                                onToggleLanguage = onToggleLanguage,
                                onPhotoClick = viewModel::openLightbox,
                                onNavigateBackHome = { viewModel.selectTab(StudioTab.STUDIO) },
                            )

                            StudioTab.BOOKING -> BookingScreen(
                                formState = uiState.bookingForm,
                                formattedDate = uiState.bookingForm.eventDateMillis?.let(viewModel::formatDate),
                                isSubmitting = uiState.isSubmittingBooking,
                                isGujarati = isGujarati,
                                onToggleLanguage = onToggleLanguage,
                                onNameChange = viewModel::updateCustomerName,
                                onPhoneChange = viewModel::updatePhoneNumber,
                                onServiceSelect = viewModel::updateSelectedService,
                                onPackageSelect = viewModel::updateSelectedPackage,
                                onDateSelected = viewModel::updateEventDate,
                                onDetailsChange = viewModel::updateDetails,
                                onSubmitBooking = ::submitBooking,
                                onDirectWhatsApp = ::launchDirectWhatsApp,
                                onCallStudio = ::launchDialer,
                                onCopyPhone = {
                                    if (StudioIntents.copyPhoneNumber(context)) {
                                        showFeedback(if (isGujarati) copiedGu else copiedEn)
                                    }
                                },
                                onNavigateBackHome = { viewModel.selectTab(StudioTab.STUDIO) },
                            )

                            StudioTab.ACCOUNT -> AccountScreen(
                                displayName = displayName,
                                email = email,
                                phoneNumber = phoneNumber,
                                isAdmin = isAdmin,
                                profileState = userProfileState,
                                bookingsState = userBookingsState,
                                isGujarati = isGujarati,
                                onToggleLanguage = onToggleLanguage,
                                onSaveProfile = { updatedName, updatedPhone ->
                                    viewModel.updateProfileDetails(updatedName, updatedPhone) { ok ->
                                        if (ok) showFeedback(if (isGujarati) phoneSavedGu else phoneSavedEn)
                                    }
                                },
                                onCreateBooking = { viewModel.selectTab(StudioTab.BOOKING) },
                                onOpenAdminDashboard = { viewModel.selectTab(StudioTab.ADMIN) },
                                onResendWhatsApp = { record ->
                                    val msg = viewModel.buildWhatsAppMessageForRecord(record)
                                    val opened = StudioIntents.openWhatsAppWithMessage(context, msg)
                                    if (!opened) {
                                        showFeedback(if (isGujarati) noAppErrorGu else noAppErrorEn)
                                    }
                                },
                                onCancelBooking = { id ->
                                    viewModel.cancelOwnBooking(id) { ok ->
                                        if (ok) showFeedback(if (isGujarati) bookingCancelledGu else bookingCancelledEn)
                                    }
                                },
                                onDeleteBooking = { id ->
                                    viewModel.deleteBooking(id) { ok ->
                                        if (ok) showFeedback(if (isGujarati) bookingDeletedGu else bookingDeletedEn)
                                    }
                                },
                                onSignOut = {
                                    signOutUser(
                                        credentialManager = credentialManager,
                                        scope = coroutineScope,
                                    )
                                },
                                onNavigateBackHome = { viewModel.selectTab(StudioTab.STUDIO) },
                            )

                            StudioTab.ADMIN -> {
                                if (isAdmin) {
                                    AdminDashboardScreen(
                                        bookingsState = adminBookingsState,
                                        searchQuery = uiState.adminSearchQuery,
                                        selectedStatusFilter = uiState.adminStatusFilter,
                                        selectedDateFilter = uiState.adminDateFilter,
                                        customDateLabel = uiState.adminCustomDateMillis?.let(viewModel::formatDate),
                                        hasNotificationPermission = hasNotificationPermission,
                                        isGujarati = isGujarati,
                                        filterBookings = viewModel::filterAdminBookings,
                                        onToggleLanguage = onToggleLanguage,
                                        onRequestNotificationPermission = ::requestNotificationsIfNeeded,
                                        onSearchQueryChange = viewModel::updateAdminSearchQuery,
                                        onStatusFilterChange = viewModel::updateAdminStatusFilter,
                                        onDateFilterChange = viewModel::updateAdminDateFilter,
                                        onConfirmBooking = { id ->
                                            viewModel.adminSetStatus(id, BookingStatus.CONFIRMED) { ok ->
                                                if (ok) showFeedback(if (isGujarati) statusUpdatedGu else statusUpdatedEn)
                                            }
                                        },
                                        onRejectBooking = { id ->
                                            viewModel.adminSetStatus(id, BookingStatus.REJECTED) { ok ->
                                                if (ok) showFeedback(if (isGujarati) statusUpdatedGu else statusUpdatedEn)
                                            }
                                        },
                                        onCancelBooking = { id ->
                                            viewModel.adminSetStatus(id, BookingStatus.CANCELLED) { ok ->
                                                if (ok) showFeedback(if (isGujarati) statusUpdatedGu else statusUpdatedEn)
                                            }
                                        },
                                        onUpdatePayment = { id, total, advance ->
                                            viewModel.adminUpdatePayment(id, total, advance) { ok ->
                                                if (ok) showFeedback(if (isGujarati) paymentUpdatedGu else paymentUpdatedEn)
                                            }
                                        },
                                        onCallCustomer = { phone ->
                                            if (!StudioIntents.dialPhoneNumber(context, phone)) {
                                                showFeedback(if (isGujarati) noAppErrorGu else noAppErrorEn)
                                            }
                                        },
                                        onWhatsAppCustomer = { record ->
                                            val msg = "Hello ${record.customerName}, regarding your SONU PHOTOGRAPHY ${record.eventType} (${record.packageName}) booking."
                                            if (!StudioIntents.openWhatsAppToCustomer(context, record.phoneNumber, msg)) {
                                                showFeedback(if (isGujarati) noAppErrorGu else noAppErrorEn)
                                            }
                                        },
                                        onNavigateBackHome = { viewModel.selectTab(StudioTab.STUDIO) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Service Details Modal Sheet
        uiState.activeServiceDetail?.let { offer ->
            ServiceDetailBottomSheet(
                offer = offer,
                isGujarati = isGujarati,
                onDismiss = viewModel::dismissServiceDetail,
                onBookService = viewModel::bookService,
            )
        }

        // Full-Screen Portfolio Photo Lightbox
        AnimatedVisibility(
            visible = uiState.activeLightboxPhoto != null,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            uiState.activeLightboxPhoto?.let { photo ->
                PhotoLightboxOverlay(
                    item = photo,
                    isGujarati = isGujarati,
                    onDismiss = viewModel::dismissLightbox,
                    onBookCategory = viewModel::bookService,
                )
            }
        }
    }
}
