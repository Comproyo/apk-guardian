package com.apkguardian.core.web

/** Lectura y construcción de paquetes IPv4/UDP y consultas DNS. Sin dependencias de Android. */
object DnsPacket {

    class Question(val name: String, val type: Int, val endOffset: Int)

    class UdpPacket(
        val srcIp: ByteArray,
        val dstIp: ByteArray,
        val srcPort: Int,
        val dstPort: Int,
        val payload: ByteArray,
    )

    private fun u16(data: ByteArray, offset: Int): Int =
        ((data[offset].toInt() and 0xFF) shl 8) or (data[offset + 1].toInt() and 0xFF)

    private fun put16(data: ByteArray, offset: Int, value: Int) {
        data[offset] = (value shr 8).toByte()
        data[offset + 1] = value.toByte()
    }

    /** Primera pregunta de una consulta DNS, o null si no es una consulta válida. */
    fun parseQuestion(dns: ByteArray, length: Int): Question? {
        if (length < 12 || length > dns.size) return null
        if ((u16(dns, 2) and 0x8000) != 0) return null
        if (u16(dns, 4) < 1) return null
        var pos = 12
        val name = StringBuilder()
        while (true) {
            if (pos >= length) return null
            val labelLength = dns[pos].toInt() and 0xFF
            if (labelLength == 0) {
                pos += 1
                break
            }
            if ((labelLength and 0xC0) != 0) return null
            if (pos + 1 + labelLength > length) return null
            if (name.isNotEmpty()) name.append('.')
            name.append(String(dns, pos + 1, labelLength, Charsets.US_ASCII))
            pos += 1 + labelLength
        }
        if (pos + 4 > length) return null
        return Question(name.toString().lowercase(), u16(dns, pos), pos + 4)
    }

    /** Respuesta «el dominio no existe» (NXDOMAIN) a la consulta recibida. */
    fun buildBlockedResponse(query: ByteArray, question: Question): ByteArray {
        val out = query.copyOf(question.endOffset)
        val recursionDesired = u16(query, 2) and 0x0100
        put16(out, 2, 0x8000 or recursionDesired or 0x0080 or 3)
        put16(out, 4, 1)
        put16(out, 6, 0)
        put16(out, 8, 0)
        put16(out, 10, 0)
        return out
    }

    fun parseUdp(packet: ByteArray, length: Int): UdpPacket? {
        if (length < 28 || length > packet.size) return null
        if (((packet[0].toInt() and 0xF0) shr 4) != 4) return null
        val headerLength = (packet[0].toInt() and 0x0F) * 4
        if (headerLength < 20 || length < headerLength + 8) return null
        if ((packet[9].toInt() and 0xFF) != 17) return null
        val end = minOf(u16(packet, 2), length)
        val udpLength = u16(packet, headerLength + 4)
        val payloadEnd = minOf(headerLength + udpLength, end)
        if (payloadEnd < headerLength + 8) return null
        return UdpPacket(
            srcIp = packet.copyOfRange(12, 16),
            dstIp = packet.copyOfRange(16, 20),
            srcPort = u16(packet, headerLength),
            dstPort = u16(packet, headerLength + 2),
            payload = packet.copyOfRange(headerLength + 8, payloadEnd),
        )
    }

    fun buildUdp(srcIp: ByteArray, dstIp: ByteArray, srcPort: Int, dstPort: Int, payload: ByteArray): ByteArray {
        val total = 28 + payload.size
        val out = ByteArray(total)
        out[0] = 0x45
        put16(out, 2, total)
        put16(out, 6, 0x4000)
        out[8] = 64
        out[9] = 17
        System.arraycopy(srcIp, 0, out, 12, 4)
        System.arraycopy(dstIp, 0, out, 16, 4)
        put16(out, 10, checksum(out, 0, 20))
        put16(out, 20, srcPort)
        put16(out, 22, dstPort)
        put16(out, 24, 8 + payload.size)
        // El checksum UDP puede ser 0 en IPv4.
        System.arraycopy(payload, 0, out, 28, payload.size)
        return out
    }

    fun checksum(data: ByteArray, offset: Int, length: Int): Int {
        var sum = 0L
        var i = offset
        while (i + 1 < offset + length) {
            sum += ((data[i].toInt() and 0xFF) shl 8) or (data[i + 1].toInt() and 0xFF)
            i += 2
        }
        if (length % 2 == 1) sum += (data[offset + length - 1].toInt() and 0xFF) shl 8
        while ((sum shr 16) != 0L) sum = (sum and 0xFFFF) + (sum shr 16)
        return sum.inv().toInt() and 0xFFFF
    }
}
