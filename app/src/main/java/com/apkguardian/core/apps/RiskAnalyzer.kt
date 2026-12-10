package com.apkguardian.core.apps

data class PermEntry(val description: String, val weight: Int)

object PermissionCatalog {
    private val permissions: Map<String, PermEntry> = mapOf(
        "android.permission.READ_SMS" to PermEntry("Leer mensajes SMS", 3),
        "android.permission.RECEIVE_SMS" to PermEntry("Recibir mensajes SMS", 3),
        "android.permission.SEND_SMS" to PermEntry("Enviar mensajes SMS", 3),
        "android.permission.INSTALL_PACKAGES" to PermEntry("Instalar aplicaciones sin confirmación", 3),
        "android.permission.READ_CALL_LOG" to PermEntry("Leer el registro de llamadas", 2),
        "android.permission.ACCESS_BACKGROUND_LOCATION" to PermEntry("Ubicación en segundo plano", 2),
        "android.permission.SYSTEM_ALERT_WINDOW" to PermEntry("Dibujar sobre otras aplicaciones", 2),
        "android.permission.REQUEST_INSTALL_PACKAGES" to PermEntry("Solicitar la instalación de otras aplicaciones", 2),
        "android.permission.MANAGE_EXTERNAL_STORAGE" to PermEntry("Acceso a todos los archivos", 2),
        "android.permission.READ_CONTACTS" to PermEntry("Leer contactos", 1),
        "android.permission.RECORD_AUDIO" to PermEntry("Grabar audio", 1),
        "android.permission.CAMERA" to PermEntry("Usar la cámara", 1),
        "android.permission.ACCESS_FINE_LOCATION" to PermEntry("Ubicación precisa", 1),
        "android.permission.READ_PHONE_STATE" to PermEntry("Leer el estado del teléfono", 1),
        "android.permission.REQUEST_DELETE_PACKAGES" to PermEntry("Solicitar la desinstalación de aplicaciones", 1),
        "android.permission.PACKAGE_USAGE_STATS" to PermEntry("Ver el uso de otras aplicaciones", 1),
        "android.permission.WRITE_SETTINGS" to PermEntry("Modificar ajustes del sistema", 1),
        "android.permission.QUERY_ALL_PACKAGES" to PermEntry("Ver todas las aplicaciones instaladas", 1),
    )

    /** Permisos que se exigen a componentes declarados (servicios o receptores). */
    private val bindings: Map<String, PermEntry> = mapOf(
        "android.permission.BIND_ACCESSIBILITY_SERVICE" to PermEntry("Servicio de accesibilidad: puede leer y controlar la pantalla", 3),
        "android.permission.BIND_DEVICE_ADMIN" to PermEntry("Administrador de dispositivo", 3),
        "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE" to PermEntry("Puede leer tus notificaciones", 2),
        "android.permission.BIND_INPUT_METHOD" to PermEntry("Teclado propio: podría ver lo que escribes", 2),
        "android.permission.BIND_VPN_SERVICE" to PermEntry("Servicio de VPN", 1),
    )

    fun permission(name: String): PermEntry? = permissions[name]
    fun binding(name: String): PermEntry? = bindings[name]
}

enum class RiskLevel(val label: String) {
    BAJO("Riesgo bajo"),
    MEDIO("Riesgo medio"),
    ALTO("Riesgo alto"),
    SIN_INFORMACION("Sin información suficiente"),
}

/** Un indicio. Con peso 0 es solo una nota informativa. */
data class Indicator(val text: String, val weight: Int)

data class RiskAssessment(val level: RiskLevel, val score: Int, val indicators: List<Indicator>)

data class AppFacts(
    val packageName: String,
    val label: String,
    val versionName: String?,
    val versionCode: Long,
    val isSystem: Boolean,
    val installer: String?,
    val initiator: String?,
    val source: InstallSource,
    val firstInstall: Long,
    val lastUpdate: Long,
    val permissions: List<String>,
    val permissionsKnown: Boolean,
    val bindPermissions: Set<String>,
    val certSha256: List<String>,
)

data class AnalysisContext(
    /** Firmas de la misma aplicación si ya está instalada (para detectar firmas distintas). */
    val installedCerts: Set<String>? = null,
    val knownApps: List<KnownRef> = KnownApps.all,
)

/**
 * Clasificador local. Pedir permisos no convierte a una app en malware: se suman indicios y el
 * resultado es una orientación, no un veredicto. Las apps de tiendas pesan menos y nunca pasan
 * de riesgo medio por permisos; solo una firma distinta puede subirlas a alto.
 */
object RiskAnalyzer {

    fun assess(facts: AppFacts, context: AnalysisContext = AnalysisContext()): RiskAssessment {
        if (!facts.permissionsKnown && facts.certSha256.isEmpty()) {
            return RiskAssessment(
                RiskLevel.SIN_INFORMACION, 0,
                listOf(Indicator("No se pudieron leer los permisos ni la firma de esta aplicación.", 0)),
            )
        }
        if (facts.isSystem) {
            return RiskAssessment(RiskLevel.BAJO, 0, listOf(Indicator("Aplicación del sistema.", 0)))
        }

        val indicators = mutableListOf<Indicator>()
        for (permission in facts.permissions.distinct()) {
            PermissionCatalog.permission(permission)?.let { indicators += Indicator(it.description, it.weight) }
        }
        for (binding in facts.bindPermissions) {
            PermissionCatalog.binding(binding)?.let { indicators += Indicator(it.description, it.weight) }
        }

        if (facts.source.isTrusted) {
            indicators += Indicator("Instalada desde: ${facts.source.label}.", 0)
        } else {
            indicators += Indicator("No procede de una tienda de aplicaciones (${facts.source.label}).", 1)
        }

        var certMismatch = false
        val installed = context.installedCerts
        if (installed != null && facts.certSha256.isNotEmpty() && facts.certSha256.none { it in installed }) {
            certMismatch = true
            indicators += Indicator(
                "Tiene el mismo identificador que una app instalada, pero otra firma. No podría actualizarla.", 6,
            )
        }

        if (facts.source != InstallSource.GOOGLE_PLAY) {
            Similarity.findImpersonation(facts.label, facts.packageName, context.knownApps)
                ?.let { indicators += it }
        }

        val score = indicators.sumOf { it.weight }
        val level = when {
            certMismatch -> RiskLevel.ALTO
            facts.source == InstallSource.GOOGLE_PLAY || facts.source == InstallSource.TIENDA ->
                if (score / 2 >= 3) RiskLevel.MEDIO else RiskLevel.BAJO
            score >= 6 -> RiskLevel.ALTO
            score >= 3 -> RiskLevel.MEDIO
            else -> RiskLevel.BAJO
        }
        return RiskAssessment(level, score, indicators.sortedByDescending { it.weight })
    }
}
