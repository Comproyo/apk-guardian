package com.apkguardian

import com.apkguardian.core.web.DomainFilter
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainFilterTest {
    @Test fun bloqueaDominioYSubdominios() {
        val filter = DomainFilter(blocked = setOf("malo.com"), allowed = emptySet())
        assertTrue(filter.isBlocked("malo.com"))
        assertTrue(filter.isBlocked("www.malo.com"))
        assertTrue(filter.isBlocked("a.b.malo.com"))
    }

    @Test fun noBloqueaDominiosParecidos() {
        val filter = DomainFilter(blocked = setOf("malo.com"), allowed = emptySet())
        assertFalse(filter.isBlocked("nomalo.com"))
        assertFalse(filter.isBlocked("malo.com.otro.net"))
        assertFalse(filter.isBlocked("com"))
    }

    @Test fun laListaBlancaSiempreGana() {
        val filter = DomainFilter(blocked = setOf("malo.com"), allowed = setOf("www.malo.com"))
        assertTrue(filter.isBlocked("malo.com"))
        assertFalse(filter.isBlocked("www.malo.com"))
        assertFalse(filter.isBlocked("api.www.malo.com"))
    }

    @Test fun ignoraMayusculasYPuntoFinal() {
        val filter = DomainFilter(blocked = setOf("malo.com"), allowed = emptySet())
        assertTrue(filter.isBlocked("MALO.com."))
    }

    @Test fun conListasVaciasNoBloqueaNada() {
        val filter = DomainFilter(emptySet(), emptySet())
        assertFalse(filter.isBlocked("cualquier.com"))
        assertFalse(filter.isBlocked(""))
    }
}
