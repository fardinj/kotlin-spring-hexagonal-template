package com.template.project.domain.port.order.api.command

import com.template.project.domain.model.order.OrderId

data class MarkOrderPaidCommand(
    val orderId: OrderId,
)

interface MarkOrderPaid {
    fun execute(command: MarkOrderPaidCommand)
}
