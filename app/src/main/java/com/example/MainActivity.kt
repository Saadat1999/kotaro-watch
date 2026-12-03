package com.example

import android.app.Activity
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ThemePreference
import com.example.ui.KotaroWatchScreen
import com.example.ui.KotaroWatchViewModel
import com.example.ui.theme.KotaroWatchTheme
import com.example.webview.KotaroWebViewController

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: KotaroWatchViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val webViewController = remember { KotaroWebViewController() }

            val systemDark = isSystemInDarkTheme()
            val isDark = when (uiState.themePreference) {
                ThemePreference.SYSTEM -> systemDark
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }

            val view = LocalView.current
            LaunchedEffect(uiState.isFullscreen, isDark) {
                val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                // Top bar is deep lavender/purple in both light and dark modes, so light status bar icons stay crisp
                insetsController.isAppearanceLightStatusBars = false
                insetsController.isAppearanceLightNavigationBars = !isDark && !uiState.isFullscreen

                if (uiState.isFullscreen) {
                    requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    insetsController.hide(WindowInsetsCompat.Type.systemBars())
                } else {
                    requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    insetsController.show(WindowInsetsCompat.Type.systemBars())
                }
            }

            KotaroWatchTheme(darkTheme = isDark) {
                KotaroWatchScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    webViewController = webViewController
                )
            }
        }
    }
}
