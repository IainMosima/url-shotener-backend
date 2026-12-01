package com.iainmosima.shortener.url.service

import com.iainmosima.shortener.common.BadRequestException
import com.iainmosima.shortener.common.GoneException
import com.iainmosima.shortener.common.NotFoundException
import com.iainmosima.shortener.url.entity.ShortUrl
import com.iainmosima.shortener.url.repository.UrlRepository
import com.iainmosima.shortener.url.schema.UrlRequest
import com.iainmosima.shortener.url.schema.UrlResponse
import com.iainmosima.shortener.url.schema.toResponse
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.SecureRandom
import java.time.Instant

@Service
class UrlService(
    private val repo: UrlRepository,
    @Value("\${shortener.base-url}") private val baseUrl: String,
) {
    fun create(req: UrlRequest): UrlResponse {
        requireFutureExpiry(req.expiresAt)
        val code = generateSequence { randomCode() }
            .take(MAX_ATTEMPTS)
            .firstOrNull { !repo.existsByCode(it) }
            ?: throw IllegalStateException("Could not generate a unique short code after $MAX_ATTEMPTS attempts")
        return repo.save(ShortUrl(code, req.originalUrl.trim(), req.expiresAt)).toResponse(baseUrl)
    }

    fun list(): List<UrlResponse> = repo.findAll().map { it.toResponse(baseUrl) }

    @Transactional
    fun update(code: String, req: UrlRequest): UrlResponse {
        requireFutureExpiry(req.expiresAt)
        val url = find(code)
        url.update(req.originalUrl.trim(), req.expiresAt)
        return repo.save(url).toResponse(baseUrl)
    }

    fun get(code: String): UrlResponse = find(code).toResponse(baseUrl)

    @Transactional
    fun resolve(code: String): String {
        val url = find(code)
        if (url.isExpired()) throw GoneException("Short URL $code has expired")
        repo.incrementClicks(url.id!!)
        return url.originalUrl
    }

    @Transactional
    fun delete(code: String) {
        repo.delete(find(code))
    }

    private fun requireFutureExpiry(expiresAt: Instant?) {
        if (expiresAt != null && !expiresAt.isAfter(Instant.now())) {
            throw BadRequestException("expires_at must be in the future")
        }
    }

    private fun find(code: String): ShortUrl =
        repo.findByCode(code) ?: throw NotFoundException("Short URL", code)

    companion object {
        const val CODE_LENGTH = 7
        private const val MAX_ATTEMPTS = 5
        private const val ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"
        private val random = SecureRandom()

        private fun randomCode(): String =
            String(CharArray(CODE_LENGTH) { ALPHABET[random.nextInt(ALPHABET.length)] })
    }
}
