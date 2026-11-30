package com.template.project.domain.model.order

data class OrderLine(
    val productId: String,
    val quantity: Int,
    val unitPrice: Money,
) {
    init {
        if (productId.isBlank()) {
            throw InvalidOrderException("Product ID must not be blank")
        }
        if (quantity <= 0) {
            throw InvalidOrderException("Order line quantity must be positive, got $quantity")
        }
    }

    fun subtotal(): Money = unitPrice * quantity
}
