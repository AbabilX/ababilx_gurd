package com.ababilx.guard.summary

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebhookBodyTest {

    @Test
    fun buildsContentAndEventId() {
        val body = WebhookSender.body("hi", "eye-daily-2026-12-18")

        assertEquals("""{"content":"hi","event_id":"eye-daily-2026-12-18"}""", body)
    }

    @Test
    fun escapesQuotesNewlinesAndControlChars() {
        val body = WebhookSender.body("a\"b\\c\nd\u0001", "id")

        assertEquals("""{"content":"a\"b\\c\nd\u0001","event_id":"id"}""", body)
    }

    @Test
    fun onlyHttpsWebhookUrlsAreAccepted() {
        assertTrue(WebhookSender.isAllowedUrl("https://workspace.ababilx.com/hooks/chat/a/b"))
        assertFalse(WebhookSender.isAllowedUrl("http://workspace.ababilx.com/hooks/chat/a/b"))
        assertFalse(WebhookSender.isAllowedUrl(""))
        assertFalse(WebhookSender.isAllowedUrl("file:///etc/hosts"))
    }

    @Test
    fun retriesOnlyServerAndRateLimitErrors() {
        assertTrue(WebhookSender.shouldRetry(500))
        assertTrue(WebhookSender.shouldRetry(429))
        assertTrue(WebhookSender.shouldRetry(-1))
        assertFalse(WebhookSender.shouldRetry(200))
        assertFalse(WebhookSender.shouldRetry(400))
        assertFalse(WebhookSender.shouldRetry(403))
    }
}
