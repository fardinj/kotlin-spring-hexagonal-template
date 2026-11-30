package com.template.project.infrastructure.persistence.order.read

import com.template.project.domain.model.order.OrderId
import com.template.project.domain.port.order.api.query.OrderSummaryView
import com.template.project.domain.port.order.spi.OrderReadRepository
import org.jooq.DSLContext
import org.jooq.impl.DSL
import org.springframework.stereotype.Repository
import java.math.BigDecimal
import java.time.Instant
import java.time.OffsetDateTime
import java.util.UUID

@Repository
class JooqOrderReadAdapter(
    private val dsl: DSLContext,
) : OrderReadRepository {

    override fun findSummaryById(id: OrderId): OrderSummaryView? {
        val orders = DSL.table("orders").`as`("o")
        val lines = DSL.table("order_lines").`as`("l")

        val oId = DSL.field("o.id", UUID::class.java)
        val oCustomerId = DSL.field("o.customer_id", String::class.java)
        val oStatus = DSL.field("o.status", String::class.java)
        val oTotalAmount = DSL.field("o.total_amount", BigDecimal::class.java)
        val oCurrency = DSL.field("o.currency", String::class.java)
        val oCreatedAt = DSL.field("o.created_at", OffsetDateTime::class.java)
        val lId = DSL.field("l.id", UUID::class.java)
        val lOrderId = DSL.field("l.order_id", UUID::class.java)

        val record = dsl
            .select(
                oId,
                oCustomerId,
                oStatus,
                oTotalAmount,
                oCurrency,
                DSL.count(lId).`as`("line_count"),
                oCreatedAt,
            )
            .from(orders)
            .leftJoin(lines).on(lOrderId.eq(oId))
            .where(oId.eq(id.value))
            .groupBy(oId, oCustomerId, oStatus, oTotalAmount, oCurrency, oCreatedAt)
            .fetchOne()
            ?: return null

        return OrderSummaryView(
            orderId = record.get(oId),
            customerId = record.get(oCustomerId),
            status = record.get(oStatus),
            totalAmount = record.get(oTotalAmount),
            currency = record.get(oCurrency),
            lineCount = record.get("line_count", Int::class.java),
            createdAt = record.get(oCreatedAt)?.toInstant() ?: Instant.EPOCH,
        )
    }
}
