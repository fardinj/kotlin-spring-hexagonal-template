package com.template.project.infrastructure.persistence.outbox

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface OutboxMessageJpaRepository : JpaRepository<OutboxMessageEntity, UUID> {

    @Query(
        value = """
            SELECT * FROM outbox_messages
            WHERE status = 'PENDING'
            ORDER BY created_at ASC
            LIMIT :batchSize
            FOR UPDATE SKIP LOCKED
        """,
        nativeQuery = true,
    )
    fun findPendingBatchForUpdate(@Param("batchSize") batchSize: Int): List<OutboxMessageEntity>
}
