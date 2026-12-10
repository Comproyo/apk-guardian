package com.apkguardian

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.apkguardian.core.compatibility.DeviceInfo

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GuardianTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    BaseScreen(DeviceInfo.read())
                }
            }
        }
    }
}

@Composable
private fun GuardianTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
    MaterialTheme(colorScheme = colors, content = content)
}

@Composable
private fun BaseScreen(info: DeviceInfo) {
    Column(
        modifier = Modifier.systemBarsPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("APK Guardian", style = MaterialTheme.typography.headlineMedium)
        Text("Etapa 1: base del proyecto", style = MaterialTheme.typography.titleMedium)
        Text("Fabricante: ${info.manufacturer}")
        Text("Modelo: ${info.model}")
        Text("Android: ${info.androidRelease} (API ${info.apiLevel})")
        Text(
            if (info.isSupported) "Versión compatible (Android 10 o superior)."
            else "Versión no compatible: se requiere Android 10 o superior."
        )
        Text("Aún no hay protecciones activas. Se añadirán por etapas.")
    }
}
