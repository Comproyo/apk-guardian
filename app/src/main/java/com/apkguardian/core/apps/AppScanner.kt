package com.apkguardian.core.apps

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

data class AppEntry(val facts: AppFacts, val assessment: RiskAssessment)

/** Lectura de aplicaciones con PackageManager. Solo lectura: no ejecuta ni modifica nada. */
object AppScanner {

    private const val FLAGS_DETAIL = PackageManager.GET_PERMISSIONS or
        PackageManager.GET_SERVICES or
        PackageManager.GET_RECEIVERS or
        PackageManager.GET_SIGNING_CERTIFICATES

    // ---------------------------------------------------------- Lectura básica

    @Suppress("DEPRECATION")
    private fun packageInfo(pm: PackageManager, packageName: String, flags: Int): PackageInfo? = try {
        if (Build.VERSION.SDK_INT >= 33) {
            pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            pm.getPackageInfo(packageName, flags)
        }
    } catch (e: Exception) {
        null
    }

    @Suppress("DEPRECATION")
    private fun allPackages(pm: PackageManager): List<PackageInfo> = try {
        if (Build.VERSION.SDK_INT >= 33) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0L))
        } else {
            pm.getInstalledPackages(0)
        }
    } catch (e: Exception) {
        emptyList()
    }

    @Suppress("DEPRECATION")
    fun archiveInfo(pm: PackageManager, path: String): PackageInfo? = try {
        if (Build.VERSION.SDK_INT >= 33) {
            pm.getPackageArchiveInfo(path, PackageManager.PackageInfoFlags.of(FLAGS_DETAIL.toLong()))
        } else {
            pm.getPackageArchiveInfo(path, FLAGS_DETAIL)
        }
    } catch (e: Exception) {
        null
    }

    @Suppress("DEPRECATION")
    private fun installerOf(pm: PackageManager, packageName: String): Pair<String?, String?> = try {
        if (Build.VERSION.SDK_INT >= 30) {
            val info = pm.getInstallSourceInfo(packageName)
            info.installingPackageName to info.initiatingPackageName
        } else {
            pm.getInstallerPackageName(packageName) to null
        }
    } catch (e: Exception) {
        null to null
    }

    private fun isSystem(pi: PackageInfo): Boolean {
        val flags = pi.applicationInfo?.flags ?: return false
        return (flags and ApplicationInfo.FLAG_SYSTEM) != 0
    }

    private fun labelOf(pm: PackageManager, pi: PackageInfo): String =
        try {
            pi.applicationInfo?.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pi.packageName
        } catch (e: Exception) {
            pi.packageName
        }

    private fun fingerprints(pi: PackageInfo): List<String> {
        val signing = pi.signingInfo ?: return emptyList()
        val signers = if (signing.hasMultipleSigners()) signing.apkContentsSigners else signing.signingCertificateHistory
        return signers?.map { sha256Hex(it.toByteArray()) }.orEmpty()
    }

    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString(":") { "%02X".format(it) }

    // ---------------------------------------------------------- Construcción de datos

    private fun factsFrom(
        pm: PackageManager,
        pi: PackageInfo,
        label: String,
        installer: String?,
        initiator: String?,
        source: InstallSource,
        system: Boolean,
        detailed: Boolean,
    ): AppFacts {
        val requested = pi.requestedPermissions?.toList().orEmpty()
        val binds = buildSet {
            pi.services?.forEach { s -> s.permission?.let { add(it) } }
            pi.receivers?.forEach { r -> r.permission?.let { add(it) } }
        }
        return AppFacts(
            packageName = pi.packageName,
            label = label,
            versionName = pi.versionName,
            versionCode = pi.longVersionCode,
            isSystem = system,
            installer = installer,
            initiator = initiator,
            source = source,
            firstInstall = pi.firstInstallTime,
            lastUpdate = pi.lastUpdateTime,
            permissions = requested,
            permissionsKnown = detailed,
            bindPermissions = binds,
            certSha256 = if (detailed) fingerprints(pi) else emptyList(),
        )
    }

    /** Datos completos de una aplicación instalada, o null si ya no existe. */
    fun details(context: Context, packageName: String): AppFacts? {
        val pm = context.packageManager
        val pi = packageInfo(pm, packageName, FLAGS_DETAIL) ?: return null
        val system = isSystem(pi)
        val (installer, initiator) = installerOf(pm, packageName)
        return factsFrom(
            pm, pi, labelOf(pm, pi), installer, initiator,
            InstallSourceClassifier.classify(installer, system), system, detailed = true,
        )
    }

    /** Datos de un archivo APK (sin instalarlo ni ejecutarlo). */
    fun fromArchive(context: Context, path: String): AppFacts? {
        val pm = context.packageManager
        val pi = archiveInfo(pm, path) ?: return null
        val info = pi.applicationInfo ?: return null
        info.sourceDir = path
        info.publicSourceDir = path
        val label = try {
            info.loadLabel(pm).toString().ifBlank { pi.packageName }
        } catch (e: Exception) {
            pi.packageName
        }
        return factsFrom(pm, pi, label, null, null, InstallSource.ARCHIVO_APK, system = false, detailed = true)
    }

    /** Firmas de una app ya instalada, para compararlas con las de un APK. */
    fun installedCerts(context: Context, packageName: String): Set<String>? {
        val pm = context.packageManager
        val pi = packageInfo(pm, packageName, PackageManager.GET_SIGNING_CERTIFICATES) ?: return null
        return fingerprints(pi).toSet()
    }

    /** Todas las aplicaciones. Las del sistema se omiten salvo que se pidan, y no se analizan en detalle. */
    fun scanAll(context: Context, includeSystem: Boolean): List<AppEntry> {
        val pm = context.packageManager
        val result = mutableListOf<AppEntry>()
        for (basic in allPackages(pm)) {
            if (basic.packageName == context.packageName) continue
            val system = isSystem(basic)
            if (system && !includeSystem) continue
            val (installer, initiator) = installerOf(pm, basic.packageName)
            val source = InstallSourceClassifier.classify(installer, system)
            val label = labelOf(pm, basic)
            if (system) {
                val facts = factsFrom(pm, basic, label, installer, initiator, source, true, detailed = false)
                result += AppEntry(facts, RiskAssessment(RiskLevel.BAJO, 0, listOf(Indicator("Aplicación del sistema.", 0))))
                continue
            }
            val detailedInfo = packageInfo(pm, basic.packageName, FLAGS_DETAIL)
            val facts = if (detailedInfo != null) {
                factsFrom(pm, detailedInfo, label, installer, initiator, source, false, detailed = true)
            } else {
                factsFrom(pm, basic, label, installer, initiator, source, false, detailed = false)
            }
            result += AppEntry(facts, RiskAnalyzer.assess(facts))
        }
        return result
    }

    /** Aplicaciones de usuario instaladas después de [afterMillis]. Solo carga el nombre de esas. */
    fun userAppsInstalledAfter(context: Context, afterMillis: Long): List<InstalledApp> {
        val pm = context.packageManager
        val result = mutableListOf<InstalledApp>()
        for (pi in allPackages(pm)) {
            if (pi.packageName == context.packageName || isSystem(pi)) continue
            if (pi.firstInstallTime > afterMillis) {
                result += InstalledApp(pi.packageName, labelOf(pm, pi), pi.firstInstallTime)
            }
        }
        return result
    }

    /** Aplicaciones de usuario: paquete -> (última actualización, nombre). Para detectar cambios. */
    fun userAppsSnapshot(context: Context): Map<String, Pair<Long, String>> {
        val pm = context.packageManager
        val map = LinkedHashMap<String, Pair<Long, String>>()
        for (pi in allPackages(pm)) {
            if (pi.packageName == context.packageName || isSystem(pi)) continue
            map[pi.packageName] = pi.lastUpdateTime to labelOf(pm, pi)
        }
        return map
    }
}
