package com.iainmosima.shortener.url.infrastructure

import com.iainmosima.shortener.url.entity.ShortUrl
import com.iainmosima.shortener.url.repository.UrlRepository
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.util.UUID

interface UrlJpaRepository : JpaRepository<ShortUrl, UUID> {
    fun findAllByOrderByCreatedAtDesc(): List<ShortUrl>
    fun findByShortCode(code: String): ShortUrl?
    fun existsByShortCode(code: String): Boolean

    @Modifying
    @Query("update ShortUrl u set u.clickCount = u.clickCount + 1 where u.id = :id")
    fun incrementClicks(@Param("id") id: UUID): Int
}

@Repository
class UrlRepositoryImpl(
    private val jpa: UrlJpaRepository,
) : UrlRepository {
    // flush so @UpdateTimestamp is set before we build the response
    override fun save(url: ShortUrl): ShortUrl = jpa.saveAndFlush(url)

    // ponytail: unbounded list; add Pageable when link count gets large
    override fun findAll(): List<ShortUrl> = jpa.findAllByOrderByCreatedAtDesc()

    override fun findByCode(code: String): ShortUrl? = jpa.findByShortCode(code)

    override fun existsByCode(code: String): Boolean = jpa.existsByShortCode(code)

    override fun incrementClicks(id: UUID) {
        jpa.incrementClicks(id)
    }

    override fun delete(url: ShortUrl) = jpa.delete(url)
}
