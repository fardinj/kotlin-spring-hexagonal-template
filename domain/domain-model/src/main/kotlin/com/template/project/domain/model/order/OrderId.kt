package com.template.project.domain.model.order

import java.util.UUID

@JvmInline
value class OrderId(val value: UUID) {
    companion object {
        fun generate(): OrderId = OrderId(UUID.randomUUID())

        fun fromString(raw: String): OrderId = try {
            OrderId(UUID.fromString(raw))
        } catch (ex: IllegalArgumentException) {
            throw InvalidOrderException("Invalid OrderId format: '$raw'")
        }
    }
}
