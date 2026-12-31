package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.core.AppPrefsStore
import com.example.core.configureAppCheck
import com.example.ui.WealthVaultApp
import com.example.ui.theme.WealthVaultTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent BEFORE any UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val storedThemeMode by remember { AppPrefsStore.observeThemeMode(applicationContext) }
                .collectAsState(initial = "SYSTEM")
            var liveThemeOverride by remember { mutableStateOf<String?>(null) }
            val activeMode = liveThemeOverride ?: storedThemeMode
            val darkTheme = when (activeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> isSystemInDarkTheme()
            }

            WealthVaultTheme(darkTheme = darkTheme) {
                WealthVaultApp(
                    onThemeModeChanged = { newMode -> liveThemeOverride = newMode }
                )
            }
        }
    }
}
