package com.template.project.infrastructure.messaging.order.mapper

import com.template.project.domain.model.order.OrderPlacedEvent
import com.template.project.infrastructure.messaging.order.contract.OrderPlacedV1Event
import java.util.UUID

fun OrderPlacedEvent.toIntegrationEvent(eventId: UUID = UUID.randomUUID()): OrderPlacedV1Event =
    OrderPlacedV1Event(
        eventId = eventId.toString(),
        orderId = orderId.value.toString(),
        customerId = customerId,
        totalAmount = totalAmount.amount,
        currency = totalAmount.currency,
        occurredAt = occurredAt,
    )
