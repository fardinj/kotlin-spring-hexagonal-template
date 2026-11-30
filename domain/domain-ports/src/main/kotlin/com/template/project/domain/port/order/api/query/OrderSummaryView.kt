package com.template.project.domain.port.order.api.query

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class OrderSummaryView(
    val orderId: UUID,
    val customerId: String,
    val status: String,
    val totalAmount: BigDecimal,
    val currency: String,
    val lineCount: Int,
    val createdAt: Instant,
)
