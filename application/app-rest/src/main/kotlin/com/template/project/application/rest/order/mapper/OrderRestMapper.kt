package com.template.project.application.rest.order.mapper

import com.template.project.application.rest.order.dto.OrderSummaryResponse
import com.template.project.application.rest.order.dto.PlaceOrderRequest
import com.template.project.domain.model.order.Money
import com.template.project.domain.port.order.api.command.PlaceOrderCommand
import com.template.project.domain.port.order.api.query.OrderSummaryView

fun PlaceOrderRequest.toCommand(): PlaceOrderCommand = PlaceOrderCommand(
    customerId = customerId,
    lines = lines.map { line ->
        PlaceOrderCommand.OrderLineInput(
            productId = line.productId,
            quantity = line.quantity,
            unitPrice = Money(amount = line.unitPrice, currency = line.currency),
        )
    },
)

fun OrderSummaryView.toResponse(): OrderSummaryResponse = OrderSummaryResponse(
    orderId = orderId,
    customerId = customerId,
    status = status,
    totalAmount = totalAmount,
    currency = currency,
    lineCount = lineCount,
    createdAt = createdAt,
)
