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
 * same tab loads http://localhost:8080/blocked?site=… in place of the site.
 */
class BlockerService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var server: LocalServer
    private var lastHost: String? = null
    private var lastAt = 0L

    override fun onServiceConnected() {
        Store.init(this)
        server = LocalServer(this).also { it.start() }
    }

    override fun onDestroy() {
        if (::server.isInitialized) server.stop()
        super.onDestroy()
    }

    override fun onInterrupt() {}

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.packageName != CHROME || !Store.enabled.value) return
        val bar = urlBar() ?: return
        if (bar.isFocused) return // the user is typing; check again when they leave the bar
        val host = Domains.hostOf(bar.text?.toString() ?: return) ?: return
        if (host == "localhost" || host == "127.0.0.1") return
        val site = Domains.match(host, Store.sites.value) ?: return

        // Chrome sends many events per page load: act once per host per second and a half.
        val now = SystemClock.uptimeMillis()
        if (host == lastHost && now - lastAt < 1500) return
        lastHost = host
        lastAt = now

        Store.recordBlock(site)
        redirect("http://localhost:${LocalServer.PORT}/blocked?site=" + Uri.encode(site))
    }

    private fun urlBar(): AccessibilityNodeInfo? =
        rootInActiveWindow?.findAccessibilityNodeInfosByViewId("$CHROME:id/url_bar")?.firstOrNull()

    private fun redirect(url: String) {
        // 1. Tap the address bar so Chrome makes it editable.
        val bar = urlBar()
        if (bar == null || !bar.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return openInChrome(url)
        handler.postDelayed({
            // 2. Put the new address in and press Enter.
            val edit = urlBar()
            val args = Bundle().apply {
                putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, url)
            }
            val ok = edit != null &&
                edit.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args) &&
                edit.performAction(AccessibilityAction.ACTION_IME_ENTER.id)
            if (!ok) openInChrome(url)
        }, 150)
    }

    /** Fallback: ask Chrome to open the page. Chrome may open it in a new tab. */
    private fun openInChrome(url: String) {
        try {
            startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    .setPackage(CHROME)
                    .putExtra(Browser.EXTRA_APPLICATION_ID, CHROME)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) {
            Log.w("BlockerService", "Could not open Chrome", e)
        }
    }

    companion object {
        const val CHROME = "com.android.chrome"
    }
}
