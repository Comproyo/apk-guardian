package com.apkguardian.features.modules

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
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
            Routes.APPROVAL, "Aprobar apps nuevas",
            "Cada app nueva queda restringida hasta que la apruebes.", Icons.Default.Done, 9, true,
        ),
        ModuleInfo(
            Routes.DIAGNOSTICS, "Diagnóstico",
            "Datos reales del dispositivo y de la administración.", Icons.Default.Info, 2, true,
        ),
        ModuleInfo(
            Routes.BACKGROUND, "Segundo plano y batería",
            "Revisión periódica, avisos y guía por fabricante.", Icons.Default.PlayArrow, 7, true,
        ),
        ModuleInfo(
            Routes.ADMIN, "Protección contra desinstalación",
            "Administrador de dispositivo y permisos de instalación.", Icons.Default.Settings, 5, true,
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
            "Quién puede instalar apps y qué se supervisa hoy.", Icons.Default.Add, 4, true,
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
            "Estado de la depuración USB y registro de cambios.", Icons.Default.Build, 6, true,
        ),
        ModuleInfo(
            Routes.CHILD_MODE, "Modo infantil",
            "Pantalla de inicio con solo las apps permitidas.", Icons.Default.Face, 6, true,
        ),
        ModuleInfo(
            Routes.WEB, "Protección web",
            "Bloquea dominios de phishing y de malware.", Icons.Default.Share, 6, true,
        ),
        ModuleInfo(
            Routes.BACKUP, "Copias de seguridad",
            "Guardar y restaurar tus ajustes con verificación.", Icons.Default.Refresh, 8, true,
        ),
    )
}
