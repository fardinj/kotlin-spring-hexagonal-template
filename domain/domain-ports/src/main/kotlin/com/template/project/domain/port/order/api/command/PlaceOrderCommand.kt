package com.template.project.domain.port.order.api.command

import com.template.project.domain.model.order.Money

data class PlaceOrderCommand(
    val customerId: String,
    val lines: List<OrderLineInput>,
) {
    data class OrderLineInput(
        val productId: String,
        val quantity: Int,
        val unitPrice: Money,
    )
}
