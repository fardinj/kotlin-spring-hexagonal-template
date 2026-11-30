package com.template.project.application.rest.order

import com.template.project.application.rest.order.dto.OrderSummaryResponse
import com.template.project.application.rest.order.mapper.toResponse
import com.template.project.domain.model.order.OrderId
import com.template.project.domain.port.order.api.query.GetOrderSummary
import com.template.project.domain.port.order.api.query.GetOrderSummaryQuery
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/orders")
class OrderQueryController(
    private val getOrderSummary: GetOrderSummary,
) {

    @GetMapping("/{orderId}")
    fun getOrderSummary(@PathVariable orderId: String): ResponseEntity<OrderSummaryResponse> {
        val view = getOrderSummary.execute(GetOrderSummaryQuery(OrderId.fromString(orderId)))
        return ResponseEntity.ok(view.toResponse())
    }
}
