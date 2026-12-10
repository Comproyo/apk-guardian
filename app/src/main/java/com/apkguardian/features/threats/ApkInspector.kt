package com.apkguardian.features.threats

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.apkguardian.core.apps.AnalysisContext
import com.apkguardian.core.apps.AppFacts
import com.apkguardian.core.apps.AppScanner
import com.apkguardian.core.apps.RiskAnalyzer
import com.apkguardian.core.apps.RiskAssessment
import java.io.File
import java.security.MessageDigest

data class ThreatResult(
    val fileName: String,
    val sizeBytes: Long,
    val sha256: String,
    val facts: AppFacts,
    val assessment: RiskAssessment,
    /** null = la app no está instalada; true/false = su firma coincide o no con la instalada. */
    val sameSignatureAsInstalled: Boolean?,
)

sealed interface InspectOutcome {
    data class Ok(val result: ThreatResult) : InspectOutcome
    data class Fail(val message: String) : InspectOutcome
}

/**
 * Lee un APK elegido por el usuario sin instalarlo ni ejecutarlo. Se copia a la caché
 * temporal solo para leer su manifiesto y se borra al terminar. Nada sale del teléfono.
 */
object ApkInspector {
    const val MAX_BYTES = 300L * 1024 * 1024

    fun inspect(context: Context, uri: Uri): InspectOutcome {
        val resolver = context.contentResolver
        var name = "archivo.apk"
        var declaredSize = -1L
        try {
            resolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIndex >= 0) name = cursor.getString(nameIndex) ?: name
                    if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) declaredSize = cursor.getLong(sizeIndex)
                }
            }
        } catch (e: Exception) {
            // Sin nombre ni tamaño declarados: se calculan al leer.
        }
        if (declaredSize > MAX_BYTES) return InspectOutcome.Fail("El archivo es demasiado grande (máximo 300 MB).")

        val temp = File(context.cacheDir, "analysis_${System.nanoTime()}.apk")
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            var total = 0L
            val input = resolver.openInputStream(uri) ?: return InspectOutcome.Fail("No se pudo abrir el archivo.")
            input.use { source ->
                temp.outputStream().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = source.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_BYTES) return InspectOutcome.Fail("El archivo es demasiado grande (máximo 300 MB).")
                        digest.update(buffer, 0, read)
                        out.write(buffer, 0, read)
                    }
                }
            }
            val sha = digest.digest().joinToString("") { "%02x".format(it) }

            val facts = AppScanner.fromArchive(context, temp.absolutePath)
                ?: return InspectOutcome.Fail(
                    "No parece un APK válido o está dañado. Los paquetes .apks, .xapk o .aab no se pueden analizar aquí."
                )
            val installedCerts = AppScanner.installedCerts(context, facts.packageName)
            val assessment = RiskAnalyzer.assess(facts, AnalysisContext(installedCerts = installedCerts))
            val same = installedCerts?.let { installed ->
                if (facts.certSha256.isEmpty()) null else facts.certSha256.any { it in installed }
            }
            return InspectOutcome.Ok(ThreatResult(name, total, sha, facts, assessment, same))
        } catch (e: Exception) {
            return InspectOutcome.Fail("No se pudo analizar el archivo.")
        } finally {
            temp.delete()
        }
    }
}
