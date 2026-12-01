package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BookingRecord
import com.example.model.BookingStatus
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.GoldSectionHeader
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.StudioFooter
import com.example.ui.theme.BronzeGlow
import com.example.ui.theme.EspressoBackground
import com.example.ui.theme.WhatsAppEmerald
import com.example.util.formatInr

@Composable
fun AccountScreen(
    displayName: String,
    email: String?,
    phoneNumber: String?,
    isAdmin: Boolean,
    profileState: UiState<UserProfile?>,
    bookingsState: UiState<List<BookingRecord>>,
    isGujarati: Boolean,
    onToggleLanguage: () -> Unit,
    onSaveProfile: (displayName: String, phone: String) -> Unit,
    onCreateBooking: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onResendWhatsApp: (BookingRecord) -> Unit,
    onCancelBooking: (String) -> Unit,
    onDeleteBooking: (String) -> Unit,
    onSignOut: () -> Unit,
    onNavigateBackHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onNavigateBackHome)

    val loadedProfile = (profileState as? UiState.Success)?.data
    val effectiveName = loadedProfile?.displayName?.takeIf { it.isNotBlank() }
        ?: displayName.ifBlank { "Sonu Studio Client" }
    val effectiveEmail = loadedProfile?.email?.takeIf { it.isNotBlank() } ?: email.orEmpty()
    val savedPhone = loadedProfile?.phone?.takeIf { it.isNotBlank() } ?: phoneNumber.orEmpty()
    val isVerifiedMobileUser = !isAdmin && !phoneNumber.isNullOrBlank()

    var nameInput by remember {
        mutableStateOf(if (effectiveName == "Sonu Studio Client") "" else effectiveName)
    }
    var phoneInput by remember { mutableStateOf(savedPhone) }

    LaunchedEffect(loadedProfile?.displayName) {
        val loadedName = loadedProfile?.displayName.orEmpty()
        if (loadedName.isNotBlank() && loadedName != "Sonu Studio Client" && nameInput.isBlank()) {
            nameInput = loadedName
        }
    }
    LaunchedEffect(savedPhone) {
        if (savedPhone.isNotBlank() && phoneInput.isBlank()) {
            phoneInput = savedPhone
        }
    }

    val initialChar = effectiveName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        item(key = "account_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(id = R.string.brand_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LanguageToggleChip(
                        isGujarati = isGujarati,
                        onToggle = onToggleLanguage,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                GoldSectionHeader(
                    title = stringResource(
                        id = if (isGujarati) R.string.account_title_gu else R.string.account_title_en
                    ),
                )
            }
        }

        item(key = "profile_card") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(top = 14.dp),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(18.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(56.dp)
                                .background(BronzeGlow, CircleShape)
                                .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape),
                        ) {
                            Text(
                                text = initialChar,
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = effectiveName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (isAdmin) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                    ) {
                                        Text(
                                            text = stringResource(id = R.string.admin_badge),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            if (isVerifiedMobileUser) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = WhatsAppEmerald,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "${phoneNumber.orEmpty()} · " + stringResource(
                                            id = if (isGujarati) R.string.account_verified_mobile_gu
                                            else R.string.account_verified_mobile_en
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WhatsAppEmerald,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            } else if (effectiveEmail.isNotBlank()) {
                                Text(
                                    text = effectiveEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    if (isAdmin) {
                        Button(
                            onClick = onOpenAdminDashboard,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("account_open_admin_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    id = if (isGujarati) R.string.admin_dashboard_title_gu
                                    else R.string.admin_dashboard_title_en
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    )

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(100) },
                        placeholder = {
                            Text(
                                text = stringResource(
                                    id = if (isGujarati) R.string.hint_name_gu else R.string.hint_name_en
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = EspressoBackground,
                            unfocusedContainerColor = EspressoBackground,
                            focusedTextColor = MaterialTheme.colorScheme.onBackground,
                            unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                            focusedLeadingIconColor = MaterialTheme.colorScheme.primary,
                            unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("account_name_input"),
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = { phoneInput = it.take(30) },
                            readOnly = isVerifiedMobileUser,
                            placeholder = {
                                Text(
                                    text = stringResource(
                                        id = if (isGujarati) R.string.hint_phone_gu else R.string.hint_phone_en
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Phone,
                                    contentDescription = null,
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                focusedContainerColor = EspressoBackground,
                                unfocusedContainerColor = EspressoBackground,
                                focusedTextColor = MaterialTheme.colorScheme.onBackground,
                                unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                                focusedLeadingIconColor = MaterialTheme.colorScheme.primary,
                                unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("account_phone_input"),
                        )

                        val hasChanges = (nameInput.trim().isNotBlank() && nameInput.trim() != effectiveName) ||
                            (phoneInput.trim().isNotBlank() && phoneInput.trim() != savedPhone)

                        Button(
                            onClick = { onSaveProfile(nameInput, phoneInput) },
                            enabled = hasChanges,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("account_save_phone_button"),
                        ) {
                            Text(
                                text = stringResource(
                                    id = if (isGujarati) R.string.account_profile_save_gu
                                    else R.string.account_profile_save_en
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onSignOut,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("account_sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = stringResource(id = R.string.cd_sign_out),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                id = if (isGujarati) R.string.btn_sign_out_gu else R.string.btn_sign_out_en
                            ),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }

        item(key = "my_bookings_header") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(top = 22.dp, bottom = 12.dp),
            ) {
                GoldSectionHeader(
                    title = stringResource(
                        id = if (isGujarati) R.string.section_my_bookings_gu else R.string.section_my_bookings_en
                    ),
                )
            }
        }

        when (bookingsState) {
            is UiState.Loading -> {
                item(key = "bookings_loading") {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.5.dp,
                        )
                    }
                }
            }

            is UiState.Error -> {
                item(key = "bookings_error") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp),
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
                val bookings = bookingsState.data
                if (bookings.isEmpty()) {
                    item(key = "bookings_empty") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(24.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EventNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp),
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(
                                        id = if (isGujarati) R.string.empty_bookings_title_gu
                                        else R.string.empty_bookings_title_en
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(
                                        id = if (isGujarati) R.string.empty_bookings_subtitle_gu
                                        else R.string.empty_bookings_subtitle_en
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = onCreateBooking,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("empty_bookings_cta_button"),
                                ) {
                                    Text(
                                        text = stringResource(
                                            id = if (isGujarati) R.string.action_book_now_gu
                                            else R.string.action_book_now_en
                                        ),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(items = bookings, key = { it.id }) { record ->
                        CustomerBookingCard(
                            record = record,
                            isGujarati = isGujarati,
                            onResendWhatsApp = { onResendWhatsApp(record) },
                            onCancel = { onCancelBooking(record.id) },
                            onDelete = { onDeleteBooking(record.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp)
                                .padding(bottom = 12.dp),
                        )
                    }
                }
            }
        }

        item(key = "account_footer") {
            StudioFooter()
        }
    }
}

@Composable
private fun CustomerBookingCard(
    record: BookingRecord,
    isGujarati: Boolean,
    onResendWhatsApp: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val status = record.parsedStatus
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
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.42f)),
        modifier = modifier.testTag("booking_history_card_${record.id}"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.eventType,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    if (record.packageName.isNotBlank()) {
                        Text(
                            text = record.packageName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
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

            Text(
                text = "${record.customerName} · ${record.phoneNumber}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (record.eventDate.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = record.eventDate,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (record.totalAmount > 0L || record.advancePayment > 0L) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EspressoBackground,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        PaymentMiniStat(
                            label = stringResource(
                                id = if (isGujarati) R.string.admin_label_total_gu else R.string.admin_label_total_en
                            ),
                            value = formatInr(record.totalAmount),
                        )
                        PaymentMiniStat(
                            label = stringResource(
                                id = if (isGujarati) R.string.admin_label_advance_gu else R.string.admin_label_advance_en
                            ),
                            value = formatInr(record.advancePayment),
                            accent = WhatsAppEmerald,
                        )
                        PaymentMiniStat(
                            label = stringResource(
                                id = if (isGujarati) R.string.admin_label_balance_gu else R.string.admin_label_balance_en
                            ),
                            value = formatInr(record.computedRemaining),
                            accent = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            if (record.details.isNotBlank()) {
                Text(
                    text = record.details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                TextButton(
                    onClick = onResendWhatsApp,
                    modifier = Modifier.testTag("booking_resend_whatsapp_${record.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Chat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            id = if (isGujarati) R.string.action_resend_whatsapp_gu
                            else R.string.action_resend_whatsapp_en
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                if (status == BookingStatus.PENDING) {
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("booking_cancel_${record.id}"),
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
                                id = if (isGujarati) R.string.action_cancel_booking_gu
                                else R.string.action_cancel_booking_en
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("booking_delete_${record.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(
                            id = if (isGujarati) R.string.action_delete_booking_gu
                            else R.string.action_delete_booking_en
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun PaymentMiniStat(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            fontWeight = FontWeight.Bold,
        )
    }
}
