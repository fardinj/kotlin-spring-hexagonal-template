package com.template.project.domain.port.order.api.command

import com.template.project.domain.model.order.OrderId

interface PlaceOrder {
    fun execute(command: PlaceOrderCommand): OrderId
}
