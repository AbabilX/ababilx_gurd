package com.ababilx.guard.summary

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AbabilxWebhookTest {

    private val id = "11111111-2222-4333-8444-555555555555"
    private val key = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
    private val good = "https://workspace.ababilx.com/hooks/chat/$id/$key"

    @Test
    fun acceptsAbabilxChatWebhooks() {
        assertEquals(good, AbabilxWebhook.check(good))
        assertEquals("https://api.ababilx.com/hooks/chat/$id/$key", AbabilxWebhook.check("https://api.ababilx.com/hooks/chat/$id/$key"))
        assertEquals("https://ababilx.com/hooks/chat/$id/$key", AbabilxWebhook.check("https://ababilx.com/hooks/chat/$id/$key"))
    }

    @Test
    fun cleansSpacesAndCase() {
        assertEquals(good, AbabilxWebhook.check("  https://WORKSPACE.ababilx.com/hooks/chat/$id/$key \n"))
    }

    @Test
    fun refusesOtherSites() {
        assertNull(AbabilxWebhook.check("https://evil.com/hooks/chat/$id/$key"))
        assertNull(AbabilxWebhook.check("https://ababilx.com.evil.com/hooks/chat/$id/$key"))
        assertNull(AbabilxWebhook.check("https://evilababilx.com/hooks/chat/$id/$key"))
        assertNull(AbabilxWebhook.check("https://discord.com/api/webhooks/1/abc"))
    }

    @Test
    fun refusesTricks() {
        assertNull(AbabilxWebhook.check("http://workspace.ababilx.com/hooks/chat/$id/$key"))
        assertNull(AbabilxWebhook.check("https://ababilx.com@evil.com/hooks/chat/$id/$key"))
        assertNull(AbabilxWebhook.check("https://user:pw@workspace.ababilx.com/hooks/chat/$id/$key"))
        assertNull(AbabilxWebhook.check("https://workspace.ababilx.com:8443/hooks/chat/$id/$key"))
        assertNull(AbabilxWebhook.check("$good?next=https://evil.com"))
        assertNull(AbabilxWebhook.check("$good#x"))
        assertNull(AbabilxWebhook.check("https://workspace.ababilx.com/hooks/chat/$id/$key/../../x"))
        assertNull(AbabilxWebhook.check("https://workspace.ababilx.com/hooks/$id/$key"))
        assertNull(AbabilxWebhook.check("https://workspace.ababilx.com/hooks/chat/not-a-uuid/$key"))
        assertNull(AbabilxWebhook.check("https://workspace.ababilx.com/hooks/chat/$id/short"))
        assertNull(AbabilxWebhook.check("https://workspace.ababilx.com/hooks/chat/$id/${key.uppercase()}zz"))
        assertNull(AbabilxWebhook.check("https://192.168.1.1/hooks/chat/$id/$key"))
        assertNull(AbabilxWebhook.check(""))
        assertNull(AbabilxWebhook.check("not a link"))
    }

    @Test
    fun hidesTheKeyWhenShown() {
        assertEquals("https://workspace.ababilx.com/hooks/chat/11111111…/••••cdef", AbabilxWebhook.masked(good))
    }
}
