package com.apkguardian.core.web

import android.app.PendingIntent
import android.content.Intent
import android.net.ConnectivityManager
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import com.apkguardian.MainActivity
import com.apkguardian.core.events.Importance
import com.apkguardian.core.events.SecurityEvent
import com.apkguardian.core.events.SecurityEventLog
import com.apkguardian.core.events.SecurityEventType
import com.apkguardian.core.realtime.RealtimeWatcher
import com.apkguardian.core.schedule.PauseLogic
import com.apkguardian.core.schedule.Schedule
import com.apkguardian.features.parental.ChildModeStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.DatagramPacket
import java.time.LocalDateTime
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Filtrado DNS local. Solo las consultas DNS pasan por el túnel (la ruta cubre únicamente la dirección
 * del servidor DNS falso), así el resto del tráfico no se toca y casi no gasta batería.
 * No lee ni descifra HTTPS ni instala certificados.
 */
class WebProtectionService : VpnService() {

    companion object {
        const val ACTION_RELOAD = "com.apkguardian.web.RELOAD"
        private const val FAKE_DNS = "10.77.0.1"
        private const val VPN_ADDRESS = "10.77.0.2"
        private const val FALLBACK_DNS = "9.9.9.9"
        private const val MAX_LOGGED_DOMAINS = 30
    }

    private var tunnel: ParcelFileDescriptor? = null
    private var worker: Thread? = null
    private var executor: ExecutorService? = null
    private val outputLock = Any()
    private val logScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val loggedDomains: MutableSet<String> = ConcurrentHashMap.newKeySet()

    @Volatile private var running = false
    @Volatile private var filter = DomainFilter(emptySet(), emptySet())
    @Volatile private var pauseUntil = 0L
    @Volatile private var pauseSchedules: List<Schedule> = emptyList()
    @Volatile private var pauseAllow = DomainFilter(emptySet(), emptySet())

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_RELOAD) {
            if (running) Thread { filter = loadFilter(); loadPause() }.start()
            return START_STICKY
        }
        if (!running) {
            running = true
            RealtimeWatcher.start(applicationContext, "vpn")
            executor = Executors.newFixedThreadPool(4)
            worker = Thread({ runLoop() }, "apkguardian-dns").also { it.start() }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        shutdown()
        super.onDestroy()
    }

    /** Otra app de VPN tomó el control. */
    override fun onRevoke() {
        shutdown()
        super.onRevoke()
    }

    private fun shutdown() {
        running = false
        WebProtectionState.setRunning(false)
        WebProtectionState.setAlwaysOn(false)
        RealtimeWatcher.stop(applicationContext, "vpn")
        try { tunnel?.close() } catch (e: IOException) { }
        tunnel = null
        executor?.shutdownNow()
        executor = null
    }

    /** Pausa manual, dominios permitidos en la pausa y horarios con pausa de internet. */
    private fun loadPause() {
        val web = WebProtectionStore(applicationContext)
        val child = ChildModeStore(applicationContext)
        runBlocking {
            pauseUntil = web.pauseUntil.first()
            pauseAllow = DomainFilter(emptySet(), web.pauseAllowed.first())
            pauseSchedules = child.schedules.first().filter { it.enabled && it.pauseInternet }
        }
    }

    private fun isPaused(): Boolean {
        val now = LocalDateTime.now()
        return PauseLogic.isPaused(
            System.currentTimeMillis(), pauseUntil, pauseSchedules, now.dayOfWeek.value, now.hour * 60 + now.minute,
        )
    }

    private fun loadFilter(): DomainFilter {
        val snapshot = runBlocking { WebProtectionStore(applicationContext).snapshot() }
        val listed = BlocklistManager.loadDomains(applicationContext, snapshot.enabledSources)
        return DomainFilter(blocked = snapshot.userBlocked + listed, allowed = snapshot.userAllowed)
    }

    /** DNS de la red actual, leído antes de crear la VPN. Si no hay, se usa Quad9. */
    private fun findUpstream(): InetAddress {
        try {
            val manager = getSystemService(ConnectivityManager::class.java)
            val properties = manager?.getLinkProperties(manager.activeNetwork)
            val found = properties?.dnsServers?.firstOrNull { it is Inet4Address && it.hostAddress != FAKE_DNS }
            if (found != null) return found
        } catch (e: Exception) {
            // Se usa el DNS de respaldo.
        }
        return InetAddress.getByName(FALLBACK_DNS)
    }

    private fun establish(): ParcelFileDescriptor? {
        val builder = Builder()
            .setSession("APK Guardian: protección web")
            .addAddress(VPN_ADDRESS, 32)
            .addDnsServer(FAKE_DNS)
            .addRoute(FAKE_DNS, 32)
            .setMtu(1500)
            .setBlocking(true)
        try {
            builder.addDisallowedApplication(packageName)
        } catch (e: Exception) {
            // La app puede seguir dentro de la VPN sin problema.
        }
        if (Build.VERSION.SDK_INT >= 29) builder.setMetered(false)
        builder.setConfigureIntent(
            PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        )
        return builder.establish()
    }

    private fun runLoop() {
        try {
            val upstream = findUpstream()
            filter = loadFilter()
            loadPause()
            val descriptor = establish()
            if (descriptor == null) {
                shutdown()
                stopSelf()
                return
            }
            tunnel = descriptor
            WebProtectionState.setRunning(true)
            WebProtectionState.setAlwaysOn(isAlwaysOn)

            val input = FileInputStream(descriptor.fileDescriptor)
            val output = FileOutputStream(descriptor.fileDescriptor)
            val buffer = ByteArray(32767)
            while (running) {
                val length = input.read(buffer)
                if (length < 0) break
                if (length == 0) continue
                handlePacket(buffer.copyOf(length), upstream, output)
            }
        } catch (e: IOException) {
            // El túnel se cerró: es la forma normal de detenerse.
        } catch (e: Exception) {
            // Cualquier otro fallo detiene la protección sin dejar el teléfono sin DNS.
        } finally {
            shutdown()
        }
    }

    private fun handlePacket(packet: ByteArray, upstream: InetAddress, output: FileOutputStream) {
        val udp = DnsPacket.parseUdp(packet, packet.size) ?: return
        if (udp.dstPort != 53) return
        val question = DnsPacket.parseQuestion(udp.payload, udp.payload.size)

        // Con internet en pausa, todo se bloquea salvo los dominios permitidos para la pausa.
        if (question != null && isPaused() && !pauseAllow.inAllowed(question.name)) {
            reply(udp, DnsPacket.buildBlockedResponse(udp.payload, question), output)
            return
        }

        if (question != null && filter.isBlocked(question.name)) {
            WebProtectionState.recordBlocked(question.name)
            logBlocked(question.name)
            reply(udp, DnsPacket.buildBlockedResponse(udp.payload, question), output)
            return
        }
        try {
            executor?.execute {
                val response = forward(udp.payload, upstream)
                if (response != null) reply(udp, response, output)
            }
        } catch (e: Exception) {
            // La protección se está deteniendo.
        }
    }

    private fun reply(udp: DnsPacket.UdpPacket, dnsPayload: ByteArray, output: FileOutputStream) {
        val packet = DnsPacket.buildUdp(udp.dstIp, udp.srcIp, udp.dstPort, udp.srcPort, dnsPayload)
        try {
            synchronized(outputLock) { output.write(packet) }
        } catch (e: IOException) {
            // Túnel cerrado.
        }
    }

    private fun forward(payload: ByteArray, upstream: InetAddress): ByteArray? = try {
        DatagramSocket().use { socket ->
            protect(socket)
            socket.soTimeout = 4000
            socket.connect(InetSocketAddress(upstream, 53))
            socket.send(DatagramPacket(payload, payload.size))
            val buffer = ByteArray(4096)
            val response = DatagramPacket(buffer, buffer.size)
            socket.receive(response)
            buffer.copyOf(response.length)
        }
    } catch (e: Exception) {
        null
    }

    /** Se registra cada dominio bloqueado una sola vez por sesión (máximo 30) para no llenar el historial. */
    private fun logBlocked(domain: String) {
        if (loggedDomains.size >= MAX_LOGGED_DOMAINS || !loggedDomains.add(domain)) return
        logScope.launch {
            SecurityEventLog(applicationContext).append(
                listOf(
                    SecurityEvent(
                        System.currentTimeMillis(), SecurityEventType.SITIO_BLOQUEADO, "", "",
                        "Dominio bloqueado: $domain", Importance.ATENCION, false,
                    )
                )
            )
        }
    }
}
