package com.template.project.domain.model.order

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.math.BigDecimal
import kotlin.test.assertEquals
import kotlin.test.assertIs

class OrderTest {

    @Test
    fun `place creates pending order and records OrderPlacedEvent`() {
        val order = Order.place(
            customerId = "cust-123",
            lines = listOf(
                OrderLine("sku-1", 2, Money(BigDecimal("10.00"), "USD")),
                OrderLine("sku-2", 1, Money(BigDecimal("5.50"), "USD")),
            ),
        )

        assertEquals(OrderStatus.PENDING, order.status)
        assertEquals(BigDecimal("25.50"), order.totalAmount.amount)

        val events = order.pullDomainEvents()
        assertEquals(1, events.size)
        val event = assertIs<OrderPlacedEvent>(events.first())
        assertEquals(order.id, event.orderId)
        assertEquals(0, order.pullDomainEvents().size)
    }

    @Test
    fun `place rejects empty lines`() {
        assertThrows<InvalidOrderException> {
            Order.place(customerId = "cust-123", lines = emptyList())
        }
    }

    @Test
    fun `cannot cancel already paid order`() {
        val order = Order.place(
            customerId = "cust-123",
            lines = listOf(OrderLine("sku-1", 1, Money(BigDecimal("10.00")))),
        )
        order.markPaid()

        assertThrows<InvalidOrderStateException> {
            order.cancel()
        }
    }

    @Test
    fun `adding money with different currencies throws InvalidOrderException`() {
        val usd = Money(BigDecimal("10.00"), "USD")
        val eur = Money(BigDecimal("5.00"), "EUR")

        assertThrows<InvalidOrderException> {
            usd + eur
        }
    }
}
