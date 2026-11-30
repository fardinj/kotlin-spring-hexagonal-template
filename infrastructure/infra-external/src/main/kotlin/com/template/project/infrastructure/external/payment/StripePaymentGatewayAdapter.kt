package com.template.project.infrastructure.external.payment

import com.template.project.domain.model.order.Money
import com.template.project.domain.model.order.OrderId
import com.template.project.domain.port.order.spi.PaymentAuthorizationResult
import com.template.project.domain.port.order.spi.PaymentGateway
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class StripePaymentGatewayAdapter(
    @Value("\${app.external.payment.enabled:false}")
    private val enabled: Boolean,
) : PaymentGateway {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun authorize(
        orderId: OrderId,
        customerId: String,
        amount: Money,
    ): PaymentAuthorizationResult {
        if (!enabled) {
            log.info(
                "Payment gateway stub: auto-authorizing orderId={}, customerId={}, amount={} {}",
                orderId.value,
                customerId,
                amount.amount,
                amount.currency,
            )
            return PaymentAuthorizationResult(
                authorized = true,
                transactionReference = "stub-${UUID.randomUUID()}",
            )
        }

        // Replace with real RestClient HTTP call when integrating with your payment provider.
        throw UnsupportedOperationException("Configure RestClient call for live payment provider")
    }
}
