package com.personal.blocker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BlockTokensTest {
    @Test fun codesMapToTheirSiteUntilTheyExpire() { // audit A3
        var now = 0L
        val t = BlockTokens(ttlMs = 1000) { now }
        val a = t.create("reddit.com")
        val b = t.create("x.com")
        assertNotEquals(a, b)
        assertEquals(32, a.length)
        assertEquals("reddit.com", t.siteFor(a))
        assertNull(t.siteFor("reddit.com"))
        assertNull(t.siteFor(null))
        now = 1001
        assertNull(t.siteFor(a))
    }

    @Test fun keepsAtMost64Codes() {
        val t = BlockTokens()
        val first = t.create("a.com")
        repeat(64) { t.create("b.com") }
        assertNull(t.siteFor(first))
    }
}
