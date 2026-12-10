package com.apkguardian.features.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.apkguardian.ui.components.BulletList
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.SectionTitle
import com.apkguardian.ui.components.TabScreen

@Composable
fun HistoryScreen() {
    TabScreen("Historial") {
        GuardianCard {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sin eventos registrados", style = MaterialTheme.typography.titleMedium)
                Text(
                    "El historial de seguridad se activa en la Etapa 6 con una base de datos local. Hasta entonces no se registra ningún evento.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        SectionTitle("Qué se registrará")
        BulletList(
            listOf(
                "Aplicaciones nuevas detectadas e instalador identificado.",
                "Cambios de permisos y de estado de protección.",
                "Intentos de acceso al administrador.",
                "Errores y eventos de diagnóstico.",
            )
        )
        SectionTitle("Qué podrás hacer")
        BulletList(
            listOf(
                "Filtrar por categoría y buscar por aplicación.",
                "Eliminar y exportar registros.",
            )
        )
    }
}
