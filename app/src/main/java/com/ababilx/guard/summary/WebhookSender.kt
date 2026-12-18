package com.ababilx.guard.summary

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Posts one message to the AbabilX chat webhook. */
object WebhookSender {

    private const val TIMEOUT_MS = 15_000

    fun isAllowedUrl(url: String): Boolean = url.startsWith("https://") && url.length > "https://".length

    /** Retry when the server or network failed; never for a refused request. -1 = no answer. */
    fun shouldRetry(status: Int): Boolean = status == -1 || status == 429 || status >= 500

    fun body(content: String, eventId: String): String =
        """{"content":${json(content)},"event_id":${json(eventId)}}"""

    /** Returns the HTTP status, or -1 when the network failed. */
    fun send(url: String, content: String, eventId: String): Int {
        // Second check right before sending: only ever post to an AbabilX webhook.
        if (!isAllowedUrl(url) || AbabilxWebhook.check(url) != url) return 400
        val connection = URL(url).openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = "POST"
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.instanceFollowRedirects = false
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.outputStream.use { it.write(body(content, eventId).toByteArray()) }
            connection.responseCode
        } catch (e: IOException) {
            -1
        } finally {
            connection.disconnect()
        }
    }

    private fun json(text: String): String {
        val out = StringBuilder("\"")
        for (c in text) {
            when {
                c == '"' -> out.append("\\\"")
                c == '\\' -> out.append("\\\\")
                c == '\n' -> out.append("\\n")
                c == '\r' -> out.append("\\r")
                c == '\t' -> out.append("\\t")
                c < ' ' -> out.append(String.format("\\u%04x", c.code))
                else -> out.append(c)
            }
        }
        return out.append('"').toString()
    }
}
