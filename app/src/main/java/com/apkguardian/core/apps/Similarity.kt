package com.apkguardian.core.apps

import java.text.Normalizer

data class KnownRef(val name: String, val packageName: String)

object KnownApps {
    /** Apps muy usadas que suelen imitarse. Solo se comparan nombres, nunca se bloquea nada. */
    val all: List<KnownRef> = listOf(
        KnownRef("WhatsApp", "com.whatsapp"),
        KnownRef("Instagram", "com.instagram.android"),
        KnownRef("Facebook", "com.facebook.katana"),
        KnownRef("Messenger", "com.facebook.orca"),
        KnownRef("TikTok", "com.zhiliaoapp.musically"),
        KnownRef("Telegram", "org.telegram.messenger"),
        KnownRef("Chrome", "com.android.chrome"),
        KnownRef("Firefox", "org.mozilla.firefox"),
        KnownRef("YouTube", "com.google.android.youtube"),
        KnownRef("Gmail", "com.google.android.gm"),
        KnownRef("Play Store", "com.android.vending"),
        KnownRef("Snapchat", "com.snapchat.android"),
        KnownRef("Discord", "com.discord"),
        KnownRef("Spotify", "com.spotify.music"),
        KnownRef("Netflix", "com.netflix.mediaclient"),
        KnownRef("Roblox", "com.roblox.client"),
        KnownRef("Minecraft", "com.mojang.minecraftpe"),
        KnownRef("Free Fire", "com.dts.freefireth"),
        KnownRef("PayPal", "com.paypal.android.p2pmobile"),
        KnownRef("Yape", "com.bcp.innovacxion.yapeapp"),
        KnownRef("Zoom", "us.zoom.videomeetings"),
        KnownRef("Uber", "com.ubercab"),
    )
}

object Similarity {

    fun normalize(text: String): String =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD).filter { it.isLetterOrDigit() }

    fun distance(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(curr[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
            }
            val tmp = prev; prev = curr; curr = tmp
        }
        return prev[b.length]
    }

    /** Mismo nombre o casi igual (una o dos letras de diferencia). */
    fun isLookalike(name: String, reference: String): Boolean {
        val a = normalize(name)
        val b = normalize(reference)
        if (b.length < 5 || a.isEmpty()) return false
        val limit = if (b.length >= 8) 2 else 1
        return distance(a, b) <= limit
    }

    /** El nombre contiene el de otra app más un añadido (por ejemplo "WhatsApp Plus"). */
    fun includesName(name: String, reference: String): Boolean {
        val a = normalize(name)
        val b = normalize(reference)
        return b.length >= 6 && a.length > b.length && a.contains(b)
    }

    private fun sameVendor(a: String, b: String): Boolean =
        a.split(".").take(2) == b.split(".").take(2)

    /** Indicador de posible suplantación, o null. Es un indicio, no una prueba. */
    fun findImpersonation(label: String, packageName: String, refs: List<KnownRef>): Indicator? {
        for (ref in refs) {
            if (ref.packageName == packageName || sameVendor(ref.packageName, packageName)) continue
            if (isLookalike(label, ref.name)) {
                return Indicator("Su nombre se parece a «${ref.name}», pero no es la misma aplicación.", 4)
            }
        }
        for (ref in refs) {
            if (ref.packageName == packageName || sameVendor(ref.packageName, packageName)) continue
            if (includesName(label, ref.name)) {
                return Indicator("Su nombre incluye «${ref.name}», pero su identificador no corresponde.", 2)
            }
        }
        return null
    }
}
