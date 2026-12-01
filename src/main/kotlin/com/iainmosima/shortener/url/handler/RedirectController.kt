package com.iainmosima.shortener.url.handler

import com.iainmosima.shortener.url.service.UrlService
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RestController
import java.net.URI

@RestController
class RedirectController(private val service: UrlService) {
    @GetMapping("/{code:[0-9A-Za-z]{7}}")
    fun redirect(@PathVariable code: String): ResponseEntity<Void> =
        ResponseEntity.status(HttpStatus.FOUND).location(URI.create(service.resolve(code))).build()
}
