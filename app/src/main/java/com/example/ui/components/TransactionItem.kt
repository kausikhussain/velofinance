package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import com.example.domain.CurrencyFormatter
import com.example.domain.DateUtils
import com.example.ui.theme.CategoryVisuals
import com.example.ui.theme.VeloRadius
import com.example.ui.theme.VeloSpacing
import com.example.ui.theme.VeloTheme
import com.example.ui.theme.VeloTypographyTokens

@Composable
fun TransactionItem(
    transaction: Transaction,
    modifier: Modifier = Modifier,
    showActions: Boolean = false,
    onClick: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val colors = VeloTheme.colors
    val isIncome = transaction.type == TransactionType.INCOME
    val accent = if (isIncome) colors.income else colors.expense
    val softBg = if (isIncome) colors.incomeSoft else colors.expenseSoft
    val signedAmount = if (isIncome) transaction.amount else -transaction.amount
    val shape = RoundedCornerShape(VeloRadius.md)
    val elevation = if (colors.isDark) 0.dp else 2.dp

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (elevation > 0.dp) {
                    Modifier.shadow(
                        elevation = elevation,
                        shape = shape,
                        ambientColor = colors.shadowColor,
                        spotColor = colors.shadowColor
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(if (colors.isDark) colors.surface.copy(alpha = 0.85f) else colors.surface)
            .border(1.dp, colors.border, shape)
            .let { base ->
                if (onClick != null) base.clickable(onClick = onClick) else base
            }
            .padding(horizontal = VeloSpacing.md, vertical = 14.dp)
            .testTag("transaction_item_${transaction.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(softBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = CategoryVisuals.iconFor(transaction.category),
                contentDescription = transaction.category,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(VeloSpacing.sm))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = transaction.category,
                style = MaterialTheme.typography.titleMedium,
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subtitle = buildString {
                if (transaction.note.isNotBlank()) {
                    append(transaction.note)
                    append(" · ")
                }
                append(DateUtils.formatDisplayDate(transaction.epochMillis))
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(VeloSpacing.xs))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = CurrencyFormatter.formatINR(
                    amount = signedAmount,
                    showExplicitPositiveSign = isIncome
                ),
                style = VeloTypographyTokens.TransactionAmount,
                color = if (isIncome) colors.accentBright else colors.primaryText,
                maxLines = 1
            )
            Text(
                text = transaction.type.label,
                style = MaterialTheme.typography.labelSmall,
                color = accent.copy(alpha = 0.9f)
            )
        }

        if (showActions && (onEdit != null || onDelete != null)) {
            Spacer(modifier = Modifier.width(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                if (onEdit != null) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(VeloSpacing.minTouchTarget)
                            .testTag("edit_tx_${transaction.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.cd_edit_transaction),
                            tint = colors.secondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(VeloSpacing.minTouchTarget)
                            .testTag("delete_tx_${transaction.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_transaction),
                            tint = colors.expense.copy(alpha = 0.9f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}
