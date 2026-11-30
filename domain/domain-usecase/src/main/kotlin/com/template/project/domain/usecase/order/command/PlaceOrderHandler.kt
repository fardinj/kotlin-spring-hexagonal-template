package com.template.project.domain.usecase.order.command

import com.template.project.domain.model.order.InvalidOrderStateException
import com.template.project.domain.model.order.Order
import com.template.project.domain.model.order.OrderId
import com.template.project.domain.model.order.OrderLine
import com.template.project.domain.port.order.api.command.PlaceOrder
import com.template.project.domain.port.order.api.command.PlaceOrderCommand
import com.template.project.domain.port.order.spi.DomainEventOutbox
import com.template.project.domain.port.order.spi.OrderRepository
import com.template.project.domain.port.order.spi.PaymentGateway
import com.template.project.domain.port.order.spi.TransactionRunner

class PlaceOrderHandler(
    private val orderRepository: OrderRepository,
    private val paymentGateway: PaymentGateway,
    private val domainEventOutbox: DomainEventOutbox,
    private val transactionRunner: TransactionRunner,
) : PlaceOrder {

    override fun execute(command: PlaceOrderCommand): OrderId {
        val order = Order.place(
            customerId = command.customerId,
            lines = command.lines.map { line ->
                OrderLine(
                    productId = line.productId,
                    quantity = line.quantity,
                    unitPrice = line.unitPrice,
                )
            },
        )

        // Call external payment gateway outside the DB transaction to avoid holding connections open.
        val authResult = paymentGateway.authorize(
            orderId = order.id,
            customerId = order.customerId,
            amount = order.totalAmount,
        )
        if (!authResult.authorized) {
            throw InvalidOrderStateException(
                "Payment authorization failed for order ${order.id.value}: ${authResult.failureReason ?: "unknown"}"
            )
        }

        val events = order.pullDomainEvents()
        return transactionRunner.executeInTransaction {
            val saved = orderRepository.save(order)
            domainEventOutbox.recordAll(events)
            saved.id
        }
    }
}
