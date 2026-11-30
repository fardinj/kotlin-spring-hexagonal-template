package com.template.project.infrastructure.messaging.order

import com.fasterxml.jackson.databind.ObjectMapper
import com.template.project.domain.model.order.OrderDomainEvent
import com.template.project.domain.model.order.OrderPlacedEvent
import com.template.project.domain.port.order.spi.DomainEventOutbox
import com.template.project.infrastructure.messaging.order.mapper.toIntegrationEvent
import com.template.project.infrastructure.persistence.outbox.OutboxMessageEntity
import com.template.project.infrastructure.persistence.outbox.OutboxMessageJpaRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class OutboxDomainEventAdapter(
    private val outboxRepository: OutboxMessageJpaRepository,
    private val objectMapper: ObjectMapper,
    @Value("\${app.kafka.topics.order-placed:order.placed.v1}")
    private val orderPlacedTopic: String,
) : DomainEventOutbox {

    override fun recordAll(events: List<OrderDomainEvent>) {
        if (events.isEmpty()) return

        val entities = events.map { event ->
            when (event) {
                is OrderPlacedEvent -> {
                    val eventId = UUID.randomUUID()
                    val integrationEvent = event.toIntegrationEvent(eventId)
                    OutboxMessageEntity(
                        id = eventId,
                        aggregateType = "Order",
                        aggregateId = event.orderId.value.toString(),
                        eventType = "OrderPlacedV1Event",
                        topic = orderPlacedTopic,
                        payload = objectMapper.writeValueAsString(integrationEvent),
                        createdAt = event.occurredAt,
                    )
                }
            }
        }
        outboxRepository.saveAll(entities)
    }
}
