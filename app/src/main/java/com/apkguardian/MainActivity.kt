package com.apkguardian

import android.database.ContentObserver
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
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
import com.apkguardian.core.background.BackgroundScheduler
import com.apkguardian.core.compatibility.SettingsMonitor
import com.apkguardian.core.preferences.AppPreferences
import com.apkguardian.core.realtime.RealtimeController
import com.apkguardian.core.realtime.RealtimeWatcher
import com.apkguardian.core.web.RestoreDecision
import com.apkguardian.core.web.WebProtectionRestorer
import com.apkguardian.core.web.WebProtectionStore
import com.apkguardian.core.preferences.ThemeMode
import com.apkguardian.core.security.AuthRepository
import com.apkguardian.core.security.AuthState
import com.apkguardian.core.security.SessionLock
import com.apkguardian.features.authentication.LockGate
import com.apkguardian.navigation.AppNavigation
import com.apkguardian.navigation.Routes
import com.apkguardian.ui.theme.GuardianTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val prefs by lazy { AppPreferences(applicationContext) }
    private val auth by lazy { AuthRepository(applicationContext) }

    // Avisa en vivo si cambia la depuración USB mientras la app está abierta.
    private val adbObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            lifecycleScope.launch {
                try {
                    SettingsMonitor.check(applicationContext)
                } catch (e: Exception) {
                    // Se vuelve a comprobar la próxima vez.
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch {
            prefs.lockTimeoutMs.collect { SessionLock.timeoutMs = it }
        }
        lifecycleScope.launch {
            try {
                if (prefs.periodicEnabled.first()) BackgroundScheduler.schedule(applicationContext)
            } catch (e: Exception) { }
        }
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

    override fun onDestroy() {
        // Si la pantalla se cierra de verdad (no es solo girar el teléfono), el próximo arranque pide el PIN.
        if (!isChangingConfigurations) SessionLock.lockNow()
        super.onDestroy()
    }

    override fun onStop() {
        super.onStop()
        try {
            contentResolver.unregisterContentObserver(adbObserver)
        } catch (e: Exception) { }
        if (!isChangingConfigurations) SessionLock.markLeft()
        RealtimeWatcher.stop(applicationContext, "app")
    }

    override fun onStart() {
        super.onStart()
        // Si estuvo fuera más del tiempo elegido, vuelve a pedir el PIN.
        SessionLock.lockIfExpired()
        RealtimeWatcher.start(applicationContext, "app")
        try {
            contentResolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ADB_ENABLED), false, adbObserver,
            )
        } catch (e: Exception) { }
        // Compara las aplicaciones con la última revisión (no muestra nada en pantalla).
        lifecycleScope.launch {
            try {
                AppMonitor.sync(applicationContext, realtime = false)
                SettingsMonitor.check(applicationContext)
                SettingsMonitor.checkAdmin(applicationContext)
                // Con la app abierta, Android sí permite reactivar la VPN y el servicio de vigilancia.
                val restore = WebProtectionRestorer.restore(applicationContext)
                if (restore.decision == RestoreDecision.INTENTAR) {
                    WebProtectionStore(applicationContext).recordRestore(
                        System.currentTimeMillis(), "Al abrir la app: protección web ${restore.message}",
                    )
                }
                if (prefs.realtimeWatch.first() && !RealtimeWatcher.active.value) {
                    RealtimeController.start(applicationContext)
                }
            } catch (e: Exception) {
                // Si falla, se reintenta la próxima vez que se abra la app.
            }
        }
    }

}
