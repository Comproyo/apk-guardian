package com.apkguardian.core.security

/** Decide cuándo volver a pedir el PIN. Lógica pura para poder probarla. */
object LockPolicy {
    const val NEVER_LEFT = 0L

    /**
     * [leftAtMillis]: cuándo salió la app de primer plano (NEVER_LEFT si no ha salido).
     * Con [timeoutMillis] = 0 se vuelve a pedir siempre que se salga de la app.
     */
    fun shouldLock(leftAtMillis: Long, nowMillis: Long, timeoutMillis: Long): Boolean =
        leftAtMillis != NEVER_LEFT && nowMillis - leftAtMillis >= timeoutMillis
}
