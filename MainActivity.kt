package de.pianoflow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.pianoflow.data.*
import de.pianoflow.ui.navigation.AppNav
import de.pianoflow.ui.theme.PianoFlowTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = SettingsRepository(applicationContext)
        Library.init(applicationContext)
        Stats.init(applicationContext)
        setContent {
            val s by repo.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
            val dark = when (s.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            PianoFlowTheme(dark) { AppNav(repo, s) }
        }
    }
}
