package com.schoolsystem.app.core.audit

import com.schoolsystem.app.core.database.DatabaseManager
import com.schoolsystem.app.domain.AuditEntry
import java.time.Instant

data class AuditEvent(val username: String, val action: String, val details: String = "")

object AuditLogger {
    fun record(username: String, action: String, details: String = "") {
        recordMany(listOf(AuditEvent(username, action, details)))
    }

    fun recordMany(events: List<AuditEvent>) {
        if (events.isEmpty()) return
        DatabaseManager.transaction { connection -> append(connection, events) }
    }

    fun append(connection: java.sql.Connection, events: List<AuditEvent>) {
        if (events.isEmpty()) return
        val storedHead = connection.createStatement().use { statement ->
            statement.executeQuery("SELECT entry_hash FROM audit_log ORDER BY id DESC LIMIT 1").use { result ->
                if (result.next()) result.getString(1) else null
            }
        }
        if (storedHead != null && storedHead.isBlank()) throw IllegalStateException("سلسلة سجل التدقيق غير مهيأة")
        var previousHash = storedHead ?: ""
        connection.prepareStatement(
            """INSERT INTO audit_log(username,action,details,previous_hash,entry_hash,created_at)
               VALUES(?,?,?,?,?,?)"""
        ).use { statement ->
            events.forEach { event ->
                val createdAt = Instant.now().toString()
                val entryHash = AuditIntegrity.hash(
                    previousHash,
                    event.username,
                    event.action,
                    event.details,
                    createdAt
                )
                statement.setString(1, event.username)
                statement.setString(2, event.action)
                statement.setString(3, event.details)
                statement.setString(4, previousHash)
                statement.setString(5, entryHash)
                statement.setString(6, createdAt)
                statement.addBatch()
                previousHash = entryHash
            }
            statement.executeBatch()
        }
    }

    fun recent(limit: Int = 200): List<AuditEntry> = DatabaseManager.withConnection { connection ->
        connection.prepareStatement(
            "SELECT id,username,action,details,created_at FROM audit_log ORDER BY id DESC LIMIT ?"
        ).use { query ->
            query.setInt(1, limit.coerceIn(1, 1000))
            query.executeQuery().use { result ->
                buildList {
                    while (result.next()) add(
                        AuditEntry(
                            result.getLong("id"), result.getString("username"), result.getString("action"),
                            result.getString("details"), result.getString("created_at")
                        )
                    )
                }
            }
        }
    }
}
