package com.personal.blocker

import android.content.Context
import android.util.Log
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import kotlin.concurrent.thread

/**
 * A very small HTTP server on 127.0.0.1:8080 that serves the redirect page.
 * Only this phone can reach it. It serves two things:
 *   GET /blocked?site=reddit.com  → the page
 *   GET /fonts/<name>.woff        → its fonts
 */
class LocalServer(private val context: Context, private val port: Int = PORT) {
    @Volatile private var socket: ServerSocket? = null

    fun start() {
        if (socket != null) return
        thread(name = "blocker-http", isDaemon = true) {
            try {
                val s = ServerSocket(port, 16, InetAddress.getByName("127.0.0.1"))
                socket = s
                while (!s.isClosed) {
                    val client = s.accept()
                    thread(isDaemon = true) { handle(client) }
                }
            } catch (e: Exception) {
                if (socket?.isClosed != true) Log.w(TAG, "Server stopped", e)
            }
        }
    }

    fun stop() {
        socket?.close()
        socket = null
    }

    private fun handle(client: Socket): Unit = client.use { c ->
        try {
            c.soTimeout = 5000
            val reader = BufferedReader(InputStreamReader(c.getInputStream()))
            val requestLine = reader.readLine() ?: return
            // Read and ignore the headers.
            while (true) { val line = reader.readLine(); if (line.isNullOrEmpty()) break }
            val target = requestLine.split(' ').getOrNull(1) ?: "/"
            val path = target.substringBefore('?')
            val query = target.substringAfter('?', "")
            val out = c.getOutputStream()
            when {
                path == "/blocked" || path == "/" -> {
                    val raw = query.split('&').firstOrNull { it.startsWith("site=") }?.substringAfter('=') ?: ""
                    val site = Domains.normalize(URLDecoder.decode(raw, "UTF-8")) ?: "This site"
                    send(out, 200, "text/html; charset=utf-8", page(site).toByteArray())
                }
                path.startsWith("/fonts/") && path.endsWith(".woff") && !path.contains("..") -> {
                    val bytes = runCatching { context.assets.open(path.removePrefix("/fonts/")).readBytes() }.getOrNull()
                    if (bytes != null) send(out, 200, "font/woff", bytes, cache = true)
                    else send(out, 404, "text/plain", "Not found".toByteArray())
                }
                path == "/favicon.ico" -> send(out, 204, "text/plain", ByteArray(0))
                else -> send(out, 404, "text/plain", "Not found".toByteArray())
            }
        } catch (e: Exception) {
            Log.w(TAG, "Request failed", e)
        }
    }

    private fun page(site: String): String {
        val n = Store.countToday(site)
        val count = when (n) { 0, 1 -> "once"; else -> "$n times" }
        val template = context.assets.open("blocked.html").bufferedReader().use { it.readText() }
        return template.replace("{{SITE}}", esc(site)).replace("{{COUNT}}", count)
    }

    private fun send(out: OutputStream, code: Int, type: String, body: ByteArray, cache: Boolean = false) {
        val status = when (code) { 200 -> "OK"; 204 -> "No Content"; else -> "Not Found" }
        val head = "HTTP/1.1 $code $status\r\n" +
            "Content-Type: $type\r\n" +
            "Content-Length: ${body.size}\r\n" +
            "Cache-Control: ${if (cache) "max-age=86400" else "no-store"}\r\n" +
            "Connection: close\r\n\r\n"
        out.write(head.toByteArray())
        out.write(body)
        out.flush()
    }

    companion object {
        const val PORT = 8080
        private const val TAG = "BlockerServer"
        fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&#39;")
    }
}
