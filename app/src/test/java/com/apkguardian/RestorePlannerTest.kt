package com.apkguardian

import com.apkguardian.core.web.RestoreDecision
import com.apkguardian.core.web.RestorePlanner
import org.junit.Assert.assertEquals
import org.junit.Test

class RestorePlannerTest {
    @Test fun siYaEstaActivaNoHaceNada() {
        assertEquals(RestoreDecision.YA_ACTIVA, RestorePlanner.decide(wantsOn = true, running = true, vpnPrepared = true))
        assertEquals(RestoreDecision.YA_ACTIVA, RestorePlanner.decide(wantsOn = false, running = true, vpnPrepared = false))
    }

    @Test fun siNoLaPidioElUsuarioNoLaEnciende() {
        assertEquals(RestoreDecision.NO_PEDIDA, RestorePlanner.decide(wantsOn = false, running = false, vpnPrepared = true))
    }

    @Test fun sinPermisoDeVpnLoDice() {
        assertEquals(RestoreDecision.FALTA_PERMISO, RestorePlanner.decide(wantsOn = true, running = false, vpnPrepared = false))
    }

    @Test fun conTodoEnOrdenIntentaReactivar() {
        assertEquals(RestoreDecision.INTENTAR, RestorePlanner.decide(wantsOn = true, running = false, vpnPrepared = true))
    }
}
