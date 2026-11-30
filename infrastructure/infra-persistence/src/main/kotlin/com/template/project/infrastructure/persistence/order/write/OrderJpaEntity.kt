package com.template.project.infrastructure.persistence.order.write

import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.OneToMany
import jakarta.persistence.Table
import jakarta.persistence.Version
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "orders")
class OrderJpaEntity(
    @Id
    val id: UUID,

    @Column(name = "customer_id", nullable = false, length = 100)
    val customerId: String,

    @Column(name = "status", nullable = false, length = 30)
    var status: String,

    @Column(name = "currency", nullable = false, length = 3)
    val currency: String,

    @Column(name = "total_amount", nullable = false, precision = 19, scale = 2)
    var totalAmount: BigDecimal,

    @Column(name = "created_at", nullable = false)
    val createdAt: Instant,

    @Version
    @Column(name = "version", nullable = false)
    var version: Long = 0L,

    @OneToMany(mappedBy = "order", cascade = [CascadeType.ALL], orphanRemoval = true, fetch = FetchType.EAGER)
    val lines: MutableList<OrderLineJpaEntity> = mutableListOf(),
)

@Entity
@Table(name = "order_lines")
class OrderLineJpaEntity(
    @Id
    val id: UUID = UUID.randomUUID(),

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    val order: OrderJpaEntity,

    @Column(name = "product_id", nullable = false, length = 100)
    val productId: String,

    @Column(name = "quantity", nullable = false)
    val quantity: Int,

    @Column(name = "unit_price", nullable = false, precision = 19, scale = 2)
    val unitPrice: BigDecimal,

    @Column(name = "currency", nullable = false, length = 3)
    val currency: String,
)
