package com.iainmosima.shortener.common

class NotFoundException(resource: String, key: Any) : RuntimeException("$resource with id: $key not found")
class GoneException(message: String) : RuntimeException(message)
class BadRequestException(message: String) : RuntimeException(message)
