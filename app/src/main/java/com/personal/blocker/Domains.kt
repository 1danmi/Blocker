package com.personal.blocker

/** Pure domain helpers. No Android imports, so they run in plain unit tests. */
object Domains {
    private val DOMAIN = Regex("^([a-z0-9]([a-z0-9-]*[a-z0-9])?\\.)+[a-z]{2,}$")

    /** What the user typed → a clean domain such as "reddit.com", or null if it isn't one. */
    fun normalize(input: String): String? {
        val host = hostOf(input) ?: return null
        val d = host.removePrefix("www.")
        return if (DOMAIN.matches(d)) d else null
    }

    /**
     * The host of an address-bar text. Chrome often shows the address without
     * its scheme ("reddit.com/r/all"), so the scheme is optional.
     */
    fun hostOf(text: String): String? {
        var s = text.trim().lowercase()
        if (s.isEmpty() || s.contains(' ')) return null
        s = s.substringAfter("://", s)
        s = s.substringBefore('/').substringBefore('?').substringBefore('#')
        s = s.substringAfter('@') // user:pass@host
        s = s.substringBefore(':') // port
        s = s.trimEnd('.')
        return s.ifEmpty { null }
    }

    /** The list entry that blocks [host] (the entry itself or any subdomain of it), or null. */
    fun match(host: String, list: Collection<String>): String? =
        list.firstOrNull { host == it || host.endsWith(".$it") }
}
