package com.template.project.infrastructure.messaging.order

import com.template.project.infrastructure.persistence.outbox.OutboxMessageJpaRepository
import com.template.project.infrastructure.persistence.outbox.OutboxStatus
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Component
class OutboxRelayPublisher(
    private val outboxRepository: OutboxMessageJpaRepository,
    private val kafkaTemplate: KafkaTemplate<String, String>,
    @Value("\${app.outbox.batch-size:50}")
    private val batchSize: Int,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Scheduled(fixedDelayString = "\${app.outbox.poll-interval-ms:2000}")
    @Transactional
    fun relayPendingMessages() {
        val pending = outboxRepository.findPendingBatchForUpdate(batchSize)
        if (pending.isEmpty()) return

        val now = Instant.now()
        pending.forEach { message ->
            try {
                kafkaTemplate.send(message.topic, message.aggregateId, message.payload).get()
                message.status = OutboxStatus.PUBLISHED
                message.publishedAt = now
            } catch (ex: Exception) {
                log.error(
                    "Failed to publish outbox message id={} topic={}",
                    message.id,
                    message.topic,
                    ex,
                )
            }
        }
    }
}
