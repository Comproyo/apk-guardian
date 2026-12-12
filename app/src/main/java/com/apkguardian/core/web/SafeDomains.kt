package com.apkguardian.core.web

/**
 * Servicios esenciales. Si una lista descargada los incluyera por error, se quitan para no dejar al teléfono
 * sin internet. Solo afecta a las listas descargadas: lo que el usuario bloquee a mano se respeta.
 */
object SafeDomains {
    val all: Set<String> = setOf(
        "google.com", "www.google.com", "drive.google.com", "docs.google.com", "play.google.com",
        "googleapis.com", "storage.googleapis.com", "firebasestorage.googleapis.com",
        "gstatic.com", "googleusercontent.com", "android.com", "gmail.com",
        "github.com", "githubusercontent.com", "raw.githubusercontent.com", "objects.githubusercontent.com",
        "discord.com", "discordapp.com", "cdn.discordapp.com",
        "whatsapp.com", "whatsapp.net", "facebook.com", "fbcdn.net", "instagram.com",
        "microsoft.com", "live.com", "office.com", "windowsupdate.com",
        "apple.com", "icloud.com",
        "amazon.com", "amazonaws.com", "cloudfront.net", "akamaihd.net", "akamai.net",
        "dropbox.com", "cloudflare.com", "youtube.com", "googlevideo.com", "ytimg.com",
        "samsung.com", "samsungapps.com", "xiaomi.com", "mi.com",
    )
}
