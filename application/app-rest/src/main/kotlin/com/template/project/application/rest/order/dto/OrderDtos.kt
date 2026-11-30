package com.template.project.application.rest.order.dto

import jakarta.validation.Valid
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class PlaceOrderRequest(
    @field:NotBlank
    val customerId: String,

    @field:NotEmpty
    @field:Valid
    val lines: List<OrderLineRequest>,
) {
    data class OrderLineRequest(
        @field:NotBlank
        val productId: String,

        @field:Min(1)
        val quantity: Int,

        @field:DecimalMin("0.00")
        val unitPrice: BigDecimal,

        @field:Size(min = 3, max = 3)
        val currency: String = "USD",
    )
}

data class PlaceOrderResponse(
    val orderId: UUID,
)

data class OrderSummaryResponse(
    val orderId: UUID,
    val customerId: String,
    val status: String,
    val totalAmount: BigDecimal,
    val currency: String,
    val lineCount: Int,
    val createdAt: Instant,
)
