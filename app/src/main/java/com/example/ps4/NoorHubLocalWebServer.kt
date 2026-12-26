package com.example.ps4

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.util.concurrent.atomic.AtomicInteger

data class NoorHubWebServerState(
    val running: Boolean = false,
    val lanVisible: Boolean = false,
    val port: Int = 8090,
    val lanIp: String? = null,
    val hitCount: Int = 0,
    val error: String? = null
) {
    val localUrl: String get() = "http://127.0.0.1:$port/index.html"
    val localShortUrl: String get() = "http://127.0.0.1:$port/"
    val lanUrl: String? get() = lanIp?.let { "http://$it:$port/index.html" }
    val lanShortUrl: String? get() = lanIp?.let { "http://$it:$port/" }
}

/**
 * Zero-dependency local HTTP/1.1 static server for the bundled NoorHub Web v0.1.4 assets
 * (`app/src/main/assets/noorhub-web/`).
 *
 * Security guarantees:
 * - Strictly serves an explicit allow-list of static web files (no path traversal, no file system access).
 * - Defaults to loopback-only (127.0.0.1) unless the user explicitly enables Wi-Fi LAN sharing for PS4.
 * - Zero passwords, zero telemetry, zero outbound requests.
 */
object NoorHubLocalWebServer {
    private const val ASSET_DIR = "noorhub-web"
    private val CANDIDATE_PORTS = listOf(8090, 8091, 8092, 8093, 8094, 8095)

    private val ALLOWED_FILES = mapOf(
        "index.html" to "text/html; charset=utf-8",
        "styles.css" to "text/css; charset=utf-8",
        "app.js" to "application/javascript; charset=utf-8",
        "qr.js" to "application/javascript; charset=utf-8",
        "sha256.js" to "application/javascript; charset=utf-8"
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(NoorHubWebServerState())
    val state: StateFlow<NoorHubWebServerState> = _state.asStateFlow()

    @Volatile
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private val hits = AtomicInteger(0)

    @Synchronized
    fun start(context: Context, lanVisible: Boolean): NoorHubWebServerState {
        val current = _state.value
        if (current.running && current.lanVisible == lanVisible && serverSocket?.isClosed == false) {
            return current
        }
        stopInternal()

        val appCtx = context.applicationContext
        val bindAddress = if (lanVisible) {
            InetAddress.getByName("0.0.0.0")
        } else {
            InetAddress.getByName("127.0.0.1")
        }

        var chosenSocket: ServerSocket? = null
        var chosenPort = CANDIDATE_PORTS.first()
        var lastError: String? = null

        for (port in CANDIDATE_PORTS) {
            try {
                chosenSocket = ServerSocket(port, 16, bindAddress).apply {
                    reuseAddress = true
                }
                chosenPort = port
                break
            } catch (e: Exception) {
                lastError = e.message
            }
        }

        if (chosenSocket == null) {
            val failed = NoorHubWebServerState(
                running = false,
                lanVisible = false,
                error = "تعذّر فتح منفذ محلي (8090–8095): ${lastError ?: "مستخدم"}"
            )
            _state.value = failed
            return failed
        }

        serverSocket = chosenSocket
        hits.set(0)
        val lanIp = if (lanVisible) findPhoneLanIpv4() else null
        val activeState = NoorHubWebServerState(
            running = true,
            lanVisible = lanVisible,
            port = chosenPort,
            lanIp = lanIp,
            hitCount = 0,
            error = if (lanVisible && lanIp == null) "لم يُكتشف اتصال Wi-Fi محلي — تأكد من الشبكة." else null
        )
        _state.value = activeState

        acceptJob = scope.launch {
            val socketRef = chosenSocket
            while (isActive && !socketRef.isClosed) {
                val client = try {
                    socketRef.accept()
                } catch (_: Exception) {
                    break
                }
                launch(Dispatchers.IO) {
                    handleClient(appCtx, client)
                }
            }
        }
        return activeState
    }

    @Synchronized
    fun stop() {
        stopInternal()
        _state.value = NoorHubWebServerState()
    }

    private fun stopInternal() {
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private fun handleClient(appContext: Context, client: Socket) {
        client.use { sock ->
            sock.soTimeout = 5000
            val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
            val requestLine = reader.readLine() ?: return
            // Drain headers up to blank line
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isEmpty()) break
            }

            val parts = requestLine.split(' ')
            if (parts.size < 2) {
                writeResponse(sock, "400 Bad Request", "text/plain; charset=utf-8", "Bad Request".toByteArray(), false)
                return
            }
            val method = parts[0].uppercase()
            val isHead = method == "HEAD"
            if (method != "GET" && !isHead) {
                writeResponse(sock, "405 Method Not Allowed", "text/plain; charset=utf-8", "GET/HEAD only".toByteArray(), isHead)
                return
            }

            val rawTarget = parts[1].substringBefore('?').substringBefore('#')
            val decoded = runCatching { URLDecoder.decode(rawTarget, "UTF-8") }.getOrDefault(rawTarget)
            val cleanName = decoded.trimStart('/').ifEmpty { "index.html" }

            if (cleanName == "favicon.ico") {
                writeEmpty(sock, "204 No Content")
                return
            }

            if (cleanName.contains("..") || cleanName.contains('/') || cleanName.contains('\\')) {
                writeResponse(sock, "403 Forbidden", "text/plain; charset=utf-8", "Forbidden".toByteArray(), isHead)
                return
            }

            val mime = ALLOWED_FILES[cleanName]
            if (mime == null) {
                writeResponse(sock, "404 Not Found", "text/plain; charset=utf-8", "Not Found".toByteArray(), isHead)
                return
            }

            val bytes = runCatching {
                BufferedInputStream(appContext.assets.open("$ASSET_DIR/$cleanName")).use { it.readBytes() }
            }.getOrNull()

            if (bytes == null) {
                writeResponse(sock, "404 Not Found", "text/plain; charset=utf-8", "Asset Missing".toByteArray(), isHead)
                return
            }

            if (cleanName == "index.html") {
                val count = hits.incrementAndGet()
                _state.value = _state.value.copy(hitCount = count)
            }

            writeResponse(sock, "200 OK", mime, bytes, isHead)
        }
    }

    private fun writeEmpty(sock: Socket, status: String) {
        val headers = buildString {
            append("HTTP/1.1 ").append(status).append("\r\n")
            append("Connection: close\r\n")
            append("X-Content-Type-Options: nosniff\r\n\r\n")
        }
        val out = sock.getOutputStream()
        out.write(headers.toByteArray(Charsets.US_ASCII))
        out.flush()
    }

    private fun writeResponse(
        sock: Socket,
        status: String,
        contentType: String,
        body: ByteArray,
        headOnly: Boolean
    ) {
        val headers = buildString {
            append("HTTP/1.1 ").append(status).append("\r\n")
            append("Content-Type: ").append(contentType).append("\r\n")
            append("Content-Length: ").append(body.size).append("\r\n")
            append("Cache-Control: no-store\r\n")
            append("X-Content-Type-Options: nosniff\r\n")
            append("Connection: close\r\n\r\n")
        }
        val out = sock.getOutputStream()
        out.write(headers.toByteArray(Charsets.US_ASCII))
        if (!headOnly) {
            out.write(body)
        }
        out.flush()
    }

    fun findPhoneLanIpv4(): String? = runCatching {
        val ifaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching null
        for (iface in ifaces) {
            if (!iface.isUp || iface.isLoopback) continue
            for (addr in iface.inetAddresses) {
                if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                    return@runCatching addr.hostAddress
                }
            }
        }
        null
    }.getOrNull()
}
