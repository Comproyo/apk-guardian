package com.apkguardian

import com.apkguardian.core.security.LockPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LockPolicyTest {
    @Test fun sinSalirNuncaBloquea() {
        assertFalse(LockPolicy.shouldLock(LockPolicy.NEVER_LEFT, 1_000_000L, 30_000L))
        assertFalse(LockPolicy.shouldLock(LockPolicy.NEVER_LEFT, 1_000_000L, 0L))
    }

    @Test fun dentroDelTiempoNoBloquea() {
        assertFalse(LockPolicy.shouldLock(1_000L, 20_000L, 30_000L))
    }

    @Test fun pasadoElTiempoBloquea() {
        assertTrue(LockPolicy.shouldLock(1_000L, 31_000L, 30_000L))
    }

    @Test fun enElLimiteExactoBloquea() {
        assertTrue(LockPolicy.shouldLock(1_000L, 31_000L, 30_000L))
        assertTrue(LockPolicy.shouldLock(5_000L, 35_000L, 30_000L))
    }

    @Test fun alInstanteBloqueaSiempreQueSeSalga() {
        assertTrue(LockPolicy.shouldLock(1_000L, 1_000L, 0L))
        assertTrue(LockPolicy.shouldLock(1_000L, 1_001L, 0L))
    }
}
