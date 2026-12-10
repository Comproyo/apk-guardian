package com.apkguardian.features.placeholder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.apkguardian.core.compatibility.ProtectionStatus
import com.apkguardian.features.modules.ModuleInfo
import com.apkguardian.ui.components.BulletList
import com.apkguardian.ui.components.DetailScaffold
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.IconBadge
import com.apkguardian.ui.components.SectionTitle
import com.apkguardian.ui.components.StatusBadge

/** Pantalla honesta para módulos aún no construidos: alcance, límites y etapa. */
@Composable
fun ModuleInfoScreen(module: ModuleInfo, onBack: () -> Unit) {
    DetailScaffold(module.title, onBack) {
        GuardianCard {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                IconBadge(module.icon, filled = true, size = 52)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(module.summary, style = MaterialTheme.typography.bodyMedium)
                    StatusBadge(ProtectionStatus.NO_VERIFICADA)
                    Text(
                        "Se construye en la Etapa ${module.stage}.",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        if (module.willDo.isNotEmpty()) {
            SectionTitle("Qué hará")
            BulletList(module.willDo)
        }
        if (module.limits.isNotEmpty()) {
            SectionTitle("Límites de Android")
            BulletList(module.limits)
        }
    }
}
