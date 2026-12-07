package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.VeloBackdrop
import com.example.ui.components.VeloButton
import com.example.ui.components.VeloButtonVariant
import com.example.ui.components.VeloGlassCard
import com.example.ui.theme.VeloRadius
import com.example.ui.theme.VeloSpacing
import com.example.ui.theme.VeloTheme

@Composable
fun LandingScreen(
    onGetStarted: () -> Unit,
    onLogin: () -> Unit
) {
    val colors = VeloTheme.colors
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    VeloBackdrop(accentGlow = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = VeloSpacing.screenHorizontal, vertical = VeloSpacing.lg)
                .widthIn(max = VeloSpacing.maxContentWidth)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = VeloSpacing.xs)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_velofinance_logo_1796652692104),
                    contentDescription = stringResource(R.string.cd_brand_logo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, colors.borderAccent, RoundedCornerShape(14.dp))
                )
                Spacer(modifier = Modifier.width(VeloSpacing.sm))
                Column {
                    Text(
                        text = "VeloFinance",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.primaryText
                    )
                    Text(
                        text = "PERSONAL CASH FLOW · INR",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentBright
                    )
                }
            }

            Spacer(modifier = Modifier.height(VeloSpacing.xxl))

            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(450)) + slideInVertically(tween(450)) { it / 8 }
            ) {
                Column {
                    Text(
                        text = "Your money.\nYour clarity.\nYour control.",
                        style = MaterialTheme.typography.displayLarge,
                        color = colors.primaryText
                    )
                    Spacer(modifier = Modifier.height(VeloSpacing.md))
                    Text(
                        text = stringResource(R.string.landing_subtitle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.secondaryText
                    )

                    Spacer(modifier = Modifier.height(VeloSpacing.lg))

                    VeloGlassCard(
                        highlighted = true,
                        cornerRadius = VeloRadius.xl
                    ) {
                        FeatureHighlightRow(
                            icon = Icons.Rounded.AccountBalanceWallet,
                            title = "Real-Time Balance & Budgets",
                            subtitle = "Track rupee income, expenses, and monthly spending limits automatically."
                        )
                        Spacer(modifier = Modifier.height(VeloSpacing.md))
                        FeatureHighlightRow(
                            icon = Icons.Rounded.BarChart,
                            title = "Visual Spending Clarity",
                            subtitle = "See where your cash goes with category and monthly trends."
                        )
                        Spacer(modifier = Modifier.height(VeloSpacing.md))
                        FeatureHighlightRow(
                            icon = Icons.Rounded.Fingerprint,
                            title = "Fingerprint Unlock",
                            subtitle = "Hardware-backed biometric sign-in whenever you enable it."
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(VeloSpacing.xxl))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(VeloSpacing.sm)
            ) {
                VeloButton(
                    text = stringResource(R.string.action_get_started),
                    onClick = onGetStarted,
                    variant = VeloButtonVariant.PRIMARY,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "landing_get_started_button"
                )
                VeloButton(
                    text = "I Already Have an Account",
                    onClick = onLogin,
                    variant = VeloButtonVariant.SECONDARY,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "landing_login_button"
                )
            }
        }
    }
}

@Composable
private fun FeatureHighlightRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    val colors = VeloTheme.colors

    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.accentContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accentBright,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(VeloSpacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.primaryText
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText
            )
        }
    }
}
