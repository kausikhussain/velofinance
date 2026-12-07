package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Transaction
import com.example.data.model.TransactionCategories
import com.example.data.model.TransactionType
import com.example.data.model.VeloCurrency
import com.example.domain.DateUtils
import com.example.domain.Validators
import com.example.ui.theme.VeloRadius
import com.example.ui.theme.VeloSpacing
import com.example.ui.theme.VeloTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionModalSheet(
    existingTransaction: Transaction?,
    isSaving: Boolean,
    serverError: String?,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        type: TransactionType,
        amount: Double,
        category: String,
        note: String,
        epochMillis: Long
    ) -> Unit
) {
    val colors = VeloTheme.colors
    val view = LocalView.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedType by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.type ?: TransactionType.EXPENSE)
    }
    var amountText by remember(existingTransaction) {
        mutableStateOf(
            existingTransaction?.amount?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: ""
        )
    }
    var selectedCategory by remember(existingTransaction) {
        mutableStateOf(
            existingTransaction?.category
                ?: TransactionCategories.forType(TransactionType.EXPENSE).first()
        )
    }
    var noteText by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.note ?: "")
    }
    var selectedDateMillis by remember(existingTransaction) {
        mutableLongStateOf(existingTransaction?.epochMillis ?: System.currentTimeMillis())
    }

    var amountError by remember { mutableStateOf<String?>(null) }
    var categoryError by remember { mutableStateOf<String?>(null) }
    var noteError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(serverError) {
        if (!serverError.isNullOrBlank()) {
            VeloHaptics.error(view)
        }
    }

    val availableCategories = remember(selectedType) {
        TransactionCategories.forType(selectedType)
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        val pickerSurface = if (colors.isDark) colors.elevatedSurface else colors.surface
        val pickerColors = DatePickerDefaults.colors(
            containerColor = pickerSurface,
            titleContentColor = colors.secondaryText,
            headlineContentColor = colors.primaryText,
            weekdayContentColor = colors.secondaryText,
            subheadContentColor = colors.secondaryText,
            navigationContentColor = colors.primaryText,
            yearContentColor = colors.primaryText,
            currentYearContentColor = colors.accentBright,
            selectedYearContentColor = colors.textOnAccent,
            selectedYearContainerColor = colors.accent,
            dayContentColor = colors.primaryText,
            disabledDayContentColor = colors.tertiaryText,
            selectedDayContentColor = colors.textOnAccent,
            selectedDayContainerColor = colors.accent,
            todayContentColor = colors.accentBright,
            todayDateBorderColor = colors.accentBright
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            colors = pickerColors,
            confirmButton = {
                TextButton(
                    onClick = {
                        VeloHaptics.light(view)
                        datePickerState.selectedDateMillis?.let { selectedDateMillis = it }
                        showDatePicker = false
                    }
                ) {
                    Text("Confirm", color = colors.accentBright)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = colors.secondaryText)
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                colors = pickerColors
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState,
        containerColor = colors.backgroundElevated,
        scrimColor = colors.scrim,
        shape = RoundedCornerShape(topStart = VeloRadius.xl, topEnd = VeloRadius.xl)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = VeloSpacing.screenHorizontal)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = VeloSpacing.lg)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (existingTransaction == null) "Add Transaction" else "Edit Transaction",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.primaryText
                )
                IconButton(
                    onClick = { if (!isSaving) onDismiss() },
                    modifier = Modifier.size(VeloSpacing.minTouchTarget)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = colors.secondaryText
                    )
                }
            }

            Spacer(modifier = Modifier.height(VeloSpacing.md))

            if (!serverError.isNullOrBlank()) {
                VeloStatusBanner(
                    message = serverError,
                    isError = true,
                    modifier = Modifier.padding(bottom = VeloSpacing.md)
                )
            }

            // Segmented Income / Expense Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(VeloRadius.md))
                    .background(if (colors.isDark) colors.surface else colors.elevatedSurface)
                    .border(1.dp, colors.border, RoundedCornerShape(VeloRadius.md))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TransactionType.entries.forEach { type ->
                    val selected = selectedType == type
                    val activeColor = if (type == TransactionType.INCOME) colors.income else colors.expense
                    val unselectedSurface = if (colors.isDark) colors.surface else colors.elevatedSurface
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) activeColor.copy(alpha = 0.18f) else unselectedSurface)
                            .border(
                                width = if (selected) 1.dp else 0.dp,
                                color = if (selected) activeColor.copy(alpha = 0.6f) else unselectedSurface,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable(enabled = !isSaving) {
                                VeloHaptics.light(view)
                                selectedType = type
                                val validForType = TransactionCategories.forType(type)
                                if (selectedCategory !in validForType) {
                                    selectedCategory = validForType.first()
                                }
                            }
                            .testTag("tx_type_${type.apiValue}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = type.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) activeColor else colors.secondaryText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(VeloSpacing.md))

            VeloTextField(
                value = amountText,
                onValueChange = { input ->
                    val sanitized = input.filter { it.isDigit() || it == '.' }
                    if (sanitized.count { it == '.' } <= 1) {
                        amountText = sanitized
                        amountError = null
                    }
                },
                label = "Amount (${VeloCurrency.CODE})",
                placeholder = "0.00",
                error = amountError,
                enabled = !isSaving,
                prefix = {
                    Text(
                        text = "${VeloCurrency.SYMBOL} ",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.accentBright
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                testTag = "tx_amount_input"
            )

            Spacer(modifier = Modifier.height(VeloSpacing.md))

            Text(
                text = "Category",
                style = MaterialTheme.typography.labelMedium,
                color = if (categoryError != null) colors.expense else colors.secondaryText,
                modifier = Modifier.padding(bottom = VeloSpacing.xs)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val categories = if (selectedCategory in availableCategories) {
                    availableCategories
                } else {
                    listOf(selectedCategory) + availableCategories
                }
                categories.forEach { category ->
                    val isSelected = selectedCategory == category
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(VeloRadius.pill))
                            .background(
                                if (isSelected) colors.accentContainer
                                else if (colors.isDark) colors.surface else colors.elevatedSurface
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) colors.accent else colors.border,
                                shape = RoundedCornerShape(VeloRadius.pill)
                            )
                            .clickable(enabled = !isSaving) {
                                VeloHaptics.light(view)
                                selectedCategory = category
                                categoryError = null
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                            .testTag("tx_category_$category")
                    ) {
                        Text(
                            text = category,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isSelected) colors.accentBright else colors.secondaryText
                        )
                    }
                }
            }
            if (!categoryError.isNullOrBlank()) {
                Text(
                    text = categoryError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.expense,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(VeloSpacing.md))

            Text(
                text = "Date",
                style = MaterialTheme.typography.labelMedium,
                color = colors.secondaryText,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(VeloRadius.md))
                    .background(if (colors.isDark) colors.surface.copy(alpha = 0.85f) else colors.elevatedSurface.copy(alpha = 0.55f))
                    .border(1.dp, colors.borderStrong, RoundedCornerShape(VeloRadius.md))
                    .clickable(enabled = !isSaving) {
                        VeloHaptics.light(view)
                        showDatePicker = true
                    }
                    .padding(horizontal = VeloSpacing.md)
                    .testTag("tx_date_picker_button"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = "Select date",
                    tint = colors.accentBright,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(VeloSpacing.sm))
                Text(
                    text = DateUtils.formatInputDate(selectedDateMillis),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.primaryText
                )
            }

            Spacer(modifier = Modifier.height(VeloSpacing.md))

            VeloTextField(
                value = noteText,
                onValueChange = {
                    noteText = it
                    noteError = null
                },
                label = "Note (Optional)",
                placeholder = "e.g., Metro recharge or lunch",
                error = noteError,
                enabled = !isSaving,
                singleLine = false,
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                testTag = "tx_note_input"
            )

            Spacer(modifier = Modifier.height(VeloSpacing.lg))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(VeloSpacing.sm)
            ) {
                VeloButton(
                    text = "Cancel",
                    onClick = onDismiss,
                    variant = VeloButtonVariant.SECONDARY,
                    enabled = !isSaving,
                    modifier = Modifier.weight(1f),
                    testTag = "tx_cancel_button"
                )
                VeloButton(
                    text = if (existingTransaction == null) "Save" else "Update",
                    onClick = {
                        val (parsedAmount, amtErr) = Validators.validateTransactionAmount(amountText)
                        val catErr = Validators.validateCategory(selectedCategory)
                        val nErr = Validators.validateNote(noteText)
                        amountError = amtErr
                        categoryError = catErr
                        noteError = nErr

                        if (parsedAmount != null && catErr == null && nErr == null) {
                            onSave(
                                existingTransaction?.id,
                                selectedType,
                                parsedAmount,
                                selectedCategory,
                                noteText.trim(),
                                selectedDateMillis
                            )
                        } else {
                            VeloHaptics.error(view)
                        }
                    },
                    variant = VeloButtonVariant.PRIMARY,
                    loading = isSaving,
                    modifier = Modifier.weight(1f),
                    testTag = "tx_save_button"
                )
            }
        }
    }
}
