package com.template.project.domain.port.order.spi

import com.template.project.domain.model.order.OrderId
import com.template.project.domain.port.order.api.query.OrderSummaryView

interface OrderReadRepository {
    fun findSummaryById(id: OrderId): OrderSummaryView?
}
