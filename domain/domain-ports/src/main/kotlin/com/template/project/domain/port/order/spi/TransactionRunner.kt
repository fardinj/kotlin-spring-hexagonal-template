package com.template.project.domain.port.order.spi

interface TransactionRunner {
    fun <T> executeInTransaction(block: () -> T): T
}
