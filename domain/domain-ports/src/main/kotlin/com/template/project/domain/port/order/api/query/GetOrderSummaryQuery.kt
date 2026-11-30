package com.template.project.domain.port.order.api.query

import com.template.project.domain.model.order.OrderId

data class GetOrderSummaryQuery(
    val orderId: OrderId,
)
