package com.apkguardian.core.web

/**
 * Decide si un dominio se bloquea. La lista blanca del usuario siempre gana.
 * Un dominio bloqueado también bloquea sus subdominios (malo.com bloquea www.malo.com, no nomalo.com).
 */
class DomainFilter(private val blocked: Set<String>, private val allowed: Set<String>) {

    fun isBlocked(domain: String): Boolean {
        val name = normalize(domain)
        if (name.isEmpty()) return false
        if (matches(allowed, name)) return false
        return matches(blocked, name)
    }

    /** ¿Está el dominio (o uno de sus padres) en la lista permitida? Se usa en la pausa de internet. */
    fun inAllowed(domain: String): Boolean {
        val name = normalize(domain)
        return name.isNotEmpty() && matches(allowed, name)
    }

    private fun matches(set: Set<String>, domain: String): Boolean {
        if (set.isEmpty()) return false
        var current = domain
        while (true) {
            if (current in set) return true
            val dot = current.indexOf('.')
            if (dot < 0) return false
            current = current.substring(dot + 1)
        }
    }

    companion object {
        fun normalize(raw: String): String = raw.trim().lowercase().trimEnd('.')
    }
}
