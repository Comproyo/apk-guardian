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
            Routes.PIN, "PIN de administrador",
            "Acceso protegido a la configuración.", Icons.Default.Lock, 3, false,
            willDo = listOf(
                "Crear y confirmar un PIN de administrador.",
                "Código de emergencia independiente, definido por el propietario.",
                "Espera progresiva tras intentos fallidos.",
                "Verificadores guardados con Android Keystore, nunca en texto plano.",
            ),
            limits = listOf(
                "Un PIN interno protege esta aplicación, pero no impide desinstalarla desde Ajustes del sistema.",
                "No existen códigos universales ni puertas traseras.",
            ),
        ),
        ModuleInfo(
            Routes.EMERGENCY, "Recuperación de emergencia",
            "Recuperar el acceso con el código del propietario.", Icons.Default.Notifications, 3, false,
            willDo = listOf(
                "Recuperar el acceso con el código de emergencia que tú definas.",
                "Registrar los intentos de recuperación en el historial.",
            ),
            limits = listOf(
                "Si pierdes PIN y código de emergencia, la recuperación puede requerir borrar los datos de la aplicación.",
            ),
        ),
        ModuleInfo(
            Routes.INSTALL_BLOCK, "Bloqueo de instalaciones",
            "Fuentes de instalación y restricciones disponibles.", Icons.Default.Add, 4, false,
            willDo = listOf(
                "Detectar aplicaciones nuevas cuando Android envíe el evento.",
                "Identificar el instalador de cada aplicación cuando la API lo permita.",
                "Mostrar el estado real de cada restricción.",
            ),
            limits = listOf(
                "Detectar una instalación no es lo mismo que bloquearla.",
                "El bloqueo real (DISALLOW_INSTALL_APPS y similares) requiere Device Owner.",
                "Sin Device Owner, solo se supervisa e informa.",
            ),
        ),
        ModuleInfo(
            Routes.PLAY_STORE, "Control de Play Store",
            "Instalaciones procedentes de Google Play.", Icons.Default.ShoppingCart, 4, false,
            willDo = listOf(
                "Identificar si una aplicación llegó desde Google Play.",
                "Guiar la configuración de controles parentales de Google Play.",
                "Comprobar Play Protect cuando exista información accesible.",
            ),
            limits = listOf(
                "Una aplicación normal no puede bloquear las instalaciones de Play Store.",
                "Los controles de Play Store se configuran dentro de Google Play o con Family Link.",
            ),
        ),
        ModuleInfo(
            Routes.APP_MANAGER, "Administrador de aplicaciones",
            "Lista de aplicaciones instaladas y su origen.", Icons.Default.AccountBox, 4, false,
            willDo = listOf(
                "Listar aplicaciones con versión, instalador y permisos declarados.",
                "Marcar aplicaciones como autorizadas o restringidas.",
            ),
            limits = listOf(
                "Ver la lista completa de aplicaciones requiere un permiso especial que se explicará antes de pedirlo.",
            ),
        ),
        ModuleInfo(
            Routes.THREATS, "Análisis de amenazas",
            "Análisis local de aplicaciones y archivos APK.", Icons.Default.Search, 4, false,
            willDo = listOf(
                "Calcular SHA-256, leer permisos, versión y firma.",
                "Clasificar: riesgo bajo, medio, alto o sin información suficiente.",
                "Analizar APK elegidos por ti, sin ejecutarlos.",
            ),
            limits = listOf(
                "Pedir permisos no convierte a una aplicación en malware.",
                "Nada se sube a servidores externos sin tu autorización expresa.",
            ),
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
