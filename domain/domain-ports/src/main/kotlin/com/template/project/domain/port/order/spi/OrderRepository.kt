package com.template.project.domain.port.order.spi

import com.template.project.domain.model.order.Order
import com.template.project.domain.model.order.OrderId

interface OrderRepository {
    fun save(order: Order): Order
    fun findById(id: OrderId): Order?
}
