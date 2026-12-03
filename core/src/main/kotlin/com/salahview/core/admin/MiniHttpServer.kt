package com.salahview.core.admin

import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

data class HttpRequest(
    val method: String,
    val path: String,
    val query: String,
    val headers: Map<String, String>,
    val body: ByteArray,
    val remote: InetAddress,
) {
    fun header(name: String): String? = headers[name.lowercase()]
    fun bodyText(): String = body.toString(Charsets.UTF_8)
}

class HttpResponse(
    val status: Int,
    val body: ByteArray = ByteArray(0),
    val contentType: String = "application/json; charset=utf-8",
    val extraHeaders: Map<String, String> = emptyMap(),
) {
    companion object {
        fun json(status: Int, json: String) = HttpResponse(status, json.toByteArray(Charsets.UTF_8))
        fun text(status: Int, text: String) = HttpResponse(status, text.toByteArray(Charsets.UTF_8), "text/plain; charset=utf-8")
        fun html(html: String) = HttpResponse(200, html.toByteArray(Charsets.UTF_8), "text/html; charset=utf-8")
    }
}

/**
 * Deliberately small HTTP/1.1 server for the on-LAN admin panel. One request per
 * connection, bounded header/body sizes, socket timeouts, and connections accepted only
 * from private-network addresses. No TLS: it must never be exposed beyond the LAN.
 */
class MiniHttpServer(
    private val requestedPort: Int,
    private val handler: (HttpRequest) -> HttpResponse,
    private val maxBodyBytes: Int = 40 * 1024 * 1024,
    private val allowClient: (InetAddress) -> Boolean = ::isLocalNetwork,
    private val bindAddress: InetAddress? = null,
) {
    @Volatile private var server: ServerSocket? = null
    private var pool: ExecutorService? = null
    private var acceptThread: Thread? = null

    val port: Int get() = server?.localPort ?: -1
    val isRunning: Boolean get() = server?.isClosed == false

    @Synchronized
    @Throws(IOException::class)
    fun start() {
        if (isRunning) return
        val s = ServerSocket()
        s.reuseAddress = true
        s.bind(InetSocketAddress(bindAddress, requestedPort), 16)
        server = s
        val p = Executors.newFixedThreadPool(2) { r -> Thread(r, "salahview-admin").apply { isDaemon = true } }
        pool = p
        acceptThread = Thread({
            while (!s.isClosed) {
                val client = try { s.accept() } catch (_: IOException) { break }
                if (!allowClient(client.inetAddress)) { runCatching { client.close() }; continue }
                try { p.execute { serve(client) } } catch (_: Exception) { runCatching { client.close() } }
            }
        }, "salahview-admin-accept").apply { isDaemon = true; start() }
    }

    @Synchronized
    fun stop() {
        runCatching { server?.close() }
        server = null
        pool?.shutdownNow()
        runCatching { pool?.awaitTermination(2, TimeUnit.SECONDS) }
        pool = null
        acceptThread = null
    }

    private fun serve(socket: Socket) {
        socket.use { s ->
            try {
                s.soTimeout = 10_000
                val input = BufferedInputStream(s.getInputStream())
                val response = try {
                    val req = parse(input, s.inetAddress)
                    if (req == null) HttpResponse.text(400, "Bad request") else handler(req)
                } catch (e: TooLarge) {
                    HttpResponse.text(413, "Too large")
                } catch (e: SocketException) {
                    return
                } catch (e: IOException) {
                    HttpResponse.text(400, "Bad request")
                } catch (e: Exception) {
                    HttpResponse.text(500, "Internal error")
                }
                write(s.getOutputStream(), response)
            } catch (_: IOException) {
                // client went away
            }
        }
    }

    private class TooLarge : IOException()

    private fun readLine(input: InputStream, limit: Int): String? {
        val buf = ByteArrayOutputStream()
        while (true) {
            val b = input.read()
            if (b == -1) return if (buf.size() == 0) null else buf.toString(Charsets.ISO_8859_1.name())
            if (b == '\n'.code) break
            if (b != '\r'.code) buf.write(b)
            if (buf.size() > limit) throw TooLarge()
        }
        return buf.toString(Charsets.ISO_8859_1.name())
    }

    private fun parse(input: InputStream, remote: InetAddress): HttpRequest? {
        val requestLine = readLine(input, 4096) ?: return null
        val parts = requestLine.split(' ')
        if (parts.size != 3 || !parts[2].startsWith("HTTP/1.")) return null
        val method = parts[0].uppercase()
        if (method !in setOf("GET", "POST", "PUT", "DELETE", "OPTIONS", "HEAD")) return null
        val target = parts[1]
        if (!target.startsWith("/")) return null
        val headers = HashMap<String, String>()
        var headerBytes = 0
        while (true) {
            val line = readLine(input, 8192) ?: return null
            if (line.isEmpty()) break
            headerBytes += line.length
            if (headerBytes > 16_384 || headers.size > 64) throw TooLarge()
            val idx = line.indexOf(':')
            if (idx <= 0) return null
            headers[line.substring(0, idx).trim().lowercase()] = line.substring(idx + 1).trim()
        }
        if (headers["transfer-encoding"] != null) return null // chunked uploads not supported
        val length = headers["content-length"]?.toLongOrNull() ?: 0L
        if (length < 0) return null
        if (length > maxBodyBytes) throw TooLarge()
        val body = ByteArray(length.toInt())
        var read = 0
        while (read < body.size) {
            val n = input.read(body, read, body.size - read)
            if (n < 0) return null
            read += n
        }
        val q = target.indexOf('?')
        val path = if (q >= 0) target.substring(0, q) else target
        val query = if (q >= 0) target.substring(q + 1) else ""
        return HttpRequest(method, path, query, headers, body, remote)
    }

    private fun write(out: OutputStream, r: HttpResponse) {
        val reason = when (r.status) {
            200 -> "OK"; 204 -> "No Content"; 400 -> "Bad Request"; 401 -> "Unauthorized"; 403 -> "Forbidden"
            404 -> "Not Found"; 405 -> "Method Not Allowed"; 413 -> "Payload Too Large"; 415 -> "Unsupported Media Type"
            422 -> "Unprocessable Entity"; 429 -> "Too Many Requests"; else -> if (r.status >= 500) "Server Error" else "Status"
        }
        val sb = StringBuilder()
        sb.append("HTTP/1.1 ${r.status} $reason\r\n")
        sb.append("Content-Type: ${r.contentType}\r\n")
        sb.append("Content-Length: ${r.body.size}\r\n")
        sb.append("Connection: close\r\n")
        sb.append("Cache-Control: no-store\r\n")
        sb.append("X-Content-Type-Options: nosniff\r\n")
        sb.append("X-Frame-Options: DENY\r\n")
        sb.append("Referrer-Policy: no-referrer\r\n")
        sb.append("Content-Security-Policy: default-src 'self'; style-src 'self' 'unsafe-inline'; script-src 'self' 'unsafe-inline'; img-src 'self' data:; connect-src 'self'; frame-ancestors 'none'\r\n")
        r.extraHeaders.forEach { (k, v) -> sb.append("$k: $v\r\n") }
        sb.append("\r\n")
        out.write(sb.toString().toByteArray(Charsets.ISO_8859_1))
        out.write(r.body)
        out.flush()
    }

    companion object {
        /** Loopback, RFC 1918, link-local and IPv6 unique-local addresses only. */
        fun isLocalNetwork(a: InetAddress): Boolean {
            if (a.isLoopbackAddress || a.isLinkLocalAddress || a.isSiteLocalAddress) return true
            if (a is Inet6Address) {
                val first = a.address[0].toInt() and 0xff
                if (first and 0xfe == 0xfc) return true // fc00::/7
                val mapped = a.address
                val isV4Mapped = mapped.size == 16 && (0..9).all { mapped[it].toInt() == 0 } &&
                    mapped[10].toInt() == -1 && mapped[11].toInt() == -1
                if (isV4Mapped) return isLocalNetwork(InetAddress.getByAddress(mapped.copyOfRange(12, 16)))
            }
            return a is Inet4Address && false
        }
    }
}
