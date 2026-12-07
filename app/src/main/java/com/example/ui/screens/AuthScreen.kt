package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.VeloCurrency
import com.example.domain.Validators
import com.example.ui.components.VeloBackdrop
import com.example.ui.components.VeloButton
import com.example.ui.components.VeloButtonVariant
import com.example.ui.components.VeloGlassCard
import com.example.ui.components.VeloHaptics
import com.example.ui.components.VeloStatusBanner
import com.example.ui.components.VeloTextField
import com.example.ui.theme.VeloRadius
import com.example.ui.theme.VeloSpacing
import com.example.ui.theme.VeloTheme
import com.example.ui.viewmodel.AuthMode
import com.example.ui.viewmodel.AuthUiState

@Composable
fun AuthScreen(
    authState: AuthUiState,
    onBackToLanding: () -> Unit,
    onSwitchMode: (AuthMode) -> Unit,
    onLoginSubmit: (email: String, password: String) -> Unit,
    onRegisterSubmit: (
        name: String,
        email: String,
        password: String,
        initialBalance: Double
    ) -> Unit
) {
    val colors = VeloTheme.colors
    val view = LocalView.current

    BackHandler(enabled = !authState.isSubmitting) {
        onBackToLanding()
    }

    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var initialBalanceText by remember { mutableStateOf("0") }

    var nameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var balanceError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(authState.errorMessage) {
        if (!authState.errorMessage.isNullOrBlank()) {
            VeloHaptics.error(view)
        }
    }

    fun submitForm() {
        val eErr = Validators.validateEmail(email)
        val pErr = Validators.validatePassword(password)
        emailError = eErr
        passwordError = pErr

        if (authState.mode == AuthMode.LOGIN) {
            if (eErr == null && pErr == null) {
                onLoginSubmit(email.trim(), password)
            } else {
                VeloHaptics.error(view)
            }
        } else {
            val nErr = Validators.validateName(name)
            val (parsedBalance, bErr) = Validators.validateInitialBalance(initialBalanceText)
            nameError = nErr
            balanceError = bErr
            if (nErr == null && eErr == null && pErr == null && parsedBalance != null && bErr == null) {
                onRegisterSubmit(name.trim(), email.trim(), password, parsedBalance)
            } else {
                VeloHaptics.error(view)
            }
        }
    }

    VeloBackdrop(accentGlow = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = VeloSpacing.screenHorizontal, vertical = VeloSpacing.md)
                .widthIn(max = VeloSpacing.maxContentWidth)
                .align(Alignment.TopCenter)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = {
                        VeloHaptics.light(view)
                        onBackToLanding()
                    },
                    enabled = !authState.isSubmitting,
                    modifier = Modifier
                        .size(VeloSpacing.minTouchTarget)
                        .testTag("auth_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = colors.primaryText
                    )
                }
                Spacer(modifier = Modifier.width(VeloSpacing.xs))
                Image(
                    painter = painterResource(id = R.drawable.ic_velofinance_logo_1796652692104),
                    contentDescription = stringResource(R.string.cd_brand_logo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(modifier = Modifier.width(VeloSpacing.xs))
                Text(
                    text = "VeloFinance",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText
                )
            }

            Spacer(modifier = Modifier.height(VeloSpacing.md))

            Text(
                text = if (authState.mode == AuthMode.LOGIN) "Welcome back" else "Create your account",
                style = MaterialTheme.typography.displayMedium,
                color = colors.primaryText
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (authState.mode == AuthMode.LOGIN) {
                    "Sign in to access your INR balance, transactions, and analytics."
                } else {
                    "Set your starting balance in Indian Rupees (₹) to begin tracking."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.secondaryText
            )

            Spacer(modifier = Modifier.height(VeloSpacing.lg))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(VeloRadius.md))
                    .background(if (colors.isDark) colors.surface else colors.elevatedSurface)
                    .border(1.dp, colors.border, RoundedCornerShape(VeloRadius.md))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AuthTabButton(
                    label = stringResource(R.string.auth_tab_login),
                    selected = authState.mode == AuthMode.LOGIN,
                    enabled = !authState.isSubmitting,
                    onClick = {
                        VeloHaptics.light(view)
                        nameError = null
                        emailError = null
                        passwordError = null
                        balanceError = null
                        onSwitchMode(AuthMode.LOGIN)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("auth_tab_login")
                )
                AuthTabButton(
                    label = stringResource(R.string.auth_tab_register),
                    selected = authState.mode == AuthMode.REGISTER,
                    enabled = !authState.isSubmitting,
                    onClick = {
                        VeloHaptics.light(view)
                        nameError = null
                        emailError = null
                        passwordError = null
                        balanceError = null
                        onSwitchMode(AuthMode.REGISTER)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("auth_tab_register")
                )
            }

            Spacer(modifier = Modifier.height(VeloSpacing.md))

            if (!authState.noticeMessage.isNullOrBlank()) {
                VeloStatusBanner(
                    message = authState.noticeMessage,
                    isError = false,
                    modifier = Modifier.padding(bottom = VeloSpacing.md)
                )
            }

            if (!authState.errorMessage.isNullOrBlank()) {
                VeloStatusBanner(
                    message = authState.errorMessage,
                    isError = true,
                    modifier = Modifier.padding(bottom = VeloSpacing.md)
                )
            }

            VeloGlassCard(cornerRadius = VeloRadius.xl) {
                AnimatedVisibility(visible = authState.mode == AuthMode.REGISTER) {
                    Column {
                        VeloTextField(
                            value = name,
                            onValueChange = {
                                name = it
                                nameError = null
                            },
                            label = stringResource(R.string.auth_label_name),
                            placeholder = "Aarav Sharma",
                            error = nameError,
                            enabled = !authState.isSubmitting,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next
                            ),
                            testTag = "auth_name_input"
                        )
                        Spacer(modifier = Modifier.height(VeloSpacing.md))
                    }
                }

                VeloTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        emailError = null
                    },
                    label = stringResource(R.string.auth_label_email),
                    placeholder = "you@example.com",
                    error = emailError,
                    enabled = !authState.isSubmitting,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    testTag = "auth_email_input"
                )

                Spacer(modifier = Modifier.height(VeloSpacing.md))

                VeloTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        passwordError = null
                    },
                    label = stringResource(R.string.auth_label_password),
                    placeholder = "Minimum 6 characters",
                    error = passwordError,
                    helperText = if (authState.mode == AuthMode.REGISTER) "Must be at least 6 characters." else null,
                    enabled = !authState.isSubmitting,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier.testTag("auth_password_toggle")
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = stringResource(R.string.cd_toggle_password),
                                tint = colors.secondaryText
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = if (authState.mode == AuthMode.LOGIN) ImeAction.Done else ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { if (authState.mode == AuthMode.LOGIN) submitForm() }
                    ),
                    testTag = "auth_password_input"
                )

                AnimatedVisibility(visible = authState.mode == AuthMode.REGISTER) {
                    Column {
                        Spacer(modifier = Modifier.height(VeloSpacing.md))

                        VeloTextField(
                            value = initialBalanceText,
                            onValueChange = { input ->
                                val sanitized = input.filter { it.isDigit() || it == '.' }
                                if (sanitized.count { it == '.' } <= 1) {
                                    initialBalanceText = sanitized
                                    balanceError = null
                                }
                            },
                            label = stringResource(R.string.auth_label_initial_balance),
                            placeholder = "0",
                            error = balanceError,
                            helperText = "Starting cash or bank balance in ₹ (Indian Rupees).",
                            enabled = !authState.isSubmitting,
                            prefix = {
                                Text(
                                    text = "${VeloCurrency.SYMBOL} ",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.accentBright
                                )
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { submitForm() }),
                            testTag = "auth_initial_balance_input"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(VeloSpacing.lg))

                VeloButton(
                    text = if (authState.mode == AuthMode.LOGIN) {
                        stringResource(R.string.auth_btn_login)
                    } else {
                        stringResource(R.string.auth_btn_register)
                    },
                    onClick = { submitForm() },
                    variant = VeloButtonVariant.PRIMARY,
                    loading = authState.isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "auth_submit_button"
                )
            }

            Spacer(modifier = Modifier.height(VeloSpacing.xl))
        }
    }
}

@Composable
private fun AuthTabButton(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = VeloTheme.colors
    val selectedBg = if (colors.isDark) colors.elevatedSurface else colors.surface
    val unselectedBg = if (colors.isDark) colors.surface else colors.elevatedSurface

    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) selectedBg else unselectedBg)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) colors.borderStrong else unselectedBg,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) colors.primaryText else colors.secondaryText
        )
    }
}
