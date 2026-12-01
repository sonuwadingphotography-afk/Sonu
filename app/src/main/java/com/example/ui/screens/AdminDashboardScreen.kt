package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AdminDateFilter
import com.example.model.BookingRecord
import com.example.model.BookingStatus
import com.example.model.UiState
import com.example.ui.components.GoldSectionHeader
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.StudioFooter
import com.example.ui.theme.BronzeGlow
import com.example.ui.theme.EspressoBackground
import com.example.ui.theme.WhatsAppEmerald
import com.example.util.formatInr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    bookingsState: UiState<List<BookingRecord>>,
    searchQuery: String,
    selectedStatusFilter: BookingStatus?,
    selectedDateFilter: AdminDateFilter,
    customDateLabel: String?,
    hasNotificationPermission: Boolean,
    isGujarati: Boolean,
    filterBookings: (List<BookingRecord>) -> List<BookingRecord>,
    onToggleLanguage: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onStatusFilterChange: (BookingStatus?) -> Unit,
    onDateFilterChange: (AdminDateFilter, Long?) -> Unit,
    onConfirmBooking: (String) -> Unit,
    onRejectBooking: (String) -> Unit,
    onCancelBooking: (String) -> Unit,
    onUpdatePayment: (bookingId: String, totalAmount: Long, advancePayment: Long) -> Unit,
    onCallCustomer: (String) -> Unit,
    onWhatsAppCustomer: (BookingRecord) -> Unit,
    onNavigateBackHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onNavigateBackHome)

    var showCustomDatePicker by remember { mutableStateOf(false) }
    var editingPaymentRecord by remember { mutableStateOf<BookingRecord?>(null) }

    if (showCustomDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showCustomDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val picked = datePickerState.selectedDateMillis
                        if (picked != null) {
                            onDateFilterChange(AdminDateFilter.CUSTOM_DATE, picked)
                        }
                        showCustomDatePicker = false
                    }
                ) {
                    Text(
                        text = "OK",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDatePicker = false }) {
                    Text(
                        text = if (isGujarati) "રદ કરો" else "Cancel",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    editingPaymentRecord?.let { record ->
        PaymentEditDialog(
            record = record,
            isGujarati = isGujarati,
            onDismiss = { editingPaymentRecord = null },
            onSave = { total, advance ->
                onUpdatePayment(record.id, total, advance)
                editingPaymentRecord = null
            },
        )
    }

    val allBookings = (bookingsState as? UiState.Success)?.data.orEmpty()
    val filteredBookings = remember(
        allBookings,
        searchQuery,
        selectedStatusFilter,
        selectedDateFilter,
        customDateLabel,
    ) {
        filterBookings(allBookings)
    }

    val pendingCount = allBookings.count { it.parsedStatus == BookingStatus.PENDING }
    val confirmedCount = allBookings.count { it.parsedStatus == BookingStatus.CONFIRMED }
    val activeFinancialBookings = allBookings.filter {
        it.parsedStatus != BookingStatus.REJECTED && it.parsedStatus != BookingStatus.CANCELLED
    }
    val totalAdvanceCollected = activeFinancialBookings.sumOf { it.advancePayment }
    val totalRemainingBalance = activeFinancialBookings.sumOf { it.computedRemaining }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        item(key = "admin_top_bar") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = stringResource(id = R.string.admin_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Text(
                            text = stringResource(id = R.string.brand_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        IconButton(
                            onClick = onRequestNotificationPermission,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("admin_notifications_button"),
                        ) {
                            Icon(
                                imageVector = if (hasNotificationPermission) {
                                    Icons.Rounded.NotificationsActive
                                } else {
                                    Icons.Rounded.NotificationsNone
                                },
                                contentDescription = stringResource(id = R.string.cd_notifications),
                                tint = if (hasNotificationPermission) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }

                        LanguageToggleChip(
                            isGujarati = isGujarati,
                            onToggle = onToggleLanguage,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                GoldSectionHeader(
                    title = stringResource(
                        id = if (isGujarati) R.string.admin_dashboard_title_gu
                        else R.string.admin_dashboard_title_en
                    ),
                )
            }
        }

        // KPI Summary Bento
        item(key = "admin_kpis") {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp)
                    .padding(top = 14.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    KpiStatCard(
                        label = stringResource(
                            id = if (isGujarati) R.string.admin_kpi_total_gu else R.string.admin_kpi_total_en
                        ),
                        value = allBookings.size.toString(),
                        accent = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    KpiStatCard(
                        label = stringResource(
                            id = if (isGujarati) R.string.admin_kpi_pending_gu else R.string.admin_kpi_pending_en
                        ),
                        value = pendingCount.toString(),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    KpiStatCard(
                        label = stringResource(
                            id = if (isGujarati) R.string.admin_kpi_confirmed_gu else R.string.admin_kpi_confirmed_en
                        ),
                        value = confirmedCount.toString(),
                        accent = WhatsAppEmerald,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    KpiStatCard(
                        label = stringResource(
                            id = if (isGujarati) R.string.admin_kpi_advance_gu else R.string.admin_kpi_advance_en
                        ),
                        value = formatInr(totalAdvanceCollected),
                        accent = WhatsAppEmerald,
                        modifier = Modifier.weight(1f),
                    )
                    KpiStatCard(
                        label = stringResource(
                            id = if (isGujarati) R.string.admin_kpi_remaining_gu else R.string.admin_kpi_remaining_en
                        ),
                        value = formatInr(totalRemainingBalance),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Search & Filters
        item(key = "admin_search_and_filters") {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp)
                    .padding(top = 14.dp, bottom = 12.dp),
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = stringResource(
                                id = if (isGujarati) R.string.admin_search_hint_gu
                                else R.string.admin_search_hint_en
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = stringResource(id = R.string.cd_close),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_search_input"),
                )

                // Status Filter Row
                val statusOptions = listOf(
                    null,
                    BookingStatus.PENDING,
                    BookingStatus.CONFIRMED,
                    BookingStatus.REJECTED,
                    BookingStatus.CANCELLED,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(statusOptions) { status ->
                        val selected = selectedStatusFilter == status
                        val label = when (status) {
                            null -> stringResource(
                                id = if (isGujarati) R.string.filter_all_gu else R.string.filter_all_en
                            )
                            BookingStatus.PENDING -> stringResource(
                                id = if (isGujarati) R.string.status_pending_gu else R.string.status_pending_en
                            )
                            BookingStatus.CONFIRMED -> stringResource(
                                id = if (isGujarati) R.string.status_confirmed_gu else R.string.status_confirmed_en
                            )
                            BookingStatus.REJECTED -> stringResource(
                                id = if (isGujarati) R.string.status_rejected_gu else R.string.status_rejected_en
                            )
                            BookingStatus.CANCELLED -> stringResource(
                                id = if (isGujarati) R.string.status_cancelled_gu else R.string.status_cancelled_en
                            )
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { onStatusFilterChange(status) },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                selectedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.testTag(
                                "admin_status_filter_${status?.name?.lowercase() ?: "all"}"
                            ),
                        )
                    }
                }

                // Date Filter Row
                val dateOptions = listOf(
                    AdminDateFilter.ALL,
                    AdminDateFilter.TODAY,
                    AdminDateFilter.UPCOMING,
                    AdminDateFilter.THIS_MONTH,
                    AdminDateFilter.CUSTOM_DATE,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(dateOptions) { filter ->
                        val selected = selectedDateFilter == filter
                        val label = when (filter) {
                            AdminDateFilter.ALL -> stringResource(
                                id = if (isGujarati) R.string.admin_date_all_gu else R.string.admin_date_all_en
                            )
                            AdminDateFilter.TODAY -> stringResource(
                                id = if (isGujarati) R.string.admin_date_today_gu else R.string.admin_date_today_en
                            )
                            AdminDateFilter.UPCOMING -> stringResource(
                                id = if (isGujarati) R.string.admin_date_upcoming_gu else R.string.admin_date_upcoming_en
                            )
                            AdminDateFilter.THIS_MONTH -> stringResource(
                                id = if (isGujarati) R.string.admin_date_month_gu else R.string.admin_date_month_en
                            )
                            AdminDateFilter.CUSTOM_DATE -> customDateLabel ?: stringResource(
                                id = if (isGujarati) R.string.admin_date_pick_gu else R.string.admin_date_pick_en
                            )
                        }
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (filter == AdminDateFilter.CUSTOM_DATE) {
                                    showCustomDatePicker = true
                                } else {
                                    onDateFilterChange(filter, null)
                                }
                            },
                            leadingIcon = if (filter == AdminDateFilter.CUSTOM_DATE) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            } else null,
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = EspressoBackground,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                selectedContainerColor = BronzeGlow,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                                selectedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.testTag("admin_date_filter_${filter.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        // Real-Time Bookings Feed
        when (bookingsState) {
            is UiState.Loading -> {
                item(key = "admin_loading") {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.5.dp,
                        )
                    }
                }
            }

            is UiState.Error -> {
                item(key = "admin_error") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 840.dp),
                    ) {
                        Text(
                            text = bookingsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }

            is UiState.Success -> {
                if (filteredBookings.isEmpty()) {
                    item(key = "admin_empty") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 840.dp),
                        ) {
                            Text(
                                text = stringResource(
                                    id = if (isGujarati) R.string.admin_empty_gu else R.string.admin_empty_en
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                            )
                        }
                    }
                } else {
                    items(items = filteredBookings, key = { it.id }) { booking ->
                        AdminBookingCard(
                            booking = booking,
                            isGujarati = isGujarati,
                            onConfirm = { onConfirmBooking(booking.id) },
                            onReject = { onRejectBooking(booking.id) },
                            onCancel = { onCancelBooking(booking.id) },
                            onEditPayment = { editingPaymentRecord = booking },
                            onCall = { onCallCustomer(booking.phoneNumber) },
                            onWhatsApp = { onWhatsAppCustomer(booking) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 840.dp)
                                .padding(bottom = 14.dp),
                        )
                    }
                }
            }
        }

        item(key = "admin_footer") {
            StudioFooter()
        }
    }
}

@Composable
private fun KpiStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AdminBookingCard(
    booking: BookingRecord,
    isGujarati: Boolean,
    onConfirm: () -> Unit,
    onReject: () -> Unit,
    onCancel: () -> Unit,
    onEditPayment: () -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val status = booking.parsedStatus
    val statusColor = when (status) {
        BookingStatus.CONFIRMED -> WhatsAppEmerald
        BookingStatus.PENDING -> MaterialTheme.colorScheme.primary
        BookingStatus.REJECTED -> MaterialTheme.colorScheme.error
        BookingStatus.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val statusLabel = stringResource(
        id = when (status) {
            BookingStatus.PENDING -> if (isGujarati) R.string.status_pending_gu else R.string.status_pending_en
            BookingStatus.CONFIRMED -> if (isGujarati) R.string.status_confirmed_gu else R.string.status_confirmed_en
            BookingStatus.REJECTED -> if (isGujarati) R.string.status_rejected_gu else R.string.status_rejected_en
            BookingStatus.CANCELLED -> if (isGujarati) R.string.status_cancelled_gu else R.string.status_cancelled_en
        }
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
        modifier = modifier.testTag("admin_booking_card_${booking.id}"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            // Top Row: Customer name + phone + status pill
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = booking.customerName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = booking.phoneNumber,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = statusColor.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            // Event Type, Package, Event Date chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = BronzeGlow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = "${booking.eventType} · ${booking.packageName.ifBlank { "Standard" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }

                if (booking.eventDate.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = booking.eventDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            if (booking.details.isNotBlank()) {
                Text(
                    text = booking.details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Financial Breakdown Strip (Total, Advance, Remaining)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = EspressoBackground,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    FinancialColumn(
                        label = stringResource(
                            id = if (isGujarati) R.string.admin_label_total_gu else R.string.admin_label_total_en
                        ),
                        value = formatInr(booking.totalAmount),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    FinancialColumn(
                        label = stringResource(
                            id = if (isGujarati) R.string.admin_label_advance_gu else R.string.admin_label_advance_en
                        ),
                        value = formatInr(booking.advancePayment),
                        color = WhatsAppEmerald,
                    )
                    FinancialColumn(
                        label = stringResource(
                            id = if (isGujarati) R.string.admin_label_balance_gu else R.string.admin_label_balance_en
                        ),
                        value = formatInr(booking.computedRemaining),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            // Quick Customer Contact + Update Payment Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = onEditPayment,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("admin_edit_payment_${booking.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            id = if (isGujarati) R.string.admin_action_payment_gu
                            else R.string.admin_action_payment_en
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = onWhatsApp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("admin_whatsapp_${booking.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Chat,
                        contentDescription = stringResource(id = R.string.cd_whatsapp),
                        tint = WhatsAppEmerald,
                        modifier = Modifier.size(18.dp),
                    )
                }

                OutlinedButton(
                    onClick = onCall,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("admin_call_${booking.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = stringResource(id = R.string.cd_call),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )

            // Admin Workflow Actions: Confirm / Reject / Cancel
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = onConfirm,
                    enabled = status != BookingStatus.CONFIRMED,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WhatsAppEmerald.copy(alpha = 0.88f),
                        contentColor = Color(0xFF0A1F12),
                        disabledContainerColor = WhatsAppEmerald.copy(alpha = 0.22f),
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("admin_confirm_${booking.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(
                            id = if (isGujarati) R.string.admin_action_confirm_gu
                            else R.string.admin_action_confirm_en
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = onReject,
                    enabled = status != BookingStatus.REJECTED,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.error.copy(alpha = if (status != BookingStatus.REJECTED) 0.7f else 0.25f),
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("admin_reject_${booking.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(
                            id = if (isGujarati) R.string.admin_action_reject_gu
                            else R.string.admin_action_reject_en
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = onCancel,
                    enabled = status != BookingStatus.CANCELLED,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = if (status != BookingStatus.CANCELLED) 0.8f else 0.3f),
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("admin_cancel_${booking.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cancel,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(
                            id = if (isGujarati) R.string.admin_action_cancel_gu
                            else R.string.admin_action_cancel_en
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun FinancialColumn(
    label: String,
    value: String,
    color: Color,
) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = color,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun PaymentEditDialog(
    record: BookingRecord,
    isGujarati: Boolean,
    onDismiss: () -> Unit,
    onSave: (totalAmount: Long, advancePayment: Long) -> Unit,
) {
    var totalText by remember(record.id) { mutableStateOf(record.totalAmount.toString()) }
    var advanceText by remember(record.id) { mutableStateOf(record.advancePayment.toString()) }

    val parsedTotal = totalText.trim().toLongOrNull() ?: 0L
    val parsedAdvance = advanceText.trim().toLongOrNull() ?: 0L
    val isValid = parsedTotal in 0L..100_000_000L && parsedAdvance in 0L..parsedTotal
    val previewBalance = (parsedTotal - parsedAdvance).coerceAtLeast(0L)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.primary,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = {
            Text(
                text = stringResource(
                    id = if (isGujarati) R.string.admin_payment_dialog_title_gu
                    else R.string.admin_payment_dialog_title_en
                ),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "${record.customerName} · ${record.eventType} (${record.packageName})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = totalText,
                    onValueChange = { input -> totalText = input.filter { it.isDigit() }.take(9) },
                    label = {
                        Text(
                            text = stringResource(
                                id = if (isGujarati) R.string.admin_label_total_gu else R.string.admin_label_total_en
                            ) + " (₹)"
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_total_input"),
                )

                OutlinedTextField(
                    value = advanceText,
                    onValueChange = { input -> advanceText = input.filter { it.isDigit() }.take(9) },
                    label = {
                        Text(
                            text = stringResource(
                                id = if (isGujarati) R.string.admin_label_advance_gu else R.string.admin_label_advance_en
                            ) + " (₹)"
                        )
                    },
                    isError = !isValid,
                    supportingText = if (!isValid) {
                        {
                            Text(
                                text = if (isGujarati) "એડવાન્સ કુલ રકમથી વધુ ન હોઈ શકે"
                                else "Advance cannot exceed total amount"
                            )
                        }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_advance_input"),
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EspressoBackground,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = stringResource(
                                id = if (isGujarati) R.string.admin_label_balance_gu else R.string.admin_label_balance_en
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = formatInr(previewBalance),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(parsedTotal, parsedAdvance) },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.testTag("payment_save_button"),
            ) {
                Text(
                    text = if (isGujarati) "સેવ કરો" else "Save",
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = if (isGujarati) "રદ કરો" else "Cancel",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}
