package com.template.project.domain.port.order.spi

import com.template.project.domain.model.order.OrderDomainEvent

interface DomainEventOutbox {
    fun recordAll(events: List<OrderDomainEvent>)
}
