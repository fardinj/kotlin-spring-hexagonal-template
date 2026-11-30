package com.template.project.application.rest.order

import com.template.project.application.rest.order.dto.PlaceOrderRequest
import com.template.project.application.rest.order.dto.PlaceOrderResponse
import com.template.project.application.rest.order.mapper.toCommand
import com.template.project.domain.port.order.api.command.PlaceOrder
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.net.URI

@RestController
@RequestMapping("/api/v1/orders")
class OrderCommandController(
    private val placeOrder: PlaceOrder,
) {

    @PostMapping
    fun placeOrder(@Valid @RequestBody request: PlaceOrderRequest): ResponseEntity<PlaceOrderResponse> {
        val orderId = placeOrder.execute(request.toCommand())
        return ResponseEntity
            .created(URI.create("/api/v1/orders/${orderId.value}"))
            .body(PlaceOrderResponse(orderId = orderId.value))
    }
}
