package com.apkguardian.core.backup

import com.apkguardian.core.preferences.ThemeMode
import com.apkguardian.core.web.ListParser
import com.apkguardian.core.web.ListSource
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/** Lo que se guarda en una copia. Nunca incluye el PIN, el código de emergencia ni claves. */
data class BackupData(
    val theme: String,
    val periodic: Boolean,
    val notifications: Boolean,
    val childAllowed: Set<String>,
    val webBlocked: Set<String>,
    val webAllowed: Set<String>,
    val webSources: Set<String>,
)

sealed interface DecodedBackup {
    data class Ok(val data: BackupData, val createdAt: Long, val appVersion: String) : DecodedBackup
    data class Error(val message: String) : DecodedBackup
}

object BackupCodec {
    const val FORMAT = "apkguardian-backup"
    const val VERSION = 1
    const val MAX_BYTES = 1_000_000
    private const val MAX_PACKAGES = 2_000
    private const val MAX_DOMAINS = 10_000

    private val packagePattern = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+$")

    /** Texto fijo y ordenado de los datos: sobre él se calcula la huella de integridad. */
    fun canonical(data: BackupData): String = listOf(
        "theme=${data.theme}",
        "periodic=${data.periodic}",
        "notifications=${data.notifications}",
        "child=${data.childAllowed.sorted().joinToString(",")}",
        "blocked=${data.webBlocked.sorted().joinToString(",")}",
        "allowed=${data.webAllowed.sorted().joinToString(",")}",
        "sources=${data.webSources.sorted().joinToString(",")}",
    ).joinToString("\n")

    fun checksum(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    fun encode(data: BackupData, createdAt: Long, appVersion: String): String {
        val payload = JSONObject()
            .put("theme", data.theme)
            .put("periodic", data.periodic)
            .put("notifications", data.notifications)
            .put("childAllowed", JSONArray(data.childAllowed.sorted()))
            .put("webBlocked", JSONArray(data.webBlocked.sorted()))
            .put("webAllowed", JSONArray(data.webAllowed.sorted()))
            .put("webSources", JSONArray(data.webSources.sorted()))
        return JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("createdAt", createdAt)
            .put("appVersion", appVersion)
            .put("payload", payload)
            .put("sha256", checksum(canonical(data)))
            .toString(2)
    }

    fun decode(text: String): DecodedBackup {
        if (text.length > MAX_BYTES) return DecodedBackup.Error("El archivo es demasiado grande para ser una copia.")
        val root = try {
            JSONObject(text)
        } catch (e: Exception) {
            return DecodedBackup.Error("El archivo no es una copia de APK Guardian.")
        }
        if (root.optString("format") != FORMAT) {
            return DecodedBackup.Error("El archivo no es una copia de APK Guardian.")
        }
        val version = root.optInt("version", -1)
        if (version < 1) return DecodedBackup.Error("La copia no indica su versión.")
        if (version > VERSION) {
            return DecodedBackup.Error("La copia es de una versión más nueva de la app. Actualiza APK Guardian e inténtalo de nuevo.")
        }
        val payload = root.optJSONObject("payload") ?: return DecodedBackup.Error("La copia está incompleta.")

        val theme = payload.optString("theme")
        if (ThemeMode.values().none { it.name == theme }) return DecodedBackup.Error("La copia tiene un tema no válido.")

        val child = readSet(payload.optJSONArray("childAllowed"), MAX_PACKAGES) { packagePattern.matches(it) }
            ?: return DecodedBackup.Error("La lista de apps permitidas no es válida.")
        val blocked = readSet(payload.optJSONArray("webBlocked"), MAX_DOMAINS) { ListParser.isValidDomain(it) }
            ?: return DecodedBackup.Error("La lista negra no es válida.")
        val allowed = readSet(payload.optJSONArray("webAllowed"), MAX_DOMAINS) { ListParser.isValidDomain(it) }
            ?: return DecodedBackup.Error("La lista blanca no es válida.")
        val knownSources = ListSource.values().map { it.id }.toSet()
        val sources = readSet(payload.optJSONArray("webSources"), 20) { it in knownSources }
            ?: return DecodedBackup.Error("Las listas descargables no son válidas.")

        val data = BackupData(
            theme = theme,
            periodic = payload.optBoolean("periodic", true),
            notifications = payload.optBoolean("notifications", false),
            childAllowed = child,
            webBlocked = blocked,
            webAllowed = allowed,
            webSources = sources,
        )
        val expected = root.optString("sha256")
        if (!expected.equals(checksum(canonical(data)), ignoreCase = true)) {
            return DecodedBackup.Error("La copia está dañada o fue modificada: la verificación de integridad falló.")
        }
        return DecodedBackup.Ok(data, root.optLong("createdAt", 0L), root.optString("appVersion"))
    }

    /** null si hay demasiados elementos o alguno no es válido. */
    private fun readSet(array: JSONArray?, max: Int, valid: (String) -> Boolean): Set<String>? {
        if (array == null) return emptySet()
        if (array.length() > max) return null
        val result = LinkedHashSet<String>()
        for (i in 0 until array.length()) {
            val item = array.optString(i, "")
            if (item.isEmpty() || !valid(item)) return null
            result.add(item)
        }
        return result
    }
}
