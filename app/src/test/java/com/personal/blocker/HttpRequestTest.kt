package com.personal.blocker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream

class HttpRequestTest {
    private fun read(s: String, deadline: Long = System.currentTimeMillis() + 5000) =
        HttpRequest.read(ByteArrayInputStream(s.toByteArray()), deadline)

    @Test fun readsPathQueryAndHost() {
        val r = read("GET /blocked?t=abc&x=1 HTTP/1.1\r\nHost: 127.0.0.1:8080\r\nUser-Agent: x\r\n\r\n")
        assertEquals("GET", r.method)
        assertEquals("/blocked", r.path)
        assertEquals("abc", r.param("t"))
        assertEquals("127.0.0.1:8080", r.host)
    }

    @Test fun longRequestLineIsRejected() { // audit A1
        assertThrows(HttpRequest.TooLarge::class.java) { read("GET /blocked?site=" + "a.".repeat(5000) + " HTTP/1.1\r\n\r\n") }
    }

    @Test fun endlessHeadersAreRejected() { // audit A1
        val endless = object : InputStream() { override fun read() = 'a'.code }
        assertThrows(HttpRequest.TooLarge::class.java) { HttpRequest.read(endless, System.currentTimeMillis() + 5000) }
        val manyHeaders = "GET / HTTP/1.1\r\n" + "X: y\r\n".repeat(3000) + "\r\n"
        assertThrows(HttpRequest.TooLarge::class.java) { read(manyHeaders) }
    }

    @Test fun deadlineStopsSlowRequests() { // audit A1
        val slow = object : InputStream() { override fun read(): Int { Thread.sleep(5); return 'a'.code } }
        assertThrows(IOException::class.java) { HttpRequest.read(slow, System.currentTimeMillis() + 50) }
    }

    @Test fun badRequestLineIsRejected() {
        assertThrows(IOException::class.java) { read("hello\r\n\r\n") }
    }
}
