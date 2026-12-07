package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.VeloBackdrop
import com.example.ui.components.VeloButton
import com.example.ui.components.VeloButtonVariant
import com.example.ui.components.VeloHaptics
import com.example.ui.components.VeloStatusBanner
import com.example.ui.theme.VeloSpacing
import com.example.ui.theme.VeloTheme
import com.example.ui.viewmodel.LockScreenState

@Composable
fun LockScreen(
    lockState: LockScreenState,
    onRequestBiometric: () -> Unit,
    onUsePasswordInstead: () -> Unit
) {
    val colors = VeloTheme.colors
    val view = LocalView.current

    LaunchedEffect(Unit) {
        onRequestBiometric()
    }

    LaunchedEffect(lockState.isError, lockState.statusMessage) {
        if (lockState.isError && !lockState.statusMessage.isNullOrBlank()) {
            VeloHaptics.error(view)
        }
    }

    VeloBackdrop(accentGlow = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = VeloSpacing.screenHorizontal, vertical = VeloSpacing.xl)
                .widthIn(max = VeloSpacing.maxContentWidth)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(id = R.drawable.ic_velofinance_logo_1796652692104),
                    contentDescription = stringResource(R.string.cd_brand_logo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, colors.borderAccent, RoundedCornerShape(16.dp))
                )
                Spacer(modifier = Modifier.height(VeloSpacing.sm))
                Text(
                    text = "VeloFinance",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.primaryText
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .clip(CircleShape)
                        .background(colors.accentContainer)
                        .border(1.5.dp, colors.borderAccent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (lockState.isValidatingSession) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(36.dp),
                            color = colors.accentBright,
                            strokeWidth = 3.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = stringResource(R.string.cd_fingerprint),
                            tint = colors.accentBright,
                            modifier = Modifier.size(52.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(VeloSpacing.lg))

                Text(
                    text = stringResource(R.string.lock_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.primaryText,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(VeloSpacing.xs))
                Text(
                    text = if (lockState.isValidatingSession) {
                        "Verifying your secure session…"
                    } else {
                        stringResource(R.string.lock_subtitle)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center
                )

                if (!lockState.statusMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(VeloSpacing.lg))
                    VeloStatusBanner(
                        message = lockState.statusMessage,
                        isError = lockState.isError
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(VeloSpacing.sm)
            ) {
                if (!lockState.isLockout) {
                    VeloButton(
                        text = if (lockState.isNetworkError) {
                            "Retry Connection"
                        } else {
                            stringResource(R.string.lock_btn_retry)
                        },
                        onClick = onRequestBiometric,
                        variant = VeloButtonVariant.PRIMARY,
                        loading = lockState.isAuthenticating || lockState.isValidatingSession,
                        leadingIcon = Icons.Rounded.Fingerprint,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "lock_retry_button"
                    )
                }
                VeloButton(
                    text = stringResource(R.string.lock_btn_password),
                    onClick = onUsePasswordInstead,
                    variant = VeloButtonVariant.SECONDARY,
                    enabled = !lockState.isValidatingSession,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "lock_use_password_button"
                )
            }
        }
    }
}
