package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.qabiltoo.ui.QabiltooApp
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.QabiltooTheme
import com.example.ui.theme.ThemeModeController
import com.example.ui.theme.ThemePreferencesRepository
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val scope = rememberCoroutineScope()
            val systemDark = isSystemInDarkTheme()
            val persistedMode by ThemePreferencesRepository
                .observeThemeMode(this@MainActivity)
                .collectAsStateWithLifecycle(initialValue = null)
            var sessionOverrideMode by remember { mutableStateOf<AppThemeMode?>(null) }

            val activeMode = sessionOverrideMode
                ?: persistedMode
                ?: if (systemDark) AppThemeMode.NIGHT else AppThemeMode.DAYLIGHT
            val isNight = activeMode == AppThemeMode.NIGHT

            LaunchedEffect(isNight) {
                enableEdgeToEdge(
                    statusBarStyle = if (isNight) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isNight) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                )
            }

            val controller = remember(activeMode) {
                ThemeModeController(
                    themeMode = activeMode,
                    onSelectThemeMode = { selectedMode ->
                        sessionOverrideMode = selectedMode
                        scope.launch {
                            ThemePreferencesRepository.saveThemeMode(this@MainActivity, selectedMode)
                        }
                    },
                )
            }

            QabiltooTheme(
                darkTheme = isNight,
                themeController = controller,
            ) {
                QabiltooApp()
            }
        }
    }
}
