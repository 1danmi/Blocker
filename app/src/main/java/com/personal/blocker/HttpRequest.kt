package com.personal.blocker

import java.io.IOException
import java.io.InputStream

/**
 * One HTTP request head, read with hard limits so that a slow or huge request
 * can't use up memory (audit A1). Pure Kotlin, so it runs in unit tests.
 */
data class HttpRequest(val method: String, val path: String, val query: String, val host: String?) {

    fun param(name: String): String? =
        query.split('&').firstOrNull { it.startsWith("$name=") }?.substringAfter('=')

    class TooLarge : IOException("Request too large")

    companion object {
        const val MAX_LINE = 2048
        const val MAX_HEAD = 8192

        /**
         * Reads the request line and headers. Throws [TooLarge] past the limits,
         * IOException on a bad request or when [deadlineMs] (a System.currentTimeMillis
         * value) has passed.
         */
        fun read(input: InputStream, deadlineMs: Long): HttpRequest {
            var total = 0
            fun line(): String {
                val sb = StringBuilder()
                while (true) {
                    if (System.currentTimeMillis() > deadlineMs) throw IOException("Request timed out")
                    val b = input.read()
                    if (b == -1) throw IOException("Connection closed")
                    if (++total > MAX_HEAD) throw TooLarge()
                    if (b == '\n'.code) return sb.toString().trimEnd('\r')
                    if (sb.length >= MAX_LINE) throw TooLarge()
                    sb.append(b.toChar())
                }
            }
            val parts = line().split(' ')
            if (parts.size != 3 || !parts[2].startsWith("HTTP/")) throw IOException("Bad request line")
            var host: String? = null
            while (true) {
                val h = line()
                if (h.isEmpty()) break
                if (h.startsWith("host:", ignoreCase = true)) host = h.substringAfter(':').trim().lowercase()
            }
            val target = parts[1]
            return HttpRequest(parts[0], target.substringBefore('?'), target.substringAfter('?', ""), host)
        }
    }
}
