package com.apkguardian.core.apps

data class InstalledApp(val packageName: String, val label: String, val firstInstall: Long)

/** Qué aplicaciones esperan la aprobación del propietario. Lógica pura. */
object ApprovalLogic {
    /**
     * Pendientes: instaladas después del punto de partida, que no están permitidas ni revisadas.
     * Las más recientes primero.
     */
    fun pending(
        installed: List<InstalledApp>,
        allowed: Set<String>,
        reviewed: Set<String>,
        baselineMillis: Long,
    ): List<InstalledApp> = installed
        .filter { it.firstInstall > baselineMillis && it.packageName !in allowed && it.packageName !in reviewed }
        .sortedByDescending { it.firstInstall }
}
