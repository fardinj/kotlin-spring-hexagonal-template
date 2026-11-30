package com.template.project.application.messaging.order

import com.fasterxml.jackson.databind.ObjectMapper
import com.template.project.application.messaging.order.dto.PaymentCapturedV1Event
import com.template.project.domain.model.order.OrderId
import com.template.project.domain.port.order.api.command.MarkOrderPaid
import com.template.project.domain.port.order.api.command.MarkOrderPaidCommand
import jakarta.validation.ConstraintViolationException
import jakarta.validation.Validator
import org.slf4j.LoggerFactory
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Component

@Component
class PaymentCapturedConsumer(
    private val markOrderPaid: MarkOrderPaid,
    private val objectMapper: ObjectMapper,
    private val validator: Validator,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @KafkaListener(
        topics = ["\${app.kafka.topics.payment-captured:payment.captured.v1}"],
        groupId = "\${spring.application.name}",
    )
    fun onMessage(payload: String) {
        val event = objectMapper.readValue(payload, PaymentCapturedV1Event::class.java)
        val violations = validator.validate(event)
        if (violations.isNotEmpty()) {
            throw ConstraintViolationException("Invalid PaymentCapturedV1Event", violations)
        }
        log.info("Received PaymentCapturedV1Event for orderId={}", event.orderId)
        markOrderPaid.execute(MarkOrderPaidCommand(OrderId.fromString(event.orderId)))
    }
}
