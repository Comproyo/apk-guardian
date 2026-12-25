package com.apkguardian.core.web

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** Estado en vivo de la protección web (solo mientras el proceso está activo). */
object WebProtectionState {
    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running

    private val _blockedCount = MutableStateFlow(0)
    val blockedCount: StateFlow<Int> = _blockedCount

    private val _recent = MutableStateFlow<List<String>>(emptyList())
    val recent: StateFlow<List<String>> = _recent

    private val _alwaysOn = MutableStateFlow(false)

    /** true si Android la mantiene como «VPN siempre activada» (se lee al encenderse). */
    val alwaysOn: StateFlow<Boolean> = _alwaysOn

    fun setRunning(value: Boolean) {
        _running.value = value
    }

    fun setAlwaysOn(value: Boolean) {
        _alwaysOn.value = value
    }

    fun recordBlocked(domain: String) {
        _blockedCount.update { it + 1 }
        _recent.update { current -> (listOf(domain) + current.filter { it != domain }).take(15) }
    }

    fun resetStats() {
        _blockedCount.value = 0
        _recent.value = emptyList()
    }
}
