package com.example.ui.components

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.CurrencyFormatter
import com.example.ui.theme.VeloRadius
import com.example.ui.theme.VeloSpacing
import com.example.ui.theme.VeloTheme
import com.example.ui.theme.VeloTypographyTokens

object VeloHaptics {
    fun light(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun medium(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
    }

    fun error(view: View) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            view.performHapticFeedback(HapticFeedbackConstants.REJECT)
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }
}

/**
 * Dual-theme atmospheric backdrop:
 * - Dark: Deep midnight navy with restrained emerald luminance.
 * - Light: Warm alabaster/ivory canvas with soft sage/emerald ambient light.
 */
@Composable
fun VeloBackdrop(
    modifier: Modifier = Modifier,
    accentGlow: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = VeloTheme.colors
    val glowAlpha = if (colors.isDark) 0.13f else 0.08f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            colors.backgroundElevated,
                            colors.background,
                            colors.background
                        )
                    )
                )
                if (accentGlow) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                colors.accent.copy(alpha = glowAlpha),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.85f, size.height * 0.08f),
                            radius = size.width * 0.72f
                        ),
                        radius = size.width * 0.72f,
                        center = Offset(size.width * 0.85f, size.height * 0.08f)
                    )
                }
            },
        content = content
    )
}

/**
 * Elevated fintech card adapting seamlessly between Dark (graphite glass) and Light (crisp ivory-white + soft shadow).
 */
@Composable
fun VeloGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = VeloRadius.lg,
    highlighted: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(VeloSpacing.md),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = VeloTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    val borderColor = if (highlighted) colors.borderAccent else colors.border
    val elevation = if (colors.isDark) 0.dp else if (highlighted) 8.dp else 4.dp

    val gradient = if (colors.isDark) {
        if (highlighted) {
            Brush.linearGradient(
                colors = listOf(colors.surfaceGlassHigh, colors.surface.copy(alpha = 0.94f))
            )
        } else {
            Brush.linearGradient(
                colors = listOf(colors.surfaceGlass, colors.backgroundElevated.copy(alpha = 0.92f))
            )
        }
    } else {
        Brush.linearGradient(
            colors = listOf(colors.surfaceGlassHigh, colors.surface)
        )
    }

    val clickModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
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
            .background(gradient)
            .border(width = 1.dp, color = borderColor, shape = shape)
            .then(clickModifier)
            .padding(contentPadding),
        content = content
    )
}

enum class VeloButtonVariant {
    PRIMARY,
    SECONDARY,
    DESTRUCTIVE,
    GHOST
}

@Composable
fun VeloButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: VeloButtonVariant = VeloButtonVariant.PRIMARY,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    testTag: String? = null
) {
    val colors = VeloTheme.colors
    val view = LocalView.current
    val shape = RoundedCornerShape(VeloRadius.md)
    val baseModifier = modifier
        .height(52.dp)
        .let { if (testTag != null) it.testTag(testTag) else it }

    val handleClick: () -> Unit = {
        if (enabled && !loading) {
            VeloHaptics.medium(view)
            onClick()
        }
    }

    when (variant) {
        VeloButtonVariant.PRIMARY -> {
            Button(
                onClick = handleClick,
                enabled = enabled && !loading,
                shape = shape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.textOnAccent,
                    disabledContainerColor = colors.accent.copy(alpha = 0.35f),
                    disabledContentColor = colors.textOnAccent.copy(alpha = 0.72f)
                ),
                contentPadding = PaddingValues(horizontal = VeloSpacing.lg),
                modifier = baseModifier
            ) {
                ButtonInnerContent(
                    text = text,
                    loading = loading,
                    leadingIcon = leadingIcon,
                    spinnerColor = colors.textOnAccent
                )
            }
        }
        VeloButtonVariant.SECONDARY -> {
            OutlinedButton(
                onClick = handleClick,
                enabled = enabled && !loading,
                shape = shape,
                border = BorderStroke(1.dp, colors.borderStrong),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = colors.elevatedSurface.copy(alpha = if (colors.isDark) 0.7f else 0.9f),
                    contentColor = colors.primaryText,
                    disabledContentColor = colors.tertiaryText
                ),
                contentPadding = PaddingValues(horizontal = VeloSpacing.lg),
                modifier = baseModifier
            ) {
                ButtonInnerContent(
                    text = text,
                    loading = loading,
                    leadingIcon = leadingIcon,
                    spinnerColor = colors.primaryText
                )
            }
        }
        VeloButtonVariant.DESTRUCTIVE -> {
            Button(
                onClick = handleClick,
                enabled = enabled && !loading,
                shape = shape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.expense,
                    contentColor = Color.White,
                    disabledContainerColor = colors.expense.copy(alpha = 0.35f)
                ),
                contentPadding = PaddingValues(horizontal = VeloSpacing.lg),
                modifier = baseModifier
            ) {
                ButtonInnerContent(
                    text = text,
                    loading = loading,
                    leadingIcon = leadingIcon,
                    spinnerColor = Color.White
                )
            }
        }
        VeloButtonVariant.GHOST -> {
            TextButton(
                onClick = handleClick,
                enabled = enabled && !loading,
                shape = shape,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = colors.accentBright
                ),
                modifier = baseModifier
            ) {
                ButtonInnerContent(
                    text = text,
                    loading = loading,
                    leadingIcon = leadingIcon,
                    spinnerColor = colors.accentBright
                )
            }
        }
    }
}

@Composable
private fun ButtonInnerContent(
    text: String,
    loading: Boolean,
    leadingIcon: ImageVector?,
    spinnerColor: Color
) {
    if (loading) {
        CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = spinnerColor
        )
        Spacer(modifier = Modifier.width(VeloSpacing.xs))
    } else if (leadingIcon != null) {
        Icon(
            imageVector = leadingIcon,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(VeloSpacing.xs))
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun VeloTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    error: String? = null,
    helperText: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 3,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    prefix: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    testTag: String? = null
) {
    val colors = VeloTheme.colors

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (error != null) colors.expense else colors.secondaryText,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .let { if (testTag != null) it.testTag(testTag) else it },
            enabled = enabled,
            singleLine = singleLine,
            maxLines = maxLines,
            isError = error != null,
            placeholder = placeholder?.let {
                { Text(it, color = colors.tertiaryText, style = MaterialTheme.typography.bodyMedium) }
            },
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            prefix = prefix,
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.primaryText),
            shape = RoundedCornerShape(VeloRadius.md),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = if (colors.isDark) colors.elevatedSurface.copy(alpha = 0.85f) else colors.surface,
                unfocusedContainerColor = if (colors.isDark) colors.surface.copy(alpha = 0.85f) else colors.elevatedSurface.copy(alpha = 0.55f),
                disabledContainerColor = colors.elevatedSurface.copy(alpha = 0.45f),
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = colors.borderStrong,
                errorBorderColor = colors.expense,
                cursorColor = colors.accentBright,
                focusedTextColor = colors.primaryText,
                unfocusedTextColor = colors.primaryText,
                disabledTextColor = colors.tertiaryText
            )
        )
        AnimatedVisibility(visible = !error.isNullOrBlank()) {
            Text(
                text = error.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = colors.expense,
                modifier = Modifier.padding(top = 4.dp, start = 2.dp)
            )
        }
        if (error.isNullOrBlank() && !helperText.isNullOrBlank()) {
            Text(
                text = helperText,
                style = MaterialTheme.typography.bodySmall,
                color = colors.tertiaryText,
                modifier = Modifier.padding(top = 4.dp, start = 2.dp)
            )
        }
    }
}

/**
 * Smooth animated Indian Rupee (INR) count-up text using tabular numerals.
 */
@Composable
fun AnimatedCurrencyText(
    amount: Double,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    showExplicitPositiveSign: Boolean = false,
    maxLines: Int = 1
) {
    val safeTarget = if (amount.isFinite()) amount.toFloat() else 0f
    val animatedValue by animateFloatAsState(
        targetValue = safeTarget,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "inr_count_up"
    )
    val formatted = remember(animatedValue, showExplicitPositiveSign) {
        CurrencyFormatter.formatINR(
            amount = animatedValue.toDouble(),
            showExplicitPositiveSign = showExplicitPositiveSign
        )
    }
    Text(
        text = formatted,
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
fun StatCard(
    label: String,
    amount: Double,
    icon: ImageVector,
    accentColor: Color,
    accentSoft: Color,
    modifier: Modifier = Modifier
) {
    val colors = VeloTheme.colors

    VeloGlassCard(
        modifier = modifier,
        cornerRadius = VeloRadius.lg,
        contentPadding = PaddingValues(VeloSpacing.md)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(VeloSpacing.xs)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(VeloSpacing.sm))
        AnimatedCurrencyText(
            amount = amount,
            style = VeloTypographyTokens.StatAmount,
            color = colors.primaryText
        )
    }
}

@Composable
fun VeloHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    val colors = VeloTheme.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = VeloSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(VeloSpacing.sm))
            trailing()
        }
    }
}

@Composable
fun VeloEmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = VeloTheme.colors

    VeloGlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = VeloSpacing.lg, vertical = VeloSpacing.xl)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colors.accentContainer)
                    .border(1.dp, colors.borderAccent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.accentBright,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.height(VeloSpacing.md))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.primaryText,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(VeloSpacing.xxs))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(VeloSpacing.md))
                VeloButton(
                    text = actionLabel,
                    onClick = onAction,
                    variant = VeloButtonVariant.PRIMARY
                )
            }
        }
    }
}

@Composable
fun VeloStatusBanner(
    message: String,
    isError: Boolean,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null
) {
    val colors = VeloTheme.colors
    val bg = if (isError) colors.expenseSoft else colors.accentContainer
    val tint = if (isError) colors.expense else colors.accentBright
    val border = tint.copy(alpha = 0.35f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(VeloRadius.md))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(VeloRadius.md))
            .padding(horizontal = VeloSpacing.md, vertical = VeloSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(VeloSpacing.sm))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = colors.primaryText,
            modifier = Modifier.weight(1f)
        )
        if (onRetry != null) {
            IconButton(
                onClick = onRetry,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Retry",
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        if (onDismiss != null) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss",
                    tint = colors.secondaryText,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = true,
    isLoading: Boolean = false
) {
    val colors = VeloTheme.colors
    val view = LocalView.current

    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        containerColor = if (colors.isDark) colors.elevatedSurface else colors.surface,
        titleContentColor = colors.primaryText,
        textContentColor = colors.secondaryText,
        shape = RoundedCornerShape(VeloRadius.xl),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.primaryText
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.secondaryText
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    VeloHaptics.medium(view)
                    onConfirm()
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(VeloRadius.sm),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) colors.expense else colors.accent,
                    contentColor = if (isDestructive) Color.White else colors.textOnAccent
                ),
                modifier = Modifier.testTag("confirm_dialog_confirm_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                } else {
                    Text(confirmText, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading,
                modifier = Modifier.testTag("confirm_dialog_cancel_button")
            ) {
                Text("Cancel", color = colors.secondaryText)
            }
        }
    )
}

@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = VeloRadius.md
) {
    val colors = VeloTheme.colors
    val transition = rememberInfiniteTransition(label = "shimmer")
    val alpha by transition.animateFloat(
        initialValue = if (colors.isDark) 0.25f else 0.55f,
        targetValue = if (colors.isDark) 0.55f else 0.90f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer_alpha"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(colors.shimmerBase.copy(alpha = alpha))
    )
}

@Composable
fun DashboardSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(VeloSpacing.md)
    ) {
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(152.dp), cornerRadius = VeloRadius.xl)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(VeloSpacing.sm)
        ) {
            ShimmerBox(modifier = Modifier.weight(1f).height(96.dp), cornerRadius = VeloRadius.lg)
            ShimmerBox(modifier = Modifier.weight(1f).height(96.dp), cornerRadius = VeloRadius.lg)
        }
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(132.dp), cornerRadius = VeloRadius.lg)
        repeat(3) {
            ShimmerBox(modifier = Modifier.fillMaxWidth().height(72.dp), cornerRadius = VeloRadius.md)
        }
    }
}

@Composable
fun TransactionsSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(VeloSpacing.sm)
    ) {
        repeat(6) {
            ShimmerBox(modifier = Modifier.fillMaxWidth().height(74.dp), cornerRadius = VeloRadius.md)
        }
    }
}

@Composable
fun AnalyticsSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(VeloSpacing.md)
    ) {
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(240.dp), cornerRadius = VeloRadius.xl)
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(260.dp), cornerRadius = VeloRadius.xl)
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(160.dp), cornerRadius = VeloRadius.xl)
    }
}
