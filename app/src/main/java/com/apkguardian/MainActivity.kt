package com.apkguardian

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.apkguardian.core.preferences.AppPreferences
import com.apkguardian.core.preferences.ThemeMode
import com.apkguardian.navigation.AppNavigation
import com.apkguardian.navigation.Routes
import com.apkguardian.ui.theme.GuardianTheme
import kotlinx.coroutines.flow.first

class MainActivity : ComponentActivity() {

    private val prefs by lazy { AppPreferences(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themeMode by prefs.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
            // La ruta inicial se decide una sola vez para no reiniciar la navegación.
            var startRoute by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(Unit) {
                startRoute = if (prefs.setupDone.first()) Routes.DASHBOARD else Routes.WELCOME
            }

            GuardianTheme(themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    startRoute?.let { AppNavigation(prefs, it) }
                }
            }
        }
    }
}
