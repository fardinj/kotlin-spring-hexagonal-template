package com.template.project.domain.model.order

sealed class OrderDomainException(message: String) : RuntimeException(message)

class InvalidOrderException(message: String) : OrderDomainException(message)

class OrderNotFoundException(orderId: OrderId) :
    OrderDomainException("Order not found: ${orderId.value}")

class InvalidOrderStateException(message: String) : OrderDomainException(message)
