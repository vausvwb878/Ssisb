package com.example.cfproxytunnel.vpn

import android.net.VpnService
import com.example.cfproxytunnel.config.PortValidator
import com.example.cfproxytunnel.config.ProxyMethod
import com.example.cfproxytunnel.config.TunnelConfigModel
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

interface ProxyStream {
    fun read(buffer: ByteArray, offset: Int, length: Int): Int
    fun write(data: ByteArray, offset: Int, length: Int)
    fun close()
}

class RawSocketProxyStream(
    private val socket: Socket,
    private val input: InputStream,
    private val output: OutputStream,
) : ProxyStream {
    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        return input.read(buffer, offset, length)
    }

    override fun write(data: ByteArray, offset: Int, length: Int) {
        output.write(data, offset, length)
        output.flush()
    }

    override fun close() {
        runCatching { socket.close() }
    }
}

/**
 * RFC 6455 compliant WebSocket binary frame stream for Workers WS/WSS, CDN WS,
 * Cloudflare Tunnel, and Custom WS/WSS Proxy adapters.
 */
class WebSocketProxyStream(
    private val socket: Socket,
    private val input: InputStream,
    private val output: OutputStream,
) : ProxyStream {
    private val rng = SecureRandom()
    private val writeLock = Any()
    private var pendingPayload = ByteArray(0)
    private var pendingOffset = 0

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (pendingOffset < pendingPayload.size) {
            val copyLen = minOf(length, pendingPayload.size - pendingOffset)
            System.arraycopy(pendingPayload, pendingOffset, buffer, offset, copyLen)
            pendingOffset += copyLen
            return copyLen
        }

        while (true) {
            val b0 = input.read()
            if (b0 == -1) return -1
            val b1 = input.read()
            if (b1 == -1) return -1

            val opcode = b0 and 0x0F
            val masked = (b1 and 0x80) != 0
            var payloadLen = (b1 and 0x7F).toLong()

            if (payloadLen == 126L) {
                val hi = input.read()
                val lo = input.read()
                if (hi == -1 || lo == -1) return -1
                payloadLen = ((hi shl 8) or lo).toLong()
            } else if (payloadLen == 127L) {
                val lenBytes = ByteArray(8)
                readFully(input, lenBytes)
                payloadLen = ByteBuffer.wrap(lenBytes).long
            }

            if (payloadLen > 4 * 1024 * 1024) {
                throw IOException("WebSocket frame too large: $payloadLen")
            }

            val maskKey = if (masked) ByteArray(4).also { readFully(input, it) } else null
            val payload = ByteArray(payloadLen.toInt())
            if (payload.isNotEmpty()) {
                readFully(input, payload)
                if (maskKey != null) {
                    for (i in payload.indices) {
                        payload[i] = (payload[i].toInt() xor maskKey[i % 4].toInt()).toByte()
                    }
                }
            }

            when (opcode) {
                0x08 -> return -1 // CLOSE frame
                0x09 -> sendFrame(0x0A, payload) // PING -> PONG
                0x0A -> continue // PONG
                0x01, 0x02, 0x00 -> {
                    if (payload.isEmpty()) continue
                    val copyLen = minOf(length, payload.size)
                    System.arraycopy(payload, 0, buffer, offset, copyLen)
                    if (copyLen < payload.size) {
                        pendingPayload = payload
                        pendingOffset = copyLen
                    }
                    return copyLen
                }
            }
        }
    }

    override fun write(data: ByteArray, offset: Int, length: Int) {
        val slice = if (offset == 0 && length == data.size) data else data.copyOfRange(offset, offset + length)
        sendFrame(0x02, slice)
    }

    private fun sendFrame(opcode: Int, payload: ByteArray) {
        synchronized(writeLock) {
            val out = ByteArrayOutputStream(14 + payload.size)
            out.write(0x80 or (opcode and 0x0F))
            val len = payload.size
            when {
                len <= 125 -> out.write(0x80 or len)
                len <= 65535 -> {
                    out.write(0x80 or 126)
                    out.write((len ushr 8) and 0xFF)
                    out.write(len and 0xFF)
                }
                else -> {
                    out.write(0x80 or 127)
                    val lb = ByteBuffer.allocate(8).putLong(len.toLong()).array()
                    out.write(lb)
                }
            }
            val mask = ByteArray(4).also { rng.nextBytes(it) }
            out.write(mask)
            val masked = ByteArray(len)
            for (i in 0 until len) {
                masked[i] = (payload[i].toInt() xor mask[i % 4].toInt()).toByte()
            }
            out.write(masked)
            output.write(out.toByteArray())
            output.flush()
        }
    }

    override fun close() {
        runCatching { sendFrame(0x08, ByteArray(0)) }
        runCatching { socket.close() }
    }

    private fun readFully(input: InputStream, dest: ByteArray) {
        var read = 0
        while (read < dest.size) {
            val n = input.read(dest, read, dest.size - read)
            if (n < 0) throw EOFException("Unexpected EOF in WebSocket frame")
            read += n
        }
    }
}

object ProxyTransportClient {
    private val rng = SecureRandom()

    private val defaultTrustManager: X509TrustManager by lazy {
        val factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
        factory.init(null as KeyStore?)
        factory.trustManagers.filterIsInstance<X509TrustManager>().first()
    }

    fun openProtectedTcpSocket(
        host: String,
        port: Int,
        timeoutMs: Int,
        vpnService: VpnService? = null,
    ): Socket {
        val socket = Socket()
        vpnService?.protect(socket)
        socket.tcpNoDelay = true
        socket.soTimeout = timeoutMs.coerceIn(1500, 60000)
        socket.connect(InetSocketAddress(host, port), timeoutMs.coerceIn(1500, 60000))
        return socket
    }

    /**
     * Wraps a connected TCP socket with strict TLS 1.2/1.3 and HTTPS hostname verification.
     * Certificate validation is NEVER disabled.
     */
    fun upgradeToStrictTls(
        tcpSocket: Socket,
        sniHost: String,
        tlsVersion: String,
        timeoutMs: Int,
    ): SSLSocket {
        val protocol = when (tlsVersion) {
            "TLSv1.2" -> "TLSv1.2"
            else -> "TLSv1.3"
        }
        val sslContext = SSLContext.getInstance(protocol)
        sslContext.init(null, arrayOf(defaultTrustManager), rng)
        val sslSocket = sslContext.socketFactory.createSocket(
            tcpSocket,
            sniHost,
            tcpSocket.port,
            true,
        ) as SSLSocket

        val params = sslSocket.sslParameters
        if (sniHost.isNotBlank() && !isIpLiteral(sniHost)) {
            params.serverNames = listOf(SNIHostName(sniHost))
        }
        params.endpointIdentificationAlgorithm = "HTTPS"
        params.protocols = when (tlsVersion) {
            "TLSv1.3" -> arrayOf("TLSv1.3", "TLSv1.2")
            "TLSv1.2" -> arrayOf("TLSv1.2")
            else -> arrayOf("TLSv1.3", "TLSv1.2")
        }
        sslSocket.sslParameters = params
        sslSocket.soTimeout = timeoutMs.coerceIn(1500, 60000)
        sslSocket.startHandshake()
        return sslSocket
    }

    fun openProxyStream(
        config: TunnelConfigModel,
        targetHost: String,
        targetPort: Int,
        vpnService: VpnService? = null,
    ): ProxyStream {
        val validation = PortValidator.validate(config.serverPort, config.method, config.tlsEnabled)
        if (!validation.isAcceptable) {
            throw IOException((validation as? com.example.cfproxytunnel.config.PortValidationResult.Invalid)?.message ?: "Invalid port")
        }

        val tcp = openProtectedTcpSocket(
            host = config.serverAddress.trim(),
            port = config.serverPort,
            timeoutMs = config.connectTimeoutMs,
            vpnService = vpnService,
        )

        return try {
            when (config.method) {
                ProxyMethod.WORKERS_HTTPS,
                ProxyMethod.WORKERS_WSS,
                ProxyMethod.CLOUDFLARE_TUNNEL,
                ProxyMethod.CUSTOM_WSS_PROXY -> {
                    val tls = upgradeToStrictTls(tcp, config.effectiveSni(), config.tlsVersion, config.connectTimeoutMs)
                    val input = BufferedInputStream(tls.inputStream)
                    val output = tls.outputStream
                    performWebSocketUpgrade(input, output, config)
                    sendWebSocketRelayHeader(WebSocketProxyStream(tls, input, output), targetHost, targetPort)
                }

                ProxyMethod.WORKERS_WS,
                ProxyMethod.CUSTOM_WS_PROXY -> {
                    val input = BufferedInputStream(tcp.inputStream)
                    val output = tcp.outputStream
                    performWebSocketUpgrade(input, output, config)
                    sendWebSocketRelayHeader(WebSocketProxyStream(tcp, input, output), targetHost, targetPort)
                }

                ProxyMethod.CDN_WS -> {
                    val sock: Socket = if (config.tlsEnabled) {
                        upgradeToStrictTls(tcp, config.effectiveSni(), config.tlsVersion, config.connectTimeoutMs)
                    } else tcp
                    val input = BufferedInputStream(sock.inputStream)
                    val output = sock.outputStream
                    performWebSocketUpgrade(input, output, config)
                    sendWebSocketRelayHeader(WebSocketProxyStream(sock, input, output), targetHost, targetPort)
                }

                ProxyMethod.CDN_REVERSE_PROXY -> {
                    val sock: Socket = if (config.tlsEnabled) {
                        upgradeToStrictTls(tcp, config.effectiveSni(), config.tlsVersion, config.connectTimeoutMs)
                    } else tcp
                    val input = BufferedInputStream(sock.inputStream)
                    val output = sock.outputStream
                    performHttpConnect(input, output, targetHost, targetPort, config)
                    RawSocketProxyStream(sock, input, output)
                }

                ProxyMethod.CDN_HTTPS_REVERSE_PROXY,
                ProxyMethod.CUSTOM_HTTPS_PROXY,
                ProxyMethod.CUSTOM_TLS_PROXY -> {
                    val tls = upgradeToStrictTls(tcp, config.effectiveSni(), config.tlsVersion, config.connectTimeoutMs)
                    val input = BufferedInputStream(tls.inputStream)
                    val output = tls.outputStream
                    performHttpConnect(input, output, targetHost, targetPort, config)
                    RawSocketProxyStream(tls, input, output)
                }

                ProxyMethod.CUSTOM_HTTP_PROXY,
                ProxyMethod.CUSTOM_HTTP_CONNECT -> {
                    val input = BufferedInputStream(tcp.inputStream)
                    val output = tcp.outputStream
                    performHttpConnect(input, output, targetHost, targetPort, config)
                    RawSocketProxyStream(tcp, input, output)
                }

                ProxyMethod.CUSTOM_SOCKS5 -> {
                    val sock: Socket = if (config.tlsEnabled) {
                        upgradeToStrictTls(tcp, config.effectiveSni(), config.tlsVersion, config.connectTimeoutMs)
                    } else tcp
                    val input = BufferedInputStream(sock.inputStream)
                    val output = sock.outputStream
                    performSocks5Connect(input, output, targetHost, targetPort, config.username, config.password)
                    RawSocketProxyStream(sock, input, output)
                }
            }
        } catch (t: Throwable) {
            runCatching { tcp.close() }
            throw t
        }
    }

    fun performHttpConnect(
        input: InputStream,
        output: OutputStream,
        targetHost: String,
        targetPort: Int,
        config: TunnelConfigModel,
    ) {
        val authority = "$targetHost:$targetPort"
        val hostHdr = config.effectiveHostHeader().ifEmpty { authority }
        val sb = StringBuilder()
        sb.append("CONNECT $authority HTTP/1.1\r\n")
        sb.append("Host: $hostHdr\r\n")
        sb.append("Proxy-Connection: keep-alive\r\n")
        sb.append("User-Agent: CFProxyTunnelLite/1.0\r\n")
        if (config.originAddress.isNotBlank()) {
            sb.append("Origin: ${config.originAddress}\r\n")
        }
        if (config.username.isNotBlank()) {
            val token = encodeBase64(
                "${config.username}:${config.password}".toByteArray(Charsets.UTF_8)
            )
            sb.append("Proxy-Authorization: Basic $token\r\n")
        }
        if (config.authToken.isNotBlank()) {
            val bearer = if (config.authToken.startsWith("Bearer ")) config.authToken else "Bearer ${config.authToken}"
            sb.append("Authorization: $bearer\r\n")
        }
        config.customHeaders.forEach { (k, v) ->
            if (k.isNotBlank()) sb.append("$k: $v\r\n")
        }
        sb.append("\r\n")
        output.write(sb.toString().toByteArray(Charsets.US_ASCII))
        output.flush()

        val statusLine = readHttpHeaderBlock(input).firstOrNull()
            ?: throw IOException("Empty HTTP CONNECT response")
        val code = statusLine.split(" ").getOrNull(1)?.toIntOrNull() ?: 0
        if (code == 407) throw IOException("Proxy authentication failed (HTTP 407)")
        if (code !in 200..299) throw IOException("HTTP CONNECT rejected: $statusLine")
    }

    fun performWebSocketUpgrade(
        input: InputStream,
        output: OutputStream,
        config: TunnelConfigModel,
    ) {
        val nonce = ByteArray(16).also { rng.nextBytes(it) }
        val wsKey = encodeBase64(nonce)
        val path = config.effectiveWsPath()
        val host = config.effectiveHostHeader()

        val sb = StringBuilder()
        sb.append("GET $path HTTP/1.1\r\n")
        sb.append("Host: $host\r\n")
        sb.append("Upgrade: websocket\r\n")
        sb.append("Connection: Upgrade\r\n")
        sb.append("Sec-WebSocket-Key: $wsKey\r\n")
        sb.append("Sec-WebSocket-Version: 13\r\n")
        sb.append("User-Agent: CFProxyTunnelLite/1.0\r\n")
        if (config.authToken.isNotBlank()) {
            val bearer = if (config.authToken.startsWith("Bearer ")) config.authToken else "Bearer ${config.authToken}"
            sb.append("Authorization: $bearer\r\n")
        }
        if (config.originAddress.isNotBlank()) {
            sb.append("Origin: ${config.originAddress}\r\n")
        }
        config.customHeaders.forEach { (k, v) ->
            if (k.isNotBlank()) sb.append("$k: $v\r\n")
        }
        sb.append("\r\n")

        output.write(sb.toString().toByteArray(Charsets.US_ASCII))
        output.flush()

        val headers = readHttpHeaderBlock(input)
        val statusLine = headers.firstOrNull() ?: throw IOException("Empty WebSocket upgrade response")
        val code = statusLine.split(" ").getOrNull(1)?.toIntOrNull() ?: 0
        if (code != 101) {
            throw IOException("WebSocket handshake failed: $statusLine")
        }

        val expectedAccept = computeWebSocketAccept(wsKey)
        val acceptHeader = headers.firstOrNull { it.startsWith("Sec-WebSocket-Accept:", ignoreCase = true) }
            ?.substringAfter(":")?.trim()
        if (acceptHeader != null && acceptHeader != expectedAccept) {
            throw IOException("Invalid Sec-WebSocket-Accept from server")
        }
    }

    private fun sendWebSocketRelayHeader(
        ws: WebSocketProxyStream,
        targetHost: String,
        targetPort: Int,
    ): WebSocketProxyStream {
        val hostBytes = targetHost.toByteArray(Charsets.UTF_8)
        val frame = ByteArray(4 + hostBytes.size)
        frame[0] = 0x01 // Relay v1 CONNECT command
        frame[1] = ((targetPort ushr 8) and 0xFF).toByte()
        frame[2] = (targetPort and 0xFF).toByte()
        frame[3] = hostBytes.size.coerceAtMost(255).toByte()
        System.arraycopy(hostBytes, 0, frame, 4, hostBytes.size.coerceAtMost(255))
        ws.write(frame, 0, frame.size)
        return ws
    }

    fun performSocks5Connect(
        input: InputStream,
        output: OutputStream,
        targetHost: String,
        targetPort: Int,
        username: String,
        password: String,
    ) {
        val hasAuth = username.isNotBlank()
        if (hasAuth) {
            output.write(byteArrayOf(0x05, 0x02, 0x00, 0x02))
        } else {
            output.write(byteArrayOf(0x05, 0x01, 0x00))
        }
        output.flush()

        val ver = input.read()
        val method = input.read()
        if (ver != 0x05) throw IOException("Invalid SOCKS5 version byte: $ver")

        when (method) {
            0x00 -> Unit
            0x02 -> {
                val u = username.toByteArray(Charsets.UTF_8)
                val p = password.toByteArray(Charsets.UTF_8)
                val authReq = ByteArray(3 + u.size + p.size)
                authReq[0] = 0x01
                authReq[1] = u.size.toByte()
                System.arraycopy(u, 0, authReq, 2, u.size)
                authReq[2 + u.size] = p.size.toByte()
                System.arraycopy(p, 0, authReq, 3 + u.size, p.size)
                output.write(authReq)
                output.flush()
                val authVer = input.read()
                val authStatus = input.read()
                if (authVer != 0x01 || authStatus != 0x00) {
                    throw IOException("SOCKS5 authentication failed (status=$authStatus)")
                }
            }
            0xFF -> throw IOException("SOCKS5 server rejected all auth methods")
            else -> throw IOException("Unsupported SOCKS5 auth method: $method")
        }

        val hostBytes = targetHost.toByteArray(Charsets.UTF_8)
        val req = ByteArray(7 + hostBytes.size)
        req[0] = 0x05
        req[1] = 0x01 // CONNECT
        req[2] = 0x00
        req[3] = 0x03 // DOMAINNAME
        req[4] = hostBytes.size.toByte()
        System.arraycopy(hostBytes, 0, req, 5, hostBytes.size)
        req[5 + hostBytes.size] = ((targetPort ushr 8) and 0xFF).toByte()
        req[6 + hostBytes.size] = (targetPort and 0xFF).toByte()
        output.write(req)
        output.flush()

        val respHead = ByteArray(4)
        var r = 0
        while (r < 4) {
            val n = input.read(respHead, r, 4 - r)
            if (n < 0) throw EOFException("EOF in SOCKS5 CONNECT reply")
            r += n
        }
        if (respHead[1] != 0x00.toByte()) {
            throw IOException("SOCK
