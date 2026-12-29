package com.personal.blocker

import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.SynchronousQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * A very small HTTP server on 127.0.0.1:8080 that serves the redirect page.
 *   GET /blocked?t=<code>   → the page (the code comes from [tokens])
 *   GET /fonts/<name>.woff  → its fonts
 *
 * Hardened after the security audit: request size and time limits, at most
 * [MAX_WORKERS] connections at a time, a Host check against DNS rebinding,
 * security headers, and no error can stop the app (A1, A3).
 */
class LocalServer(
    private val context: Context,
    private val tokens: BlockTokens,
    private val port: Int = PORT,
) {
    @Volatile private var socket: ServerSocket? = null
    @Volatile private var running = false
    private val workers = ThreadPoolExecutor(0, MAX_WORKERS, 30, TimeUnit.SECONDS, SynchronousQueue()) { r ->
        Thread(r, "blocker-http-worker").apply { isDaemon = true }
    }

    fun start() {
        if (running) return
        running = true
        thread(name = "blocker-http", isDaemon = true) {
            var wait = 1000L
            while (running) {
                try {
                    val s = ServerSocket(port, 16, InetAddress.getByName("127.0.0.1"))
                    socket = s
                    _portBusy.value = false
                    wait = 1000L
                    acceptLoop(s)
                } catch (t: Throwable) {
                    if (!running) break
                    // Another app has the port, or the socket failed: try again later (audit A2).
                    _portBusy.value = true
                    Log.w(TAG, "Server not running: ${t.javaClass.simpleName}")
                    Thread.sleep(wait)
                    wait = (wait * 2).coerceAtMost(60_000)
                }
            }
        }
    }

    private fun acceptLoop(s: ServerSocket) {
        while (running && !s.isClosed) {
            val client = s.accept()
            try {
                workers.execute { handle(client) }
            } catch (e: RejectedExecutionException) {
                runCatching { client.close() } // too many connections at once
            }
        }
    }

    fun stop() {
        running = false
        runCatching { socket?.close() }
        socket = null
        workers.shutdownNow()
    }

    private fun handle(client: Socket) {
        try {
            client.use { c ->
                c.soTimeout = 3000
                val req = HttpRequest.read(c.getInputStream(), System.currentTimeMillis() + 5000)
                val out = c.getOutputStream()
                when {
                    req.method != "GET" -> send(out, 405, "text/plain", "Method not allowed".toByteArray())
                    req.host !in ALLOWED_HOSTS -> send(out, 421, "text/plain", "Wrong host".toByteArray())
                    req.path == "/blocked" -> send(out, 200, "text/html; charset=utf-8", page(tokens.siteFor(req.param("t"))).toByteArray())
                    req.path.startsWith("/fonts/") -> {
                        val name = req.path.removePrefix("/fonts/")
                        if (name in FONTS) send(out, 200, "font/woff", context.assets.open(name).use { it.readBytes() }, cache = true)
                        else send(out, 404, "text/plain", "Not found".toByteArray())
                    }
                    else -> send(out, 404, "text/plain", "Not found".toByteArray())
                }
            }
        } catch (t: Throwable) {
            // Never let one request stop the service. Log the type only: the message can hold request text.
            Log.w(TAG, "Request failed: ${t.javaClass.simpleName}")
        }
    }

    private fun page(site: String?): String {
        val template = context.assets.open("blocked.html").bufferedReader().use { it.readText() }
        return if (site != null) {
            val s = esc(site)
            val n = Store.countToday(site)
            template
                .replace("{{TITLE}}", "$s is blocked")
                .replace("{{HEAD}}", "<span class=\"hd\">$s</span> is blocked")
                .replace("{{SENTENCE}}", "Blocker sent you here instead of <b>$s</b>.")
                .replace("{{COUNT}}", if (n <= 1) "once" else "$n times")
                .replace("{{COUNT_HIDDEN}}", "")
        } else {
            // An old or unknown code: show the page without the site name or the count.
            template
                .replace("{{TITLE}}", "Site blocked")
                .replace("{{HEAD}}", "This site is blocked")
                .replace("{{SENTENCE}}", "Blocker sent you here instead of a site on your list.")
                .replace("{{COUNT}}", "")
                .replace("{{COUNT_HIDDEN}}", "hidden")
        }
    }

    private fun send(out: OutputStream, code: Int, type: String, body: ByteArray, cache: Boolean = false) {
        val status = when (code) {
            200 -> "OK"; 405 -> "Method Not Allowed"; 421 -> "Misdirected Request"; else -> "Not Found"
        }
        val head = "HTTP/1.1 $code $status\r\n" +
            "Content-Type: $type\r\n" +
            "Content-Length: ${body.size}\r\n" +
            "Cache-Control: ${if (cache) "max-age=86400" else "no-store"}\r\n" +
            "Content-Security-Policy: default-src 'none'; style-src 'unsafe-inline'; font-src 'self'; frame-ancestors 'none'; base-uri 'none'; form-action 'none'\r\n" +
            "X-Frame-Options: DENY\r\n" +
            "X-Content-Type-Options: nosniff\r\n" +
            "Referrer-Policy: no-referrer\r\n" +
            "Connection: close\r\n\r\n"
        out.write(head.toByteArray())
        out.write(body)
        out.flush()
    }

    companion object {
        const val PORT = 8080
        const val MAX_WORKERS = 4
        private const val TAG = "BlockerServer"
        private val ALLOWED_HOSTS = setOf("127.0.0.1:$PORT", "localhost:$PORT")
        private val FONTS = setOf(
            "archivo_regular.woff", "archivo_semibold.woff", "archivo_wide_heavy.woff", "jetbrains_mono_medium.woff",
        )

        private val _portBusy = MutableStateFlow(false)
        /** True while another app holds the port, so the app can warn the user. */
        val portBusy: StateFlow<Boolean> = _portBusy

        fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&#39;")
    }
}
