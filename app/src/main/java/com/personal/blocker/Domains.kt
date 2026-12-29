package com.personal.blocker

/** Pure domain helpers. No Android imports, so they run in plain unit tests. */
object Domains {
    /** The longest DNS name. Longer input is rejected before any regex runs (audit A1). */
    const val MAX_LENGTH = 253

    private val DOMAIN = Regex("^([a-z0-9]([a-z0-9-]*[a-z0-9])?\\.)+[a-z]{2,}$")
    private val SCHEME = Regex("^[a-z][a-z0-9+.-]*://")

    /** What the user typed → a clean domain such as "reddit.com", or null if it isn't one. */
    fun normalize(input: String): String? {
        if (input.length > 2048) return null
        val host = hostOf(input) ?: return null
        val d = host.removePrefix("www.")
        if (d.length > MAX_LENGTH) return null
        return if (DOMAIN.matches(d)) d else null
    }

    /**
     * The host of an address-bar text. Chrome often shows the address without
     * its scheme ("reddit.com/r/all"), so the scheme is optional. The scheme is
     * removed only at the start, so "example.com/?next=https://reddit.com" is
     * example.com, not reddit.com (audit A5).
     */
    fun hostOf(text: String): String? {
        var s = text.trim().lowercase()
        if (s.isEmpty()) return null
        s = s.replaceFirst(SCHEME, "")
        s = s.substringBefore('/').substringBefore('?').substringBefore('#')
        s = s.substringAfterLast('@') // user:pass@host
        s = s.substringBefore(':') // port
        s = s.trimEnd('.')
        if (s.isEmpty() || s.length > MAX_LENGTH || s.any { it.isWhitespace() }) return null
        return s
    }

    /** The list entry that blocks [host] (the entry itself or any subdomain of it), or null. */
    fun match(host: String, list: Collection<String>): String? =
        list.firstOrNull { host == it || host.endsWith(".$it") }
}
