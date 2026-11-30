package com.template.project.domain.model.order

import java.time.Instant

enum class OrderStatus {
    PENDING,
    PAID,
    CANCELLED,
}

class Order private constructor(
    val id: OrderId,
    val customerId: String,
    val lines: List<OrderLine>,
    status: OrderStatus,
    val createdAt: Instant,
    val version: Long,
) {
    var status: OrderStatus = status
        private set

    private val domainEvents = mutableListOf<OrderDomainEvent>()

    val totalAmount: Money
        get() = lines
            .map { it.subtotal() }
            .reduce { acc, money -> acc + money }
            .scaled()

    fun markPaid() {
        if (status != OrderStatus.PENDING) {
            throw InvalidOrderStateException("Cannot mark order ${id.value} as PAID from status $status")
        }
        status = OrderStatus.PAID
    }

    fun cancel() {
        if (status == OrderStatus.PAID) {
            throw InvalidOrderStateException("Cannot cancel already PAID order ${id.value}")
        }
        status = OrderStatus.CANCELLED
    }

    fun pullDomainEvents(): List<OrderDomainEvent> {
        val events = domainEvents.toList()
        domainEvents.clear()
        return events
    }

    companion object {
        fun place(
            customerId: String,
            lines: List<OrderLine>,
            now: Instant = Instant.now(),
        ): Order {
            if (customerId.isBlank()) {
                throw InvalidOrderException("Customer ID must not be blank")
            }
            if (lines.isEmpty()) {
                throw InvalidOrderException("Order must contain at least one line item")
            }
            val order = Order(
                id = OrderId.generate(),
                customerId = customerId,
                lines = lines,
                status = OrderStatus.PENDING,
                createdAt = now,
                version = 0L,
            )
            order.domainEvents += OrderPlacedEvent(
                orderId = order.id,
                customerId = order.customerId,
                totalAmount = order.totalAmount,
                occurredAt = now,
            )
            return order
        }

        fun reconstitute(
            id: OrderId,
            customerId: String,
            lines: List<OrderLine>,
            status: OrderStatus,
            createdAt: Instant,
            version: Long,
        ): Order = Order(
            id = id,
            customerId = customerId,
            lines = lines,
            status = status,
            createdAt = createdAt,
            version = version,
        )
    }
}
