package com.apkguardian.core.web

/** Lee listas de dominios en formato «hosts» o «un dominio por línea». */
object ListParser {
    private val domainRegex =
        Regex("^[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?(\\.[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?)+$")
    private val ipv4Regex = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")
    private val hostIps = setOf("0.0.0.0", "127.0.0.1", "::1", "::", "0")
    private val spaces = Regex("\\s+")

    fun isValidDomain(domain: String): Boolean =
        domain.length <= 253 && !ipv4Regex.matches(domain) && domainRegex.matches(domain)

    /** Limpia lo que el usuario escribe o pega: quita https://, rutas, puertos y «*.». */
    fun cleanInput(raw: String): String {
        var text = raw.trim().lowercase()
        text = text.removePrefix("https://").removePrefix("http://")
        text = text.substringBefore('/').substringBefore('?').substringBefore('#')
        text = text.substringAfter('@')
        text = text.substringBefore(':')
        text = text.removePrefix("*.")
        return text.trimEnd('.')
    }

    fun parse(text: String, maxEntries: Int = 600_000): Set<String> {
        val result = HashSet<String>()
        for (raw in text.lineSequence()) {
            val line = raw.substringBefore('#').trim()
            if (line.isEmpty()) continue
            val parts = line.split(spaces)
            val candidate = when {
                parts.size >= 2 && parts[0] in hostIps -> parts[1]
                parts.size == 1 -> parts[0]
                else -> continue
            }
            val domain = cleanInput(candidate)
            if (domain == "localhost" || !isValidDomain(domain)) continue
            result.add(domain)
            if (result.size >= maxEntries) break
        }
        return result
    }
}
