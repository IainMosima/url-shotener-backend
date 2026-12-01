package com.iainmosima.shortener.url.repository

import com.iainmosima.shortener.url.entity.ShortUrl
import java.util.UUID

interface UrlRepository {
    fun save(url: ShortUrl): ShortUrl
    fun findAll(): List<ShortUrl>
    fun findByCode(code: String): ShortUrl?
    fun existsByCode(code: String): Boolean
    fun incrementClicks(id: UUID)
    fun delete(url: ShortUrl)
}
