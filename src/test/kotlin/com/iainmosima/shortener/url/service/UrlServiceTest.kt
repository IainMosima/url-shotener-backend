package com.iainmosima.shortener.url.service

import com.iainmosima.shortener.FakeUrlRepository
import com.iainmosima.shortener.common.BadRequestException
import com.iainmosima.shortener.common.GoneException
import com.iainmosima.shortener.common.NotFoundException
import com.iainmosima.shortener.url.entity.ShortUrl
import com.iainmosima.shortener.url.schema.UrlRequest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UrlServiceTest {
    private val repo = FakeUrlRepository()
    private val service = UrlService(repo, "http://sho.rt")

    @Test
    fun `create returns 7-char base62 code and short url`() {
        val res = service.create(UrlRequest("https://example.com/a"))
        assertTrue(Regex("[0-9A-Za-z]{7}").matches(res.shortCode), res.shortCode)
        assertEquals("http://sho.rt/" + res.shortCode, res.shortUrl)
    }

    @Test
    fun `get unknown code throws not found`() {
        assertThrows<NotFoundException> { service.get("nope123") }
    }

    @Test
    fun `resolve returns original url and counts the click`() {
        val created = service.create(UrlRequest("https://example.com/a"))
        assertEquals("https://example.com/a", service.resolve(created.shortCode))
        assertEquals(1L, service.get(created.shortCode).clickCount)
    }

    @Test
    fun `resolve expired url throws gone`() {
        repo.save(ShortUrl("expired", "https://example.com/old", Instant.now().minusSeconds(60)))
        assertThrows<GoneException> { service.resolve("expired") }
    }

    @Test
    fun `create with past expiry throws bad request`() {
        assertThrows<BadRequestException> {
            service.create(UrlRequest("https://example.com/a", Instant.now().minusSeconds(60)))
        }
    }

    @Test
    fun `delete then get throws not found`() {
        val created = service.create(UrlRequest("https://example.com/a"))
        service.delete(created.shortCode)
        assertThrows<NotFoundException> { service.get(created.shortCode) }
    }

    @Test
    fun `list returns all links`() {
        val a = service.create(UrlRequest("https://example.com/a"))
        val b = service.create(UrlRequest("https://example.com/b"))
        assertEquals(setOf(a.shortCode, b.shortCode), service.list().map { it.shortCode }.toSet())
    }

    @Test
    fun `update changes target and clears expiry but keeps the code`() {
        val created = service.create(UrlRequest("https://example.com/a", Instant.now().plusSeconds(3600)))
        val updated = service.update(created.shortCode, UrlRequest("https://example.com/b", null))
        assertEquals(created.shortCode, updated.shortCode)
        assertEquals("https://example.com/b", updated.originalUrl)
        assertNull(updated.expiresAt)
        assertEquals("https://example.com/b", service.resolve(created.shortCode))
    }

    @Test
    fun `update unknown code throws not found`() {
        assertThrows<NotFoundException> { service.update("nope123", UrlRequest("https://example.com/b")) }
    }

    @Test
    fun `update with past expiry throws bad request`() {
        val created = service.create(UrlRequest("https://example.com/a"))
        assertThrows<BadRequestException> {
            service.update(created.shortCode, UrlRequest("https://example.com/b", Instant.now().minusSeconds(60)))
        }
    }
}
