package com.iainmosima.shortener.url.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.SoftDelete
import org.hibernate.annotations.UpdateTimestamp
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "urls")
@SoftDelete(columnName = "is_deleted")
class ShortUrl(
    shortCode: String,
    originalUrl: String,
    expiresAt: Instant? = null,
) {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "url_id")
    var id: UUID? = null
        protected set

    @Column(name = "short_code", nullable = false, unique = true, length = 10)
    var shortCode: String = shortCode
        protected set

    @Column(name = "original_url", nullable = false, columnDefinition = "TEXT")
    var originalUrl: String = originalUrl
        protected set

    // Incremented atomically in SQL (UrlRepository.incrementClicks), never in memory.
    @Column(name = "click_count", nullable = false)
    var clickCount: Long = 0
        protected set

    @Column(name = "expires_at")
    var expiresAt: Instant? = expiresAt
        protected set

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    var createdAt: Instant? = null
        protected set

    @UpdateTimestamp
    @Column(name = "updated_at")
    var updatedAt: Instant? = null
        protected set

    fun update(originalUrl: String, expiresAt: Instant?) {
        this.originalUrl = originalUrl
        this.expiresAt = expiresAt
    }

    fun isExpired(now: Instant = Instant.now()): Boolean = expiresAt?.isBefore(now) == true
}
