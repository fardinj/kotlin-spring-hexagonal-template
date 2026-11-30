package com.template.project.domain.usecase.order.command

import com.template.project.domain.model.order.InvalidOrderStateException
import com.template.project.domain.model.order.Money
import com.template.project.domain.model.order.Order
import com.template.project.domain.model.order.OrderDomainEvent
import com.template.project.domain.model.order.OrderId
import com.template.project.domain.model.order.OrderPlacedEvent
import com.template.project.domain.port.order.api.command.PlaceOrderCommand
import com.template.project.domain.port.order.spi.DomainEventOutbox
import com.template.project.domain.port.order.spi.OrderRepository
import com.template.project.domain.port.order.spi.PaymentAuthorizationResult
import com.template.project.domain.port.order.spi.PaymentGateway
import com.template.project.domain.port.order.spi.TransactionRunner
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.math.BigDecimal
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class PlaceOrderHandlerTest {

    private val savedOrders = mutableMapOf<OrderId, Order>()
    private val recordedEvents = mutableListOf<OrderDomainEvent>()

    private val fakeRepo = object : OrderRepository {
        override fun save(order: Order): Order {
            savedOrders[order.id] = order
            return order
        }

        override fun findById(id: OrderId): Order? = savedOrders[id]
    }

    private val fakeOutbox = object : DomainEventOutbox {
        override fun recordAll(events: List<OrderDomainEvent>) {
            recordedEvents += events
        }
    }

    private val directTx = object : TransactionRunner {
        override fun <T> executeInTransaction(block: () -> T): T = block()
    }

    @Test
    fun `places order and records outbox event when payment is authorized`() {
        val gateway = object : PaymentGateway {
            override fun authorize(orderId: OrderId, customerId: String, amount: Money) =
                PaymentAuthorizationResult(authorized = true, transactionReference = "tx-1")
        }
        val handler = PlaceOrderHandler(fakeRepo, gateway, fakeOutbox, directTx)

        val orderId = handler.execute(
            PlaceOrderCommand(
                customerId = "cust-1",
                lines = listOf(PlaceOrderCommand.OrderLineInput("sku-1", 2, Money(BigDecimal("12.00")))),
            )
        )

        assertNotNull(savedOrders[orderId])
        assertEquals(1, recordedEvents.size)
        assertEquals(orderId, (recordedEvents.first() as OrderPlacedEvent).orderId)
    }

    @Test
    fun `does not persist order when payment authorization fails`() {
        val gateway = object : PaymentGateway {
            override fun authorize(orderId: OrderId, customerId: String, amount: Money) =
                PaymentAuthorizationResult(authorized = false, failureReason = "Insufficient funds")
        }
        val handler = PlaceOrderHandler(fakeRepo, gateway, fakeOutbox, directTx)

        assertThrows<InvalidOrderStateException> {
            handler.execute(
                PlaceOrderCommand(
                    customerId = "cust-1",
                    lines = listOf(PlaceOrderCommand.OrderLineInput("sku-1", 1, Money(BigDecimal("12.00")))),
                )
            )
        }
        assertEquals(0, savedOrders.size)
        assertEquals(0, recordedEvents.size)
    }
}
