package com.template.project.application.messaging.order.dto

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import java.time.Instant

data class PaymentCapturedV1Event(
    @field:NotBlank
    val eventId: String,

    @field:NotBlank
    val orderId: String,

    @field:NotNull
    val occurredAt: Instant,
)
