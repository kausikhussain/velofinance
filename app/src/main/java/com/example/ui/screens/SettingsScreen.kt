package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.VeloCurrency
import com.example.domain.DateUtils
import com.example.domain.Validators
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.VeloButton
import com.example.ui.components.VeloButtonVariant
import com.example.ui.components.VeloGlassCard
import com.example.ui.components.VeloHaptics
import com.example.ui.components.VeloHeader
import com.example.ui.components.VeloStatusBanner
import com.example.ui.components.VeloTextField
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.VeloRadius
import com.example.ui.theme.VeloSpacing
import com.example.ui.theme.VeloTheme
import com.example.ui.viewmodel.VeloFinanceUiState

@Composable
fun SettingsScreen(
    state: VeloFinanceUiState,
    onSaveProfile: (name: String, initialBalance: Double) -> Unit,
    onSaveBudget: (limit: Double) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onLogout: () -> Unit,
    onDismissBanner: () -> Unit,
    onDismissBiometricStatus: () -> Unit
) {
    val colors = VeloTheme.colors
    val view = LocalView.current
    val user = state.user
    val currentMonthLabel = remember {
        DateUtils.formatMonthYear(DateUtils.currentMonthZeroIndexed(), DateUtils.currentYear())
    }

    var name by remember(user?.name) { mutableStateOf(user?.name ?: "") }
    var initialBalanceText by remember(user?.initialBalance) {
        mutableStateOf(
            user?.initialBalance?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: "0"
        )
    }

    var budgetText by remember(state.currentBudget?.limit) {
        mutableStateOf(
            state.currentBudget?.limit?.takeIf { it > 0.0 }?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: ""
        )
    }

    var nameError by remember { mutableStateOf<String?>(null) }
    var balanceError by remember { mutableStateOf<String?>(null) }
    var budgetError by remember { mutableStateOf<String?>(null) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(user) {
        if (user != null) {
            name = user.name
            initialBalanceText = if (user.initialBalance % 1.0 == 0.0) {
                user.initialBalance.toLong().toString()
            } else {
                user.initialBalance.toString()
            }
        }
    }

    LaunchedEffect(state.bannerMessage, state.bannerIsError) {
        if (state.bannerIsError && !state.bannerMessage.isNullOrBlank()) {
            VeloHaptics.error(view)
        }
    }

    if (showLogoutDialog) {
        ConfirmDialog(
            title = stringResource(R.string.settings_logout_title),
            message = stringResource(R.string.settings_logout_message),
            confirmText = stringResource(R.string.settings_logout),
            onConfirm = {
                showLogoutDialog = false
                onLogout()
            },
            onDismiss = { showLogoutDialog = false },
            isDestructive = true
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = VeloSpacing.maxContentWidth)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(
                    horizontal = VeloSpacing.screenHorizontal,
                    vertical = VeloSpacing.md
                ),
            verticalArrangement = Arrangement.spacedBy(VeloSpacing.md)
        ) {
            VeloHeader(
                title = stringResource(R.string.settings_title),
                subtitle = user?.email
            )

            if (!state.bannerMessage.isNullOrBlank()) {
                VeloStatusBanner(
                    message = state.bannerMessage,
                    isError = state.bannerIsError,
                    onDismiss = onDismissBanner
                )
            }

            // Section 1: Appearance (Dark / Light / System)
            VeloGlassCard(cornerRadius = VeloRadius.xl, contentPadding = PaddingValues(VeloSpacing.md)) {
                Text(
                    text = stringResource(R.string.settings_appearance_section),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText
                )
                Text(
                    text = stringResource(R.string.settings_theme_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )

                Spacer(modifier = Modifier.height(VeloSpacing.md))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(VeloRadius.md))
                        .background(if (colors.isDark) colors.surface else colors.elevatedSurface)
                        .border(1.dp, colors.border, RoundedCornerShape(VeloRadius.md))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = state.themeMode == mode
                        val icon = when (mode) {
                            ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                            ThemeMode.LIGHT -> Icons.Rounded.LightMode
                            ThemeMode.DARK -> Icons.Rounded.DarkMode
                        }
                        val selectedBg = if (colors.isDark) colors.elevatedSurface else colors.surface
                        val unselectedBg = Color.Transparent

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) selectedBg else unselectedBg)
                                .border(
                                    width = if (selected) 1.dp else 0.dp,
                                    color = if (selected) colors.borderAccent else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    VeloHaptics.light(view)
                                    onSelectThemeMode(mode)
                                }
                                .testTag("settings_theme_${mode.storageValue}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = mode.label,
                                tint = if (selected) colors.accentBright else colors.secondaryText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (selected) colors.primaryText else colors.secondaryText
                            )
                        }
                    }
                }
            }

            // Section 2: Profile & Starting Balance (INR Only)
            VeloGlassCard(cornerRadius = VeloRadius.xl, contentPadding = PaddingValues(VeloSpacing.md)) {
                Text(
                    text = stringResource(R.string.settings_profile_section),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText
                )
                Spacer(modifier = Modifier.height(VeloSpacing.md))

                VeloTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = null
                    },
                    label = "Full Name",
                    error = nameError,
                    enabled = !state.isSavingProfile,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    testTag = "settings_name_input"
                )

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
                    label = "Starting Balance (${VeloCurrency.CODE})",
                    error = balanceError,
                    helperText = "Base balance in Indian Rupees (₹).",
                    enabled = !state.isSavingProfile,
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
                    testTag = "settings_initial_balance_input"
                )

                Spacer(modifier = Modifier.height(VeloSpacing.md))

                VeloButton(
                    text = "Save Profile",
                    onClick = {
                        val nErr = Validators.validateName(name)
                        val (parsedBalance, bErr) = Validators.validateInitialBalance(initialBalanceText)
                        nameError = nErr
                        balanceError = bErr
                        if (nErr == null && bErr == null && parsedBalance != null) {
                            onSaveProfile(name.trim(), parsedBalance)
                        } else {
                            VeloHaptics.error(view)
                        }
                    },
                    variant = VeloButtonVariant.PRIMARY,
                    loading = state.isSavingProfile,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "settings_save_profile_button"
                )
            }

            // Section 3: Monthly Spending Limit (INR Only)
            VeloGlassCard(cornerRadius = VeloRadius.xl, contentPadding = PaddingValues(VeloSpacing.md)) {
                Text(
                    text = stringResource(R.string.settings_budget_section),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText
                )
                Text(
                    text = "Applies to $currentMonthLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )

                Spacer(modifier = Modifier.height(VeloSpacing.md))

                VeloTextField(
                    value = budgetText,
                    onValueChange = { input ->
                        val sanitized = input.filter { it.isDigit() || it == '.' }
                        if (sanitized.count { it == '.' } <= 1) {
                            budgetText = sanitized
                            budgetError = null
                        }
                    },
                    label = "Monthly Limit (${VeloCurrency.CODE})",
                    placeholder = "Enter rupee limit greater than ₹0",
                    error = budgetError,
                    enabled = !state.isSavingBudget,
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
                    testTag = "settings_budget_input"
                )

                Spacer(modifier = Modifier.height(VeloSpacing.md))

                VeloButton(
                    text = if (state.currentBudget != null) "Update Monthly Budget" else "Set Monthly Budget",
                    onClick = {
                        val (parsedLimit, err) = Validators.validateBudgetLimit(budgetText)
                        budgetError = err
                        if (err == null && parsedLimit != null) {
                            onSaveBudget(parsedLimit)
                        } else {
                            VeloHaptics.error(view)
                        }
                    },
                    variant = VeloButtonVariant.SECONDARY,
                    loading = state.isSavingBudget,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "settings_save_budget_button"
                )
            }

            // Section 4: Security — Fingerprint Login
            VeloGlassCard(
                highlighted = state.biometricEnabled,
                cornerRadius = VeloRadius.xl,
                contentPadding = PaddingValues(VeloSpacing.md)
            ) {
                Text(
                    text = stringResource(R.string.settings_security_section),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText
                )
                Spacer(modifier = Modifier.height(VeloSpacing.sm))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.accentContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = stringResource(R.string.cd_fingerprint),
                            tint = colors.accentBright,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(VeloSpacing.sm))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_fingerprint_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.primaryText
                        )
                        Text(
                            text = stringResource(R.string.settings_fingerprint_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                    Spacer(modifier = Modifier.width(VeloSpacing.xs))
                    Switch(
                        checked = state.biometricEnabled,
                        onCheckedChange = { checked ->
                            VeloHaptics.light(view)
                            onToggleBiometric(checked)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.textOnAccent,
                            checkedTrackColor = colors.accent,
                            uncheckedThumbColor = colors.secondaryText,
                            uncheckedTrackColor = colors.elevatedSurface
                        ),
                        modifier = Modifier.testTag("settings_fingerprint_switch")
                    )
                }

                if (!state.biometricStatusMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(VeloSpacing.sm))
                    VeloStatusBanner(
                        message = state.biometricStatusMessage,
                        isError = state.biometricStatusIsError,
                        onDismiss = onDismissBiometricStatus
                    )
                }
            }

            // Section 5: Logout
            VeloButton(
                text = stringResource(R.string.settings_logout),
                onClick = { showLogoutDialog = true },
                variant = VeloButtonVariant.DESTRUCTIVE,
                leadingIcon = Icons.AutoMirrored.Rounded.Logout,
                modifier = Modifier.fillMaxWidth(),
                testTag = "settings_logout_button"
            )

            Spacer(modifier = Modifier.height(VeloSpacing.xl))
        }
    }
}
