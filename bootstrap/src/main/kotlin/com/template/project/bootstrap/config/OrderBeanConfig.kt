package com.template.project.bootstrap.config

import com.template.project.domain.port.order.api.command.MarkOrderPaid
import com.template.project.domain.port.order.api.command.PlaceOrder
import com.template.project.domain.port.order.api.query.GetOrderSummary
import com.template.project.domain.port.order.spi.DomainEventOutbox
import com.template.project.domain.port.order.spi.OrderReadRepository
import com.template.project.domain.port.order.spi.OrderRepository
import com.template.project.domain.port.order.spi.PaymentGateway
import com.template.project.domain.port.order.spi.TransactionRunner
import com.template.project.domain.usecase.order.command.MarkOrderPaidHandler
import com.template.project.domain.usecase.order.command.PlaceOrderHandler
import com.template.project.domain.usecase.order.query.GetOrderSummaryHandler
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class OrderBeanConfig {

    @Bean
    fun placeOrder(
        orderRepository: OrderRepository,
        paymentGateway: PaymentGateway,
        domainEventOutbox: DomainEventOutbox,
        transactionRunner: TransactionRunner,
    ): PlaceOrder = PlaceOrderHandler(
        orderRepository = orderRepository,
        paymentGateway = paymentGateway,
        domainEventOutbox = domainEventOutbox,
        transactionRunner = transactionRunner,
    )

    @Bean
    fun markOrderPaid(
        orderRepository: OrderRepository,
        transactionRunner: TransactionRunner,
    ): MarkOrderPaid = MarkOrderPaidHandler(
        orderRepository = orderRepository,
        transactionRunner = transactionRunner,
    )

    @Bean
    fun getOrderSummary(
        orderReadRepository: OrderReadRepository,
    ): GetOrderSummary = GetOrderSummaryHandler(
        orderReadRepository = orderReadRepository,
    )
}
