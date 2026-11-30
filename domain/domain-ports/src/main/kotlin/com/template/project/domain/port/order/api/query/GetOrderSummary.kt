package com.template.project.domain.port.order.api.query

interface GetOrderSummary {
    fun execute(query: GetOrderSummaryQuery): OrderSummaryView
}
