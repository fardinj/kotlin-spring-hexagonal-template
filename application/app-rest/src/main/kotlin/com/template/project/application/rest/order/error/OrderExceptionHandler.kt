package com.template.project.application.rest.order.error

import com.template.project.domain.model.order.InvalidOrderException
import com.template.project.domain.model.order.InvalidOrderStateException
import com.template.project.domain.model.order.OrderDomainException
import com.template.project.domain.model.order.OrderNotFoundException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class OrderExceptionHandler {

    @ExceptionHandler(OrderDomainException::class)
    fun handleDomainException(ex: OrderDomainException): ProblemDetail {
        val status = when (ex) {
            is OrderNotFoundException -> HttpStatus.NOT_FOUND
            is InvalidOrderException -> HttpStatus.BAD_REQUEST
            is InvalidOrderStateException -> HttpStatus.CONFLICT
        }
        return ProblemDetail.forStatusAndDetail(status, ex.message ?: "Domain error")
    }
}
