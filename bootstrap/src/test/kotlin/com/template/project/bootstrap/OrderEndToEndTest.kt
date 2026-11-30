package com.template.project.bootstrap

import com.fasterxml.jackson.databind.ObjectMapper
import com.template.project.infrastructure.persistence.outbox.OutboxMessageJpaRepository
import com.template.project.infrastructure.persistence.outbox.OutboxStatus
import org.awaitility.Awaitility.await
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.http.MediaType
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.kafka.KafkaContainer
import org.testcontainers.utility.DockerImageName
import java.time.Duration
import java.time.Instant
import java.util.UUID
import kotlin.test.assertTrue

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class OrderEndToEndTest {

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val postgres: PostgreSQLContainer<*> = PostgreSQLContainer("postgres:16-alpine")

        @Container
        @ServiceConnection
        @JvmStatic
        val kafka: KafkaContainer = KafkaContainer(DockerImageName.parse("apache/kafka:3.8.1"))
    }

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var outboxRepository: OutboxMessageJpaRepository

    @Autowired
    private lateinit var kafkaTemplate: KafkaTemplate<String, String>

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Test
    fun `places order, relays outbox event to Kafka, and marks order paid on PaymentCaptured event`() {
        val createResult = mockMvc.post("/api/v1/orders") {
            contentType = MediaType.APPLICATION_JSON
            content = """
                {
                  "customerId": "cust-e2e-1",
                  "lines": [
                    {
                      "productId": "sku-abc",
                      "quantity": 2,
                      "unitPrice": 15.00,
                      "currency": "USD"
                    }
                  ]
                }
            """.trimIndent()
        }.andExpect {
            status { isCreated() }
            jsonPath("$.orderId") { isNotEmpty() }
        }.andReturn()

        val location = createResult.response.getHeader("Location")!!
        val orderId = objectMapper.readTree(createResult.response.contentAsString).get("orderId").asText()

        mockMvc.get(location)
            .andExpect {
                status { isOk() }
                jsonPath("$.customerId") { value("cust-e2e-1") }
                jsonPath("$.status") { value("PENDING") }
                jsonPath("$.totalAmount") { value(30.0) }
                jsonPath("$.lineCount") { value(1) }
            }

        // Verify OutboxRelayPublisher picks up the outbox row and publishes it to Kafka
        await().atMost(Duration.ofSeconds(15)).untilAsserted {
            val outboxMessages = outboxRepository.findAll()
            assertTrue(
                outboxMessages.any {
                    it.aggregateId == orderId &&
                        it.eventType == "OrderPlacedV1Event" &&
                        it.status == OutboxStatus.PUBLISHED
                },
                "Expected OrderPlacedV1Event outbox message for order $orderId to be PUBLISHED",
            )
        }

        // Publish inbound PaymentCapturedV1Event and verify PaymentCapturedConsumer updates order to PAID
        val paymentEventPayload = objectMapper.writeValueAsString(
            mapOf(
                "eventId" to UUID.randomUUID().toString(),
                "orderId" to orderId,
                "occurredAt" to Instant.now().toString(),
            )
        )
        kafkaTemplate.send("payment.captured.v1", orderId, paymentEventPayload).get()

        await().atMost(Duration.ofSeconds(15)).untilAsserted {
            mockMvc.get(location)
                .andExpect {
                    status { isOk() }
                    jsonPath("$.status") { value("PAID") }
                }
        }
    }
}
