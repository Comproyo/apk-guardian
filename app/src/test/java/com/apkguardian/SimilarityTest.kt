package com.apkguardian

import com.apkguardian.core.apps.KnownApps
import com.apkguardian.core.apps.Similarity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SimilarityTest {
    @Test fun distanciaDeLevenshtein() {
        assertEquals(3, Similarity.distance("kitten", "sitting"))
        assertEquals(0, Similarity.distance("abc", "abc"))
    }

    @Test fun normalizaAcentosYSimbolos() {
        assertEquals("whatsapp", Similarity.normalize("WhatsApp!"))
        assertEquals("camara", Similarity.normalize("Cámara"))
    }

    @Test fun detectaNombresParecidos() {
        assertTrue(Similarity.isLookalike("WhatsAp", "WhatsApp"))
        assertTrue(Similarity.isLookalike("Whats App", "WhatsApp"))
        assertFalse(Similarity.isLookalike("Calculadora", "WhatsApp"))
    }

    @Test fun detectaNombresQueIncluyenOtraApp() {
        assertTrue(Similarity.includesName("WhatsApp Plus", "WhatsApp"))
        assertFalse(Similarity.includesName("WhatsApp", "WhatsApp"))
    }

    @Test fun noMarcaALaAppOriginalNiAsuMismoFabricante() {
        assertNull(Similarity.findImpersonation("WhatsApp", "com.whatsapp", KnownApps.all))
        assertNull(Similarity.findImpersonation("Facebook Lite", "com.facebook.lite", KnownApps.all))
    }

    @Test fun marcaUnaSuplantacion() {
        assertNotNull(Similarity.findImpersonation("WhatsApp", "com.falso.chat", KnownApps.all))
    }
}
