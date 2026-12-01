package com.iainmosima.shortener.url.schema

import com.iainmosima.shortener.url.entity.ShortUrl
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

data class UrlRequest(
    @field:NotBlank
    @field:Size(max = 2048)
    @field:Pattern(regexp = "^https?://\\S+$", message = "must be an http(s) URL")
    val originalUrl: String,
    val expiresAt: Instant? = null,
)

data class UrlResponse(
    val urlId: UUID,
    val shortCode: String,
    val shortUrl: String,
    val originalUrl: String,
    val clickCount: Long,
    val expiresAt: Instant?,
    val createdAt: Instant?,
    val updatedAt: Instant?,
)

fun ShortUrl.toResponse(baseUrl: String) = UrlResponse(
    urlId = requireNotNull(id),
    shortCode = shortCode,
    shortUrl = "${baseUrl.trimEnd('/')}/$shortCode",
    originalUrl = originalUrl,
    clickCount = clickCount,
    expiresAt = expiresAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
