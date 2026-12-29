package com.personal.blocker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DomainsTest {
    @Test fun normalizesTypedInput() {
        assertEquals("reddit.com", Domains.normalize("reddit.com"))
        assertEquals("reddit.com", Domains.normalize("  https://www.Reddit.com/r/all "))
        assertEquals("news.ycombinator.com", Domains.normalize("news.ycombinator.com/item?id=1"))
        assertEquals("example.org", Domains.normalize("http://user@example.org:8080/x"))
    }

    @Test fun rejectsNonDomains() {
        assertNull(Domains.normalize("reddit"))
        assertNull(Domains.normalize(""))
        assertNull(Domains.normalize("two words.com"))
        assertNull(Domains.normalize("-bad-.com"))
    }

    @Test fun readsChromeAddressBarText() {
        assertEquals("reddit.com", Domains.hostOf("reddit.com/r/all"))
        assertEquals("m.youtube.com", Domains.hostOf("https://m.youtube.com/watch?v=1"))
        assertEquals("localhost", Domains.hostOf("localhost:8080/blocked?site=x.com"))
        assertNull(Domains.hostOf("how to focus"))
    }

    @Test fun matchesSubdomainsOnly() {
        val list = listOf("youtube.com", "x.com")
        assertEquals("youtube.com", Domains.match("m.youtube.com", list))
        assertEquals("youtube.com", Domains.match("youtube.com", list))
        assertEquals("x.com", Domains.match("x.com", list))
        assertNull(Domains.match("notyoutube.com", list))
        assertNull(Domains.match("box.com", list))
    }
}
