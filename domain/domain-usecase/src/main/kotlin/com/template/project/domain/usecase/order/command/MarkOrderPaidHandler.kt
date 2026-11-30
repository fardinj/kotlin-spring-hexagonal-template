package com.template.project.domain.usecase.order.command

import com.template.project.domain.model.order.OrderNotFoundException
import com.template.project.domain.port.order.api.command.MarkOrderPaid
import com.template.project.domain.port.order.api.command.MarkOrderPaidCommand
import com.template.project.domain.port.order.spi.OrderRepository
import com.template.project.domain.port.order.spi.TransactionRunner

class MarkOrderPaidHandler(
    private val orderRepository: OrderRepository,
    private val transactionRunner: TransactionRunner,
) : MarkOrderPaid {

    override fun execute(command: MarkOrderPaidCommand) {
        transactionRunner.executeInTransaction {
            val order = orderRepository.findById(command.orderId)
                ?: throw OrderNotFoundException(command.orderId)
            order.markPaid()
            orderRepository.save(order)
        }
    }
}
