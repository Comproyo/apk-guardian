package com.apkguardian.features.parental

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.apkguardian.MainActivity
import com.apkguardian.core.preferences.ThemeMode
import com.apkguardian.core.schedule.TimeOfDay
import com.apkguardian.core.security.AuthRepository
import com.apkguardian.core.security.AuthState
import com.apkguardian.core.security.SessionLock
import com.apkguardian.features.authentication.PinVerifyDialog
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.LetterAvatar
import com.apkguardian.ui.theme.GuardianTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pantalla de inicio del Modo infantil. Muestra solo las apps permitidas.
 * No usa accesibilidad ni superposiciones: es una pantalla de inicio normal que el propietario elige.
 */
class KidsHomeActivity : ComponentActivity() {
    private val auth by lazy { AuthRepository(applicationContext) }
    private val store by lazy { ChildModeStore(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GuardianTheme(ThemeMode.SYSTEM) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    // Es la pantalla de inicio: el botón Atrás no debe cerrarla.
                    BackHandler(enabled = true) { }
                    KidsHomeScreen(auth, store)
                }
            }
        }
    }
}

@Composable
private fun KidsHomeScreen(auth: AuthRepository, store: ChildModeStore) {
    val context = LocalContext.current
    val allowed by store.allowed.collectAsState(initial = emptySet())
    val authState by auth.state.collectAsState(initial = AuthState())
    var apps by remember { mutableStateOf<List<LaunchableApp>>(emptyList()) }
    var askPin by remember { mutableStateOf(false) }
    val clock = rememberChildClock()
    val contactName by store.parentName.collectAsState(initial = "")
    val contactPhone by store.parentPhone.collectAsState(initial = "")

    LaunchedEffect(allowed) {
        apps = withContext(Dispatchers.Default) {
            LaunchableApps.list(context).filter { it.packageName in allowed }
        }
    }

    fun openParents() {
        SessionLock.unlock()
        context.startActivity(Intent(context, MainActivity::class.java))
    }

    if (askPin) {
        PinVerifyDialog(
            auth = auth,
            title = "Acceso de padres",
            onDismiss = { askPin = false },
            onVerified = { askPin = false; openParents() },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Mis aplicaciones", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = { if (authState.hasPin) askPin = true else openParents() }) { Text("Padres") }
        }
        if (clock.pause.active) {
            GuardianCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Internet en pausa",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        describePause(clock.pause),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
        val rest = clock.rest
        when {
            rest != null -> GuardianCard(modifier = Modifier.weight(1f)) {
                Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Hora de descanso", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Las aplicaciones vuelven a las ${TimeOfDay.format(rest.endMinute)}.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            apps.isEmpty() -> {
                GuardianCard {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Todavía no hay aplicaciones", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Un adulto puede elegirlas con el botón «Padres».",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
            }
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(92.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(apps, key = { it.packageName }) { app -> AppTile(app) }
            }
        }
        if (contactPhone.isNotBlank()) {
            Button(
                onClick = { dial(context, contactPhone) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text("Llamar a ${contactName.ifBlank { "mamá o papá" }}")
            }
        }
    }
}

@Composable
private fun AppTile(app: LaunchableApp) {
    val context = LocalContext.current
    val icon: ImageBitmap? by produceState<ImageBitmap?>(null, app.packageName) {
        value = withContext(Dispatchers.Default) {
            try {
                context.packageManager.getApplicationIcon(app.packageName).toBitmap(112, 112).asImageBitmap()
            } catch (e: Exception) {
                null
            }
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { launch(context, app.packageName) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val bitmap = icon
        if (bitmap != null) {
            Image(bitmap = bitmap, contentDescription = null, modifier = Modifier.size(64.dp))
        } else {
            LetterAvatar(app.label, size = 64)
        }
        Text(
            app.label,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

private fun launch(context: Context, packageName: String) {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        // La app ya no se puede abrir.
    }
}

/** Abre el marcador con el número escrito. No hace la llamada: hay que tocar «llamar». */
private fun dial(context: Context, phone: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(phone))))
    } catch (e: Exception) {
        // Este teléfono no tiene marcador disponible.
    }
}
