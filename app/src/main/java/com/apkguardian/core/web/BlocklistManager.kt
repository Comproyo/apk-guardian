package com.apkguardian.core.web

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Listas públicas de dominios peligrosos. Cada una tiene direcciones de respaldo por si una falla. */
enum class ListSource(val id: String, val title: String, val description: String, val urls: List<String>) {
    MALWARE(
        "urlhaus", "Malware y APK maliciosos (URLhaus)",
        "Sitios que distribuyen malware, filtrada para no incluir webs populares.",
        listOf(
            "https://malware-filter.gitlab.io/malware-filter/urlhaus-filter-domains-online.txt",
            "https://curbengh.github.io/malware-filter/urlhaus-filter-domains-online.txt",
            "https://malware-filter.pages.dev/urlhaus-filter-domains-online.txt",
        ),
    ),
    PHISHING(
        "phishing_army", "Phishing (Phishing Army)",
        "Sitios que suplantan bancos, redes sociales y otros servicios.",
        listOf(
            "https://phishing.army/download/phishing-army-domains.txt",
            "https://phishing.army/download/phishing_army_blocklist_extended.txt",
        ),
    ),
    ADS(
        "adaway", "Anuncios y rastreadores (AdAway)",
        "Publicidad, incluida la engañosa, y rastreadores. Puede ocultar anuncios en navegadores y apps.",
        listOf(
            "https://adaway.org/hosts.txt",
            "https://raw.githubusercontent.com/AdAway/adaway.github.io/master/hosts.txt",
        ),
    ),
}

/**
 * Descarga y lee las listas. Solo se conecta cuando el usuario pulsa «Actualizar», solo por HTTPS,
 * y no envía ningún dato del teléfono (la petición solo revela tu dirección IP al servidor de la lista).
 */
object BlocklistManager {
    private const val MAX_BYTES = 40L * 1024 * 1024

    private fun directory(context: Context): File =
        File(context.filesDir, "webprotection").apply { mkdirs() }

    private fun fileOf(context: Context, source: ListSource): File =
        File(directory(context), "${source.id}.txt")

    /** Devuelve cuántos dominios se descargaron, o el motivo del fallo. */
    suspend fun download(context: Context, source: ListSource): Result<Int> = withContext(Dispatchers.IO) {
        var lastError: Exception? = null
        for (address in source.urls) {
            try {
                val domains = ListParser.parse(fetch(address))
                if (domains.isEmpty()) throw IOException("La lista descargada no contiene dominios válidos.")
                write(fileOf(context, source), domains)
                return@withContext Result.success(domains.size)
            } catch (e: Exception) {
                lastError = e
            }
        }
        Result.failure(lastError ?: IOException("No hay conexión."))
    }

    /** Dominios de las listas activas ya descargadas, sin los servicios esenciales. */
    fun loadDomains(context: Context, enabled: Set<String>): Set<String> {
        val result = HashSet<String>()
        for (source in ListSource.values()) {
            if (source.id !in enabled) continue
            val file = fileOf(context, source)
            if (file.exists()) {
                try {
                    result.addAll(ListParser.parse(file.readText()))
                } catch (e: Exception) {
                    // Archivo dañado: se ignora y se vuelve a descargar con «Actualizar».
                }
            }
        }
        result.removeAll(SafeDomains.all)
        return result
    }

    private fun write(file: File, domains: Set<String>) {
        val temp = File(file.parentFile, file.name + ".tmp")
        temp.writeText(domains.joinToString("\n"))
        if (!temp.renameTo(file)) {
            file.delete()
            temp.renameTo(file)
        }
    }

    private fun fetch(address: String): String {
        require(address.startsWith("https://")) { "Solo se permiten direcciones HTTPS." }
        val connection = URL(address).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.requestMethod = "GET"
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", "APKGuardian/1.0")
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("El servidor respondió ${connection.responseCode}.")
            }
            val out = ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > MAX_BYTES) throw IOException("La lista es demasiado grande.")
                    out.write(buffer, 0, read)
                }
            }
            return out.toString("UTF-8")
        } finally {
            connection.disconnect()
        }
    }
}
