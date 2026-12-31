package com.personal.blocker

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Browser
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction

/**
 * Watches Chrome's address bar. When it shows a site on the blocklist, it
 * types the local redirect page into the address bar and presses Enter, so the
 * same tab loads http://127.0.0.1:8080/blocked?t=<code> in place of the site.
 */
class BlockerService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private val tokens = BlockTokens()
    private lateinit var server: LocalServer
    private var lastHost: String? = null
    private var lastAt = 0L
    private val recheck = Runnable { check(force = true) }

    override fun onServiceConnected() {
        Store.init(this)
        server = LocalServer(this, tokens).also { it.start() }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        if (::server.isInitialized) server.stop()
        super.onDestroy()
    }

    override fun onInterrupt() {}

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.packageName?.toString() != CHROME) return
        check(force = false)
    }

    /** Looks at the address bar and redirects if it shows a blocked site. */
    private fun check(force: Boolean) {
        if (!Store.enabled.value) return
        val bar = urlBar() ?: return
        if (bar.isFocused) return // the user is typing; check again when they leave the bar
        val host = Domains.hostOf(bar.text?.toString() ?: return) ?: return
        val site = blockedSite(host) ?: return

        // Chrome sends many events per page load: act once per host per second and a half.
        val now = SystemClock.uptimeMillis()
        if (!force && host == lastHost && now - lastAt < 1500) return
        lastHost = host
        lastAt = now

        Store.recordBlock(site)
        redirect(host, "http://127.0.0.1:${LocalServer.PORT}/blocked?t=" + tokens.create(site))
        // Check again after the debounce window, in case Back returned to the site (audit B2).
        handler.removeCallbacks(recheck)
        handler.postDelayed(recheck, 1600)
    }

    private fun blockedSite(host: String): String? {
        if (host == "localhost" || host == "127.0.0.1") return null
        return Domains.match(host, Store.sites.value)
    }

    /**
     * Chrome's address bar, only when the active window and the node both
     * belong to Chrome. Another app can't give us a node to type into (audit A4).
     */
    private fun urlBar(): AccessibilityNodeInfo? {
        val root = rootInActiveWindow ?: return null
        if (root.packageName?.toString() != CHROME) return null
        return root.findAccessibilityNodeInfosByViewId("$CHROME:id/url_bar")
            ?.firstOrNull { it.packageName?.toString() == CHROME }
    }

    private fun redirect(host: String, url: String) {
        // 1. Tap the address bar so Chrome makes it editable.
        val bar = urlBar() ?: return
        if (!bar.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return leave(url)
        handler.postDelayed({
            // 2. Make sure it is still Chrome's bar for the same site, then type the address and press Enter.
            val edit = urlBar()
            val stillThere = edit != null && (edit.isFocused || Domains.hostOf(edit.text?.toString() ?: "") == host)
            val args = Bundle().apply {
                putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, url)
            }
            val ok = stillThere &&
                edit!!.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args) &&
                edit.performAction(AccessibilityAction.ACTION_IME_ENTER.id)
            if (!ok && stillThere) leave(url)
        }, 150)
    }

    /**
     * The address bar can't be edited, as in a Custom Tab opened from another app:
     * go back out of the page, then show the block page in Chrome (audit B1).
     */
    private fun leave(url: String) {
        performGlobalAction(GLOBAL_ACTION_BACK)
        try {
            startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    .setPackage(CHROME)
                    .putExtra(Browser.EXTRA_APPLICATION_ID, CHROME)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) {
            Log.w("BlockerService", "Could not open Chrome: ${e.javaClass.simpleName}")
        }
    }

    companion object {
        const val CHROME = "com.android.chrome"
    }
}
