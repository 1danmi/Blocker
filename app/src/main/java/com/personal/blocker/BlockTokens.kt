package com.personal.blocker

import java.security.SecureRandom

/**
 * Random codes that link a redirect to the blocked site. The redirect URL holds
 * only the code, so the server shows a site name and count only for redirects
 * that the service made itself. Other apps and web pages can't ask the server
 * which sites are on the list (audit A3), and the site stays out of Chrome's history.
 */
class BlockTokens(private val ttlMs: Long = 10 * 60_000, private val clock: () -> Long = System::currentTimeMillis) {
    private val random = SecureRandom()
    private val map = LinkedHashMap<String, Pair<String, Long>>()

    @Synchronized
    fun create(site: String): String {
        prune()
        val bytes = ByteArray(16).also(random::nextBytes)
        val token = bytes.joinToString("") { "%02x".format(it) }
        map[token] = site to clock() + ttlMs
        while (map.size > 64) map.remove(map.keys.first())
        return token
    }

    @Synchronized
    fun siteFor(token: String?): String? {
        prune()
        return token?.let { map[it]?.first }
    }

    private fun prune() {
        val now = clock()
        map.entries.removeAll { it.value.second < now }
    }
}
