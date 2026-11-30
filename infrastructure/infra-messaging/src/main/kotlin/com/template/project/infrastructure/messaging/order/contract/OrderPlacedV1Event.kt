package com.template.project.infrastructure.messaging.order.contract

import java.math.BigDecimal
import java.time.Instant

data class OrderPlacedV1Event(
    val eventId: String,
    val orderId: String,
    val customerId: String,
    val totalAmount: BigDecimal,
    val currency: String,
    val occurredAt: Instant,
)
