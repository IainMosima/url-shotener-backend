package com.iainmosima.shortener

import com.iainmosima.shortener.url.entity.ShortUrl
import com.iainmosima.shortener.url.repository.UrlRepository
import java.util.UUID

// In-memory repository for unit tests. Ids are set by reflection, like JPA does.
private fun assignId(entity: Any) {
    val field = entity.javaClass.getDeclaredField("id").apply { isAccessible = true }
    if (field.get(entity) == null) field.set(entity, UUID.randomUUID())
}

class FakeUrlRepository : UrlRepository {
    val rows = mutableMapOf<UUID, ShortUrl>()
    override fun save(url: ShortUrl): ShortUrl { assignId(url); rows[url.id!!] = url; return url }
    override fun findAll() = rows.values.sortedByDescending { it.createdAt }
    override fun findByCode(code: String) = rows.values.find { it.shortCode == code }
    override fun existsByCode(code: String) = findByCode(code) != null
    override fun incrementClicks(id: UUID) {
        val url = rows[id] ?: return
        val field = ShortUrl::class.java.getDeclaredField("clickCount").apply { isAccessible = true }
        field.setLong(url, field.getLong(url) + 1)
    }
    override fun delete(url: ShortUrl) { rows.remove(url.id) }
}
