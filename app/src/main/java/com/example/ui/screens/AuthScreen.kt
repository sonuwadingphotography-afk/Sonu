package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.FirebasePhoneAuthManager
import com.example.data.PhoneAuthErrorType
import com.example.data.PhoneAuthValidator
import com.example.data.onGoogleSignInClicked
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.StudioFooter
import com.example.ui.theme.BronzeGlow
import com.example.ui.theme.EspressoBackground
import com.example.ui.theme.EspressoDeep
import com.example.ui.theme.WhatsAppEmerald
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay

private enum class AuthMode {
    CUSTOMER_OTP,
    ADMIN_GOOGLE,
}

private enum class CustomerOtpStep {
    ENTER_PHONE,
    VERIFY_OTP,
}

@Composable
fun AuthScreen(
    isGujarati: Boolean,
    onToggleLanguage: () -> Unit,
    onAuthSuccess: () -> Unit,
    externalErrorMessage: String? = null,
    onClearExternalError: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var authMode by rememberSaveable { mutableStateOf(AuthMode.CUSTOMER_OTP) }
    var otpStep by rememberSaveable { mutableStateOf(CustomerOtpStep.ENTER_PHONE) }

    var customerName by rememberSaveable { mutableStateOf("") }
    var mobileDigits by rememberSaveable { mutableStateOf("") }
    var otpCode by rememberSaveable { mutableStateOf("") }
    var verificationId by rememberSaveable { mutableStateOf("") }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var resendCooldownSeconds by rememberSaveable { mutableIntStateOf(0) }

    var isSendingOtp by remember { mutableStateOf(false) }
    var isVerifyingOtp by remember { mutableStateOf(false) }
    var isAdminSigningIn by remember { mutableStateOf(false) }

    var localErrorType by remember { mutableStateOf<PhoneAuthErrorType?>(null) }
    var customErrorMessage by remember { mutableStateOf<String?>(null) }
    var showOtpSentBanner by rememberSaveable { mutableStateOf(false) }

    // Live 60-second Resend OTP countdown timer
    LaunchedEffect(otpStep, resendCooldownSeconds) {
        if (otpStep == CustomerOtpStep.VERIFY_OTP && resendCooldownSeconds > 0) {
            delay(1000L)
            resendCooldownSeconds -= 1
        }
    }

    // Back press navigates smoothly from OTP verification -> phone entry, or Admin -> Customer
    BackHandler(enabled = authMode == AuthMode.ADMIN_GOOGLE || otpStep == CustomerOtpStep.VERIFY_OTP) {
        if (authMode == AuthMode.ADMIN_GOOGLE) {
            authMode = AuthMode.CUSTOMER_OTP
            customErrorMessage = null
            onClearExternalError()
        } else if (otpStep == CustomerOtpStep.VERIFY_OTP && !isVerifyingOtp) {
            otpStep = CustomerOtpStep.ENTER_PHONE
            otpCode = ""
            localErrorType = null
            customErrorMessage = null
            showOtpSentBanner = false
        }
    }

    val adminDeniedMsg = stringResource(
        id = if (isGujarati) R.string.auth_admin_denied_gu else R.string.auth_admin_denied_en
    )

    val resolvedErrorMessage: String? = externalErrorMessage
        ?: customErrorMessage
        ?: localErrorType?.let { mapPhoneErrorMessage(it, isGujarati) }

    fun clearErrors() {
        localErrorType = null
        customErrorMessage = null
        onClearExternalError()
    }

    fun triggerSendOtp(isResend: Boolean) {
        clearErrors()
        val clean = PhoneAuthValidator.sanitizeDigits(mobileDigits)
        if (!PhoneAuthValidator.isValidIndianMobile(clean)) {
            localErrorType = PhoneAuthErrorType.INVALID_PHONE
            return
        }
        isSendingOtp = true
        FirebasePhoneAuthManager.sendOtp(
            context = context,
            tenDigitMobile = clean,
            resendToken = if (isResend) resendToken else null,
            onCodeSent = { newVerificationId, newToken ->
                isSendingOtp = false
                verificationId = newVerificationId
                resendToken = newToken
                otpCode = ""
                otpStep = CustomerOtpStep.VERIFY_OTP
                resendCooldownSeconds = PhoneAuthValidator.RESEND_COOLDOWN_SECONDS
                showOtpSentBanner = true
            },
            onAutoVerified = { credential ->
                isSendingOtp = false
                isVerifyingOtp = true
                FirebasePhoneAuthManager.signInWithPhoneCredential(
                    credential = credential,
                    customerName = customerName,
                    onSuccess = {
                        isVerifyingOtp = false
                        onAuthSuccess()
                    },
                    onError = { errType, detail ->
                        isVerifyingOtp = false
                        localErrorType = errType
                        if (errType == PhoneAuthErrorType.GENERIC && !detail.isNullOrBlank()) {
                            customErrorMessage = detail
                        }
                    },
                    scope = scope,
                )
            },
            onError = { errType, detail ->
                isSendingOtp = false
                localErrorType = errType
                if (errType == PhoneAuthErrorType.GENERIC && !detail.isNullOrBlank()) {
                    customErrorMessage = detail
                }
            },
        )
    }

    fun triggerVerifyOtp() {
        clearErrors()
        if (!PhoneAuthValidator.isValidOtp(otpCode)) {
            localErrorType = PhoneAuthErrorType.INVALID_OTP
            return
        }
        isVerifyingOtp = true
        FirebasePhoneAuthManager.verifyOtpAndSignIn(
            verificationId = verificationId,
            otpCode = otpCode,
            customerName = customerName,
            onSuccess = {
                isVerifyingOtp = false
                onAuthSuccess()
            },
            onError = { errType, detail ->
                isVerifyingOtp = false
                localErrorType = errType
                if (errType == PhoneAuthErrorType.GENERIC && !detail.isNullOrBlank()) {
                    customErrorMessage = detail
                }
            },
            scope = scope,
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(EspressoBackground),
    ) {
        // Atmospheric wedding photography backdrop
        Image(
            painter = painterResource(id = R.drawable.img_service_cinematic),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.26f,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            EspressoDeep.copy(alpha = 0.58f),
                            BronzeGlow.copy(alpha = 0.55f),
                            EspressoBackground.copy(alpha = 0.96f),
                            EspressoBackground,
                        )
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth(),
            ) {
                LanguageToggleChip(
                    isGujarati = isGujarati,
                    onToggle = onToggleLanguage,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Gold-rimmed studio aperture logo
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(88.dp)
                    .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    .padding(5.dp)
                    .clip(CircleShape)
                    .background(EspressoBackground),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_app_icon),
                    contentDescription = stringResource(id = R.string.cd_studio_logo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(id = R.string.brand_title),
                style = MaterialTheme.typography.displaySmall.copy(
                    letterSpacing = 3.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(
                    id = if (isGujarati) R.string.brand_tagline_gu else R.string.brand_tagline_en
                ),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Primary Auth Card (Customer Mobile OTP vs Separate Secure Admin Login)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
            ) {
                AnimatedContent(
                    targetState = authMode,
                    label = "auth_mode_transition",
                ) { mode ->
                    when (mode) {
                        AuthMode.CUSTOMER_OTP -> CustomerOtpCardContent(
                            otpStep = otpStep,
                            isGujarati = isGujarati,
                            customerName = customerName,
                            mobileDigits = mobileDigits,
                            otpCode = otpCode,
                            resendCooldownSeconds = resendCooldownSeconds,
                            isSendingOtp = isSendingOtp,
                            isVerifyingOtp = isVerifyingOtp,
                            showOtpSentBanner = showOtpSentBanner,
                            errorMessage = resolvedErrorMessage,
                            onNameChange = { customerName = it.take(100) },
                            onMobileChange = { raw ->
                                mobileDigits = PhoneAuthValidator.sanitizeDigits(raw)
                                clearErrors()
                            },
                            onOtpChange = { raw ->
                                otpCode = PhoneAuthValidator.sanitizeDigits(raw, PhoneAuthValidator.OTP_LENGTH)
                                clearErrors()
                            },
                            onSendOtp = { triggerSendOtp(isResend = false) },
                            onVerifyOtp = { triggerVerifyOtp() },
                            onResendOtp = { triggerSendOtp(isResend = true) },
                            onChangeNumber = {
                                otpStep = CustomerOtpStep.ENTER_PHONE
                                otpCode = ""
                                showOtpSentBanner = false
                                clearErrors()
                            },
                        )

                        AuthMode.ADMIN_GOOGLE -> AdminGoogleCardContent(
                            isGujarati = isGujarati,
                            isSigningIn = isAdminSigningIn,
                            errorMessage = resolvedErrorMessage,
                            onSignInAdmin = {
                                clearErrors()
                                isAdminSigningIn = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isAdminSigningIn = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isAdminSigningIn = false
                                        customErrorMessage = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = {
                                        isAdminSigningIn = false
                                    },
                                    requireAuthorizedAdmin = true,
                                    unauthorizedAdminMessage = adminDeniedMsg,
                                )
                            },
                            onBackToCustomer = {
                                authMode = AuthMode.CUSTOMER_OTP
                                clearErrors()
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Separate Admin Login Portal Toggle (only shown when in Customer OTP mode)
            if (authMode == AuthMode.CUSTOMER_OTP) {
                TextButton(
                    onClick = {
                        clearErrors()
                        authMode = AuthMode.ADMIN_GOOGLE
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("switch_admin_login_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            id = if (isGujarati) R.string.auth_admin_portal_link_gu
                            else R.string.auth_admin_portal_link_en
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f, fill = true))
            StudioFooter()
        }
    }
}

@Composable
private fun CustomerOtpCardContent(
    otpStep: CustomerOtpStep,
    isGujarati: Boolean,
    customerName: String,
    mobileDigits: String,
    otpCode: String,
    resendCooldownSeconds: Int,
    isSendingOtp: Boolean,
    isVerifyingOtp: Boolean,
    showOtpSentBanner: Boolean,
    errorMessage: String?,
    onNameChange: (String) -> Unit,
    onMobileChange: (String) -> Unit,
    onOtpChange: (String) -> Unit,
    onSendOtp: () -> Unit,
    onVerifyOtp: () -> Unit,
    onResendOtp: () -> Unit,
    onChangeNumber: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(22.dp),
    ) {
        // Customer India (+91) pill badge
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhoneAndroid,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = stringResource(
                        id = if (isGujarati) R.string.auth_customer_badge_gu
                        else R.string.auth_customer_badge_en
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        AnimatedContent(
            targetState = otpStep,
            label = "customer_otp_step",
        ) { step ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                when (step) {
                    CustomerOtpStep.ENTER_PHONE -> {
                        Text(
                            text = stringResource(
                                id = if (isGujarati) R.string.auth_welcome_gu else R.string.auth_welcome_en
                            ),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = stringResource(
                                id = if (isGujarati) R.string.auth_subtitle_gu else R.string.auth_subtitle_en
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        // Optional Name field so Firestore profile is personalized on login
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = onNameChange,
                            enabled = !isSendingOtp,
                            label = {
                                Text(
                                    text = stringResource(
                                        id = if (isGujarati) R.string.auth_name_optional_label_gu
                                        else R.string.auth_name_optional_label_en
                                    )
                                )
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(
                                        id = if (isGujarati) R.string.auth_name_optional_hint_gu
                                        else R.string.auth_name_optional_hint_en
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next,
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                focusedContainerColor = EspressoBackground,
                                unfocusedContainerColor = EspressoBackground,
                                focusedTextColor = MaterialTheme.colorScheme.onBackground,
                                unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                                focusedLabelColor = MaterialTheme.colorScheme.primary,
                                unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                focusedLeadingIconColor = MaterialTheme.colorScheme.primary,
                                unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("otp_customer_name_input"),
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Fixed +91 India prefix + 10-digit mobile number input
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = BronzeGlow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .height(56.dp)
                                    .testTag("india_country_code_chip"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                ) {
                                    Text(
                                        text = stringResource(id = R.string.auth_country_name_india),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = stringResource(id = R.string.auth_country_code_india),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = mobileDigits,
                                onValueChange = onMobileChange,
                                enabled = !isSendingOtp,
                                label = {
                                    Text(
                                        text = stringResource(
                                            id = if (isGujarati) R.string.auth_mobile_label_gu
                                            else R.string.auth_mobile_label_en
                                        )
                                    )
                                },
                                placeholder = {
                                    Text(
                                        text = stringResource(
                                            id = if (isGujarati) R.string.auth_mobile_hint_gu
                                            else R.string.auth_mobile_hint_en
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                    )
                                },
                                trailingIcon = {
                                    Text(
                                        text = "${mobileDigits.length}/10",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (PhoneAuthValidator.isValidIndianMobile(mobileDigits)) {
                                            WhatsAppEmerald
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(end = 10.dp),
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        if (!isSendingOtp && mobileDigits.length == 10) {
                                            onSendOtp()
                                        }
                                    }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                    focusedContainerColor = EspressoBackground,
                                    unfocusedContainerColor = EspressoBackground,
                                    focusedTextColor = MaterialTheme.colorScheme.onBackground,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                                    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("otp_phone_input"),
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        AuthErrorBanner(errorMessage = errorMessage)

                        Button(
                            onClick = onSendOtp,
                            enabled = !isSendingOtp && mobileDigits.length == PhoneAuthValidator.MOBILE_LENGTH,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                disabledContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f),
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("send_otp_button"),
                        ) {
                            if (isSendingOtp) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.2.dp,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(
                                        id = if (isGujarati) R.string.auth_sending_otp_gu
                                        else R.string.auth_sending_otp_en
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Sms,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(
                                        id = if (isGujarati) R.string.btn_send_otp_gu
                                        else R.string.btn_send_otp_en
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    CustomerOtpStep.VERIFY_OTP -> {
                        Text(
                            text = stringResource(
                                id = if (isGujarati) R.string.auth_otp_title_gu else R.string.auth_otp_title_en
                            ),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = stringResource(
                                id = if (isGujarati) R.string.auth_otp_subtitle_gu
                                else R.string.auth_otp_subtitle_en
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Formatted +91 number with Change Number action
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EspressoBackground,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = PhoneAuthValidator.formatIndianDisplay(mobileDigits),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                                TextButton(
                                    onClick = onChangeNumber,
                                    enabled = !isVerifyingOtp && !isSendingOtp,
                                    modifier = Modifier.testTag("change_number_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(
                                            id = if (isGujarati) R.string.btn_change_number_gu
                                            else R.string.btn_change_number_en
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        if (showOtpSentBanner && errorMessage == null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = WhatsAppEmerald.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, WhatsAppEmerald.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_info_banner"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = WhatsAppEmerald,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = stringResource(
                                            id = if (isGujarati) R.string.auth_otp_sent_info_gu
                                            else R.string.auth_otp_sent_info_en
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WhatsAppEmerald,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // 6-Box OTP Code Input
                        OtpSixBoxField(
                            value = otpCode,
                            enabled = !isVerifyingOtp,
                            onValueChange = onOtpChange,
                            onDone = {
                                if (otpCode.length == PhoneAuthValidator.OTP_LENGTH && !isVerifyingOtp) {
                                    onVerifyOtp()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("otp_code_input"),
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        AuthErrorBanner(errorMessage = errorMessage)

                        Button(
                            onClick = onVerifyOtp,
                            enabled = !isVerifyingOtp && otpCode.length == PhoneAuthValidator.OTP_LENGTH,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                disabledContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f),
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("verify_otp_button"),
                        ) {
                            if (isVerifyingOtp) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.2.dp,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(
                                        id = if (isGujarati) R.string.auth_verifying_otp_gu
                                        else R.string.auth_verifying_otp_en
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(
                                        id = if (isGujarati) R.string.btn_verify_otp_gu
                                        else R.string.btn_verify_otp_en
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Resend OTP with live countdown timer
                        if (resendCooldownSeconds > 0) {
                            Text(
                                text = stringResource(
                                    id = if (isGujarati) R.string.auth_resend_timer_gu
                                    else R.string.auth_resend_timer_en,
                                    resendCooldownSeconds,
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(vertical = 8.dp)
                                    .testTag("resend_otp_countdown"),
                            )
                        } else {
                            TextButton(
                                onClick = onResendOtp,
                                enabled = !isSendingOtp && !isVerifyingOtp,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("resend_otp_button"),
                            ) {
                                if (isSendingOtp) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = MaterialTheme.colorScheme.primary,
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(
                                        id = if (isGujarati) R.string.btn_resend_otp_gu
                                        else R.string.btn_resend_otp_en
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OtpSixBoxField(
    value: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = true,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = modifier,
        decorationBox = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                repeat(PhoneAuthValidator.OTP_LENGTH) { index ->
                    val char = value.getOrNull(index)?.toString().orEmpty()
                    val isFocusedCell = index == value.length && enabled
                    val borderColor = when {
                        isFocusedCell -> MaterialTheme.colorScheme.primary
                        char.isNotEmpty() -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                        else -> MaterialTheme.colorScheme.outline
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(EspressoBackground)
                            .border(
                                width = if (isFocusedCell) 2.dp else 1.dp,
                                color = borderColor,
                                shape = RoundedCornerShape(12.dp),
                            ),
                    ) {
                        Text(
                            text = char,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun AdminGoogleCardContent(
    isGujarati: Boolean,
    isSigningIn: Boolean,
    errorMessage: String?,
    onSignInAdmin: () -> Unit,
    onBackToCustomer: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(22.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(54.dp)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), CircleShape),
        ) {
            Icon(
                imageVector = Icons.Rounded.AdminPanelSettings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(
                id = if (isGujarati) R.string.auth_admin_title_gu else R.string.auth_admin_title_en
            ),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(
                id = if (isGujarati) R.string.auth_admin_subtitle_gu else R.string.auth_admin_subtitle_en
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(18.dp))

        AuthErrorBanner(errorMessage = errorMessage)

        // Separate Secure Admin Login via Google Sign-In (Credential Manager GetSignInWithGoogleOption)
        Button(
            onClick = onSignInAdmin,
            enabled = !isSigningIn,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                disabledContentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("google_sign_in_button"),
        ) {
            if (isSigningIn) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(
                        id = if (isGujarati) R.string.auth_checking_gu else R.string.auth_checking_en
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Login,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(
                        id = if (isGujarati) R.string.btn_sign_in_google_gu else R.string.btn_sign_in_google_en
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Spacer(modifier = Modifier.height(8.dp))

        TextButton(
            onClick = onBackToCustomer,
            enabled = !isSigningIn,
            modifier = Modifier
                .height(48.dp)
                .testTag("back_to_customer_login_button"),
        ) {
            Text(
                text = stringResource(
                    id = if (isGujarati) R.string.auth_back_customer_gu else R.string.auth_back_customer_en
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun AuthErrorBanner(errorMessage: String?) {
    if (errorMessage != null) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp)
                .testTag("auth_error_banner"),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(16.dp),
                )
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun mapPhoneErrorMessage(errorType: PhoneAuthErrorType, isGujarati: Boolean): String {
    val resId = when (errorType) {
        PhoneAuthErrorType.INVALID_PHONE ->
            if (isGujarati) R.string.err_phone_invalid_gu else R.string.err_phone_invalid_en
        PhoneAuthErrorType.INVALID_OTP ->
            if (isGujarati) R.string.err_otp_invalid_gu else R.string.err_otp_invalid_en
        PhoneAuthErrorType.EXPIRED_OTP ->
            if (isGujarati) R.string.err_otp_expired_gu else R.string.err_otp_expired_en
        PhoneAuthErrorType.TOO_MANY_REQUESTS ->
            if (isGujarati) R.string.err_too_many_requests_gu else R.string.err_too_many_requests_en
        PhoneAuthErrorType.NETWORK_ERROR ->
            if (isGujarati) R.string.err_network_gu else R.string.err_network_en
        PhoneAuthErrorType.PROVIDER_NOT_ENABLED ->
            if (isGujarati) R.string.err_provider_disabled_gu else R.string.err_provider_disabled_en
        PhoneAuthErrorType.APP_VERIFICATION_FAILED ->
            if (isGujarati) R.string.err_app_verification_gu else R.string.err_app_verification_en
        PhoneAuthErrorType.MISSING_ACTIVITY,
        PhoneAuthErrorType.GENERIC ->
            if (isGujarati) R.string.err_otp_generic_gu else R.string.err_otp_generic_en
    }
    return stringResource(id = resId)
}
