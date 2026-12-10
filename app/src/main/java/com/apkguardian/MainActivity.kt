package com.apkguardian

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.apkguardian.core.apps.AppMonitor
import com.apkguardian.core.preferences.AppPreferences
import com.apkguardian.core.preferences.ThemeMode
import com.apkguardian.core.security.AuthRepository
import com.apkguardian.core.security.AuthState
import com.apkguardian.core.security.SessionLock
import com.apkguardian.features.authentication.LockGate
import com.apkguardian.navigation.AppNavigation
import com.apkguardian.navigation.Routes
import com.apkguardian.ui.theme.GuardianTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val prefs by lazy { AppPreferences(applicationContext) }
    private val auth by lazy { AuthRepository(applicationContext) }
    private var stoppedAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themeMode by prefs.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
            val authState: AuthState? by auth.state.collectAsState(initial = null)
            val setupDone: Boolean? by prefs.setupDone.collectAsState(initial = null)

            GuardianTheme(themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    val a = authState
                    val done = setupDone
                    if (a != null && done != null) {
                        if (a.hasPin && a.requireOnOpen && !SessionLock.unlocked) {
                            LockGate(auth)
                        } else {
                            // Se fija al entrar para no reiniciar la navegación si cambia después.
                            val start = remember { if (done) Routes.DASHBOARD else Routes.WELCOME }
                            AppNavigation(prefs, auth, start)
                        }
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) stoppedAt = SystemClock.elapsedRealtime()
    }

    override fun onStart() {
        super.onStart()
        // Si la app estuvo más de 30 s en segundo plano, vuelve a pedir el PIN.
        if (stoppedAt != 0L && SystemClock.elapsedRealtime() - stoppedAt > LOCK_AFTER_MS) {
            SessionLock.unlocked = false
        }
        stoppedAt = 0L
        // Compara las aplicaciones con la última revisión (no muestra nada en pantalla).
        lifecycleScope.launch {
            try {
                AppMonitor.sync(applicationContext, realtime = false)
            } catch (e: Exception) {
                // Si falla, se reintenta la próxima vez que se abra la app.
            }
        }
    }

    private companion object {
        const val LOCK_AFTER_MS = 30_000L
    }
}
