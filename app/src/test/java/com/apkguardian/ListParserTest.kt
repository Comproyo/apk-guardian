package com.apkguardian

import com.apkguardian.core.web.ListParser
import com.apkguardian.core.web.SafeDomains
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ListParserTest {
    @Test fun leeFormatosHostsYPlano() {
        val text = """
            # comentario
            127.0.0.1 localhost
            127.0.0.1	malo.example
            0.0.0.0 otro.example # nota
            plano.example
            *.comodin.example
            no valido
            1.2.3.4
            ||adblock.example^
        """.trimIndent()
        assertEquals(
            setOf("malo.example", "otro.example", "plano.example", "comodin.example"),
            ListParser.parse(text),
        )
    }

    @Test fun limpiaLoQueEscribeElUsuario() {
        assertEquals("www.malo.com", ListParser.cleanInput("https://WWW.Malo.com/ruta?x=1"))
        assertEquals("malo.com", ListParser.cleanInput("  *.malo.com. "))
        assertEquals("malo.com", ListParser.cleanInput("malo.com:8080/inicio"))
    }

    @Test fun validaDominios() {
        assertTrue(ListParser.isValidDomain("sitio-malo.com"))
        assertTrue(ListParser.isValidDomain("a.b.c.example"))
        assertFalse(ListParser.isValidDomain("localhost"))
        assertFalse(ListParser.isValidDomain("1.2.3.4"))
        assertFalse(ListParser.isValidDomain("-malo.com"))
        assertFalse(ListParser.isValidDomain("con espacio.com"))
    }

    @Test fun losServiciosEsencialesEstanProtegidos() {
        assertTrue("google.com" in SafeDomains.all)
        assertTrue("whatsapp.net" in SafeDomains.all)
    }
}
