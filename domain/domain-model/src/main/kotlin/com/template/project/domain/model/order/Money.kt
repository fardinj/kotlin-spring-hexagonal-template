package com.template.project.domain.model.order

import java.math.BigDecimal
import java.math.RoundingMode

data class Money(
    val amount: BigDecimal,
    val currency: String = "USD",
) {
    init {
        if (amount < BigDecimal.ZERO) {
            throw InvalidOrderException("Money amount must be non-negative, got $amount")
        }
        if (currency.isBlank() || currency.length != 3) {
            throw InvalidOrderException("Currency must be a 3-letter ISO code, got '$currency'")
        }
    }

    operator fun plus(other: Money): Money {
        if (currency != other.currency) {
            throw InvalidOrderException("Currency mismatch: $currency vs ${other.currency}")
        }
        return Money(amount.add(other.amount), currency)
    }

    operator fun times(quantity: Int): Money {
        if (quantity < 0) {
            throw InvalidOrderException("Quantity multiplier must be non-negative, got $quantity")
        }
        return Money(amount.multiply(BigDecimal(quantity)), currency)
    }

    fun scaled(): Money = copy(amount = amount.setScale(2, RoundingMode.HALF_UP))

    companion object {
        fun zero(currency: String = "USD"): Money = Money(BigDecimal.ZERO.setScale(2), currency)
    }
}
