package com.apkguardian

import com.apkguardian.core.web.DnsPacket
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayOutputStream

class DnsPacketTest {

    private fun query(name: String, id: Int = 0x1234, type: Int = 1): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(id shr 8); out.write(id and 0xFF)
        out.write(0x01); out.write(0x00)
        out.write(0); out.write(1)
        repeat(6) { out.write(0) }
        name.split(".").forEach { label ->
            out.write(label.length)
            out.write(label.toByteArray(Charsets.US_ASCII))
        }
        out.write(0)
        out.write(type shr 8); out.write(type and 0xFF)
        out.write(0); out.write(1)
        return out.toByteArray()
    }

    @Test fun leeLaPregunta() {
        val q = query("Example.COM")
        val question = DnsPacket.parseQuestion(q, q.size)
        assertNotNull(question)
        assertEquals("example.com", question!!.name)
        assertEquals(1, question.type)
        assertEquals(q.size, question.endOffset)
    }

    @Test fun rechazaPaquetesInvalidos() {
        assertNull(DnsPacket.parseQuestion(ByteArray(5), 5))
        val response = query("example.com")
        response[2] = 0x81.toByte()
        assertNull(DnsPacket.parseQuestion(response, response.size))
        val truncated = query("example.com").copyOf(16)
        assertNull(DnsPacket.parseQuestion(truncated, truncated.size))
    }

    @Test fun construyeLaRespuestaBloqueada() {
        val q = query("malo.com", id = 0xABCD, type = 28)
        val question = DnsPacket.parseQuestion(q, q.size)!!
        val response = DnsPacket.buildBlockedResponse(q, question)
        assertEquals(question.endOffset, response.size)
        assertEquals(0xAB.toByte(), response[0])
        assertEquals(0xCD.toByte(), response[1])
        val flags = ((response[2].toInt() and 0xFF) shl 8) or (response[3].toInt() and 0xFF)
        assertEquals(0x8000, flags and 0x8000)
        assertEquals(3, flags and 0x000F)
        assertEquals(1, response[5].toInt())
        assertEquals(0, response[7].toInt())
    }

    @Test fun ipUdpDaElMismoContenidoAlConstruirYLeer() {
        val payload = query("example.com")
        val src = byteArrayOf(10, 77, 0, 2)
        val dst = byteArrayOf(10, 77, 0, 1)
        val packet = DnsPacket.buildUdp(src, dst, 40000, 53, payload)
        assertEquals(28 + payload.size, packet.size)
        assertEquals(0, DnsPacket.checksum(packet, 0, 20))

        val parsed = DnsPacket.parseUdp(packet, packet.size)
        assertNotNull(parsed)
        assertArrayEquals(src, parsed!!.srcIp)
        assertArrayEquals(dst, parsed.dstIp)
        assertEquals(40000, parsed.srcPort)
        assertEquals(53, parsed.dstPort)
        assertArrayEquals(payload, parsed.payload)
    }

    @Test fun ignoraLoQueNoEsUdp() {
        val packet = DnsPacket.buildUdp(byteArrayOf(1, 1, 1, 1), byteArrayOf(2, 2, 2, 2), 1, 2, ByteArray(4))
        packet[9] = 6
        assertNull(DnsPacket.parseUdp(packet, packet.size))
    }
}
