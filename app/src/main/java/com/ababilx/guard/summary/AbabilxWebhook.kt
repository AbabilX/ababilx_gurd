package com.ababilx.guard.summary

/**
 * Only AbabilX chat webhooks are allowed, exactly as the AbabilX server builds them:
 *   https://<ababilx.com or *.ababilx.com>/hooks/chat/<uuid>/<64 hex>
 * The whole link must match; anything else (other site, http, login part, port,
 * query, extra path) is refused. Checked by hand, not with a URL parser, so there
 * is no room for two parsers disagreeing about the host.
 */
object AbabilxWebhook {

    private val shape = Regex(
        "^https://((?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)*ababilx\\.com)" +
            "/hooks/chat/([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})/([0-9a-f]{64})$",
    )

    /** The cleaned link if it is an AbabilX webhook, otherwise null. */
    fun check(input: String): String? {
        val text = input.trim()
        val schemeAndHost = Regex("^(https://[^/]*)(/.*)?$").find(text) ?: return null
        val cleaned = schemeAndHost.groupValues[1].lowercase() + schemeAndHost.groupValues[2]
        return if (shape.matches(cleaned)) cleaned else null
    }

    /** For showing on screen: the key is a password, keep most of it hidden. */
    fun masked(url: String): String {
        val m = shape.find(url) ?: return "••••"
        val (host, id, key) = m.destructured
        return "https://$host/hooks/chat/${id.take(8)}…/••••${key.takeLast(4)}"
    }
}
