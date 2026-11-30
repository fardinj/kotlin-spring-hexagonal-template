package com.template.project.infrastructure.persistence.order.write

import com.template.project.domain.model.order.Order
import com.template.project.domain.model.order.OrderId
import com.template.project.domain.port.order.spi.OrderRepository
import org.springframework.stereotype.Repository

@Repository
class JpaOrderRepositoryAdapter(
    private val jpaRepository: OrderJpaRepository,
) : OrderRepository {

    override fun save(order: Order): Order =
        jpaRepository.save(order.toJpaEntity()).toDomain()

    override fun findById(id: OrderId): Order? =
        jpaRepository.findById(id.value).orElse(null)?.toDomain()
}
