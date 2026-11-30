package com.template.project.infrastructure.persistence.order.write

import com.template.project.domain.model.order.Money
import com.template.project.domain.model.order.Order
import com.template.project.domain.model.order.OrderId
import com.template.project.domain.model.order.OrderLine
import com.template.project.domain.model.order.OrderStatus

fun Order.toJpaEntity(): OrderJpaEntity {
    val entity = OrderJpaEntity(
        id = id.value,
        customerId = customerId,
        status = status.name,
        currency = totalAmount.currency,
        totalAmount = totalAmount.amount,
        createdAt = createdAt,
        version = version,
    )
    lines.forEach { line ->
        entity.lines += OrderLineJpaEntity(
            order = entity,
            productId = line.productId,
            quantity = line.quantity,
            unitPrice = line.unitPrice.amount,
            currency = line.unitPrice.currency,
        )
    }
    return entity
}

fun OrderJpaEntity.toDomain(): Order = Order.reconstitute(
    id = OrderId(id),
    customerId = customerId,
    lines = lines.map { line ->
        OrderLine(
            productId = line.productId,
            quantity = line.quantity,
            unitPrice = Money(amount = line.unitPrice, currency = line.currency),
        )
    },
    status = OrderStatus.valueOf(status),
    createdAt = createdAt,
    version = version,
)
