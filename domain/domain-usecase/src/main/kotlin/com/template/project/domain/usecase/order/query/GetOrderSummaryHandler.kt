package com.template.project.domain.usecase.order.query

import com.template.project.domain.model.order.OrderNotFoundException
import com.template.project.domain.port.order.api.query.GetOrderSummary
import com.template.project.domain.port.order.api.query.GetOrderSummaryQuery
import com.template.project.domain.port.order.api.query.OrderSummaryView
import com.template.project.domain.port.order.spi.OrderReadRepository

class GetOrderSummaryHandler(
    private val orderReadRepository: OrderReadRepository,
) : GetOrderSummary {

    override fun execute(query: GetOrderSummaryQuery): OrderSummaryView =
        orderReadRepository.findSummaryById(query.orderId)
            ?: throw OrderNotFoundException(query.orderId)
}
