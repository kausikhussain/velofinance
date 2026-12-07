package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.VeloFinanceRoot
import com.example.ui.theme.VeloFinanceTheme
import com.example.ui.viewmodel.VeloFinanceViewModel

/**
 * Extends FragmentActivity for AndroidX BiometricPrompt hardware authentication
 * and dynamically adapts edge-to-edge system bar icon contrast to Dark/Light themes.
 */
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            val vm: VeloFinanceViewModel = viewModel()
            val uiState by vm.uiState.collectAsStateWithLifecycle()

            VeloFinanceTheme(themeMode = uiState.themeMode) { isDark ->
                LaunchedEffect(isDark) {
                    val barStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                    enableEdgeToEdge(
                        statusBarStyle = barStyle,
                        navigationBarStyle = barStyle
                    )
                }

                VeloFinanceRoot(
                    activity = this,
                    state = uiState,
                    viewModel = vm
                )
            }
        }
    }
}
