package com.template.project.domain.port.order.spi

import com.template.project.domain.model.order.Money
import com.template.project.domain.model.order.OrderId

interface PaymentGateway {
    fun authorize(orderId: OrderId, customerId: String, amount: Money): PaymentAuthorizationResult
}

data class PaymentAuthorizationResult(
    val authorized: Boolean,
    val transactionReference: String? = null,
    val failureReason: String? = null,
)
