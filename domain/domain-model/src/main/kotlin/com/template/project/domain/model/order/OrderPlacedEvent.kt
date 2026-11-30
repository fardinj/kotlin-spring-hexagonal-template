package com.template.project.domain.model.order

import java.time.Instant

sealed interface OrderDomainEvent {
    val orderId: OrderId
    val occurredAt: Instant
}

data class OrderPlacedEvent(
    override val orderId: OrderId,
    val customerId: String,
    val totalAmount: Money,
    override val occurredAt: Instant,
) : OrderDomainEvent
