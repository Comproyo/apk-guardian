package com.apkguardian.features.modules

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector
import com.apkguardian.navigation.Routes

/**
 * Describe cada módulo. [implemented] = false significa que la pantalla solo informa
 * del alcance real y la etapa en la que se construirá (no simula ninguna protección).
 */
data class ModuleInfo(
    val route: String,
    val title: String,
    val summary: String,
    val icon: ImageVector,
    val stage: Int,
    val implemented: Boolean,
    val willDo: List<String> = emptyList(),
    val limits: List<String> = emptyList(),
)

object Modules {
    val all: List<ModuleInfo> = listOf(
        ModuleInfo(
            Routes.PROTECTION_STATUS, "Estado de protección",
            "Qué está activo, limitado o sin verificar.", Icons.Default.CheckCircle, 2, true,
        ),
        ModuleInfo(
            Routes.DIAGNOSTICS, "Diagnóstico",
            "Datos reales del dispositivo y de la administración.", Icons.Default.Info, 2, true,
        ),
        ModuleInfo(
            Routes.ADMIN, "Administración avanzada",
            "Device Owner, bloqueos reales y alternativas.", Icons.Default.Settings, 5, true,
        ),
        ModuleInfo(
            Routes.PIN, "PIN y acceso",
            "PIN de administrador y registro de accesos.", Icons.Default.Lock, 3, true,
        ),
        ModuleInfo(
            Routes.EMERGENCY, "Código de emergencia",
            "Recuperar el acceso si olvidas el PIN.", Icons.Default.Notifications, 3, true,
        ),
        ModuleInfo(
            Routes.INSTALL_BLOCK, "Supervisión de instalaciones",
            "Qué se puede supervisar hoy y qué requiere Device Owner.", Icons.Default.Add, 4, true,
        ),
        ModuleInfo(
            Routes.PLAY_STORE, "Control de Play Store",
            "Origen de las apps y guía de controles parentales.", Icons.Default.ShoppingCart, 4, true,
        ),
        ModuleInfo(
            Routes.APP_MANAGER, "Administrador de aplicaciones",
            "Aplicaciones instaladas, su origen y su nivel de riesgo.", Icons.Default.AccountBox, 4, true,
        ),
        ModuleInfo(
            Routes.THREATS, "Análisis de amenazas",
            "Revisa un archivo APK antes de instalarlo.", Icons.Default.Search, 4, true,
        ),
        ModuleInfo(
            Routes.USB_ADB, "Protección USB y ADB",
            "Estado de la depuración USB.", Icons.Default.Build, 6, false,
            willDo = listOf(
                "Informar si la depuración USB está habilitada.",
                "Explicar cómo desactivarla.",
            ),
            limits = listOf(
                "Una aplicación normal no puede desactivar ADB ni impedir instalaciones desde un ordenador autorizado.",
                "El estado actual ya aparece en Diagnóstico.",
            ),
        ),
        ModuleInfo(
            Routes.CHILD_MODE, "Modo infantil",
            "Control parental con PIN.", Icons.Default.Face, 6, false,
            willDo = listOf(
                "Lista de aplicaciones autorizadas y restringidas.",
                "Configuración administrativa protegida con PIN.",
                "Diagnóstico de permisos.",
            ),
            limits = listOf(
                "No usa accesibilidad ni superposiciones para simular bloqueos.",
                "Las restricciones fuertes requieren Device Owner.",
            ),
        ),
        ModuleInfo(
            Routes.WEB, "Protección web",
            "Filtrado DNS local de dominios peligrosos.", Icons.Default.Share, 6, false,
            willDo = listOf(
                "Bloquear dominios de phishing y de distribución de APK maliciosos.",
                "Listas blanca y negra personalizadas.",
                "Funcionamiento local, sin interceptar HTTPS.",
            ),
            limits = listOf(
                "Android permite una sola VPN activa: puede entrar en conflicto con otra VPN.",
                "No bloquea todos los anuncios de todas las aplicaciones.",
            ),
        ),
        ModuleInfo(
            Routes.BACKUP, "Copias de seguridad",
            "Exportar y restaurar configuración.", Icons.Default.Refresh, 9, false,
            willDo = listOf(
                "Exportar configuración y registros.",
                "Validar la integridad de las copias.",
            ),
            limits = listOf(
                "Las copias nunca contienen el PIN ni claves privadas.",
            ),
        ),
    )
}
