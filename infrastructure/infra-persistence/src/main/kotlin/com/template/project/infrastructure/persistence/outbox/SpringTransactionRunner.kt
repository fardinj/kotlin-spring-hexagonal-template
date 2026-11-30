package com.template.project.infrastructure.persistence.outbox

import com.template.project.domain.port.order.spi.TransactionRunner
import org.springframework.stereotype.Component
import org.springframework.transaction.support.TransactionTemplate

@Component
class SpringTransactionRunner(
    private val transactionTemplate: TransactionTemplate,
) : TransactionRunner {

    override fun <T> executeInTransaction(block: () -> T): T =
        transactionTemplate.execute { block() }
            ?: throw IllegalStateException("TransactionTemplate returned null unexpectedly")
}
