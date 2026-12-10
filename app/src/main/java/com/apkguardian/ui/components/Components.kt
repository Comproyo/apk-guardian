@file:OptIn(ExperimentalMaterial3Api::class)

package com.apkguardian.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.apkguardian.core.compatibility.ProtectionStatus
import com.apkguardian.core.compatibility.StatusGroup

/** Pantalla con título grande para las pestañas principales. */
@Composable
fun TabScreen(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        content()
    }
}

/** Pantalla secundaria con barra superior y botón Volver. */
@Composable
fun DetailScaffold(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}

@Composable
fun GuardianCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.surfaceContainer,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = CardDefaults.cardColors(containerColor = containerColor)
    val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier.fillMaxWidth(), colors = colors, border = border, content = content)
    } else {
        Card(modifier = modifier.fillMaxWidth(), colors = colors, border = border, content = content)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
}

@Composable
fun BulletList(items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("•", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                value,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.End,
                fontWeight = FontWeight.Medium,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

/** Icono dentro de un círculo tintado. */
@Composable
fun IconBadge(icon: ImageVector, filled: Boolean = false, size: Int = 44) {
    val bg = if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer
    val fg = if (filled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
    Surface(shape = CircleShape, color = bg, modifier = Modifier.size(size.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size((size * 0.5f).dp))
        }
    }
}

/**
 * Distintivo de estado. Se distingue por forma e icono, no solo por color:
 * activa = relleno naranja, limitada = naranja suave, inactiva/sin verificar = contorno neutro.
 */
@Composable
fun StatusBadge(status: ProtectionStatus) {
    val scheme = MaterialTheme.colorScheme
    val container: androidx.compose.ui.graphics.Color
    val content: androidx.compose.ui.graphics.Color
    val icon: ImageVector
    val border: BorderStroke?
    when (status.group) {
        StatusGroup.ACTIVA -> {
            container = scheme.primary; content = scheme.onPrimary
            icon = Icons.Default.CheckCircle; border = null
        }
        StatusGroup.LIMITADA -> {
            container = scheme.primaryContainer; content = scheme.onPrimaryContainer
            icon = Icons.Default.Warning; border = null
        }
        StatusGroup.INACTIVA -> {
            container = scheme.surface; content = scheme.onSurfaceVariant
            icon = Icons.Default.Info; border = BorderStroke(1.dp, scheme.outline)
        }
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = container,
        contentColor = content,
        border = border,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Text(status.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Nivel de riesgo: alto = naranja lleno, medio = naranja suave, bajo o sin datos = contorno neutro. */
@Composable
fun RiskBadge(level: com.apkguardian.core.apps.RiskLevel) {
    val scheme = MaterialTheme.colorScheme
    val container: androidx.compose.ui.graphics.Color
    val content: androidx.compose.ui.graphics.Color
    val icon: ImageVector
    val border: BorderStroke?
    when (level) {
        com.apkguardian.core.apps.RiskLevel.ALTO -> {
            container = scheme.primary; content = scheme.onPrimary
            icon = Icons.Default.Warning; border = null
        }
        com.apkguardian.core.apps.RiskLevel.MEDIO -> {
            container = scheme.primaryContainer; content = scheme.onPrimaryContainer
            icon = Icons.Default.Warning; border = null
        }
        com.apkguardian.core.apps.RiskLevel.BAJO -> {
            container = scheme.surface; content = scheme.onSurfaceVariant
            icon = Icons.Default.CheckCircle; border = BorderStroke(1.dp, scheme.outline)
        }
        com.apkguardian.core.apps.RiskLevel.SIN_INFORMACION -> {
            container = scheme.surface; content = scheme.onSurfaceVariant
            icon = Icons.Default.Info; border = BorderStroke(1.dp, scheme.outline)
        }
    }
    Surface(shape = RoundedCornerShape(50), color = container, contentColor = content, border = border) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Text(level.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Círculo con la inicial de la aplicación. */
@Composable
fun LetterAvatar(text: String, size: Int = 42) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(size.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text.trim().take(1).uppercase().ifEmpty { "?" },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

/** Tarjeta con título, explicación y estado de una función. */
@Composable
fun StatusCard(title: String, detail: String, status: ProtectionStatus) {
    GuardianCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            StatusBadge(status)
        }
    }
}

/** Resultado del análisis: nivel, indicios y aviso de que no es un veredicto. */
@Composable
fun RiskSummaryCard(assessment: com.apkguardian.core.apps.RiskAssessment) {
    GuardianCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            RiskBadge(assessment.level)
            val concerns = assessment.indicators.filter { it.weight > 0 }
            val notes = assessment.indicators.filter { it.weight == 0 }
            if (concerns.isNotEmpty()) {
                Text("Indicios encontrados", style = MaterialTheme.typography.titleSmall)
                BulletList(concerns.map { it.text })
            }
            if (notes.isNotEmpty()) BulletList(notes.map { it.text })
            Text(
                "Son indicios, no un veredicto: pedir permisos no convierte a una aplicación en malware.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Lista numerada para pasos que deben seguirse en orden. */
@Composable
fun NumberedList(items: List<String>, start: Int = 1) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEachIndexed { index, text ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "${index + start}.",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
        }
    }
}
