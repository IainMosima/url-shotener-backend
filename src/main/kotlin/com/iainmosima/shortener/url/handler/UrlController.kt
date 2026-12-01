package com.iainmosima.shortener.url.handler

import com.iainmosima.shortener.url.schema.UrlRequest
import com.iainmosima.shortener.url.schema.UrlResponse
import com.iainmosima.shortener.url.service.UrlService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.servlet.support.ServletUriComponentsBuilder

@RestController
@RequestMapping("/api/v1/urls")
class UrlController(private val service: UrlService) {
    @PostMapping
    fun create(@Valid @RequestBody req: UrlRequest): ResponseEntity<UrlResponse> {
        val created = service.create(req)
        val location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{code}").buildAndExpand(created.shortCode).toUri()
        return ResponseEntity.created(location).body(created)
    }

    @GetMapping
    fun list(): List<UrlResponse> = service.list()

    @GetMapping("/{code}")
    fun get(@PathVariable code: String): UrlResponse = service.get(code)

    @PutMapping("/{code}")
    fun update(@PathVariable code: String, @Valid @RequestBody req: UrlRequest): UrlResponse = service.update(code, req)

    @DeleteMapping("/{code}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable code: String) = service.delete(code)
}
