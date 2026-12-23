package com.schoolsystem.app.core.audit

import com.schoolsystem.app.core.database.DatabaseIntegrityException
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.sql.Connection

object AuditIntegrity {
    data class AuditRow(
        val id: Long,
        val username: String,
        val action: String,
        val details: String,
        val createdAt: String,
        val previousHash: String,
        val entryHash: String
    )

    fun hash(previousHash: String, username: String, action: String, details: String, createdAt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        listOf(previousHash, username, action, details, createdAt).forEach { value ->
            val bytes = value.toByteArray(StandardCharsets.UTF_8)
            digest.update(ByteBuffer.allocate(4).putInt(bytes.size).array())
            digest.update(bytes)
        }
        return digest.digest().joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
    }

    fun backfillLegacyRows(connection: Connection) {
        val rows = loadRows(connection)
        val initialized = connection.prepareStatement(
            "SELECT metadata_value FROM app_metadata WHERE metadata_key='audit_chain_version'"
        ).use { query ->
            query.executeQuery().use { result -> if (result.next()) result.getString(1) else null }
        }
        if (initialized == "1") {
            if (!verify(rows)) {
                throw DatabaseIntegrityException("سلسلة سجل التدقيق غير سليمة؛ قد تكون السجلات قد عُدّلت.")
            }
            return
        }
        if (initialized != null) {
            throw DatabaseIntegrityException("إصدار سلسلة سجل التدقيق غير معروف.")
        }

        val wasAutoCommit = connection.autoCommit
        connection.autoCommit = false
        try {
            if (rows.isNotEmpty() && rows.all { it.entryHash.isEmpty() && it.previousHash.isEmpty() }) {
                var previousHash = ""
                connection.prepareStatement(
                    "UPDATE audit_log SET previous_hash=?,entry_hash=? WHERE id=?"
                ).use { update ->
                    rows.forEach { row ->
                        val entryHash = hash(previousHash, row.username, row.action, row.details, row.createdAt)
                        update.setString(1, previousHash)
                        update.setString(2, entryHash)
                        update.setLong(3, row.id)
                        update.addBatch()
                        previousHash = entryHash
                    }
                    update.executeBatch()
                }
            } else if (!verify(rows)) {
                throw DatabaseIntegrityException("سلسلة سجل التدقيق غير سليمة؛ لا يمكن ترحيلها بأمان.")
            }
            connection.prepareStatement(
                """INSERT INTO app_metadata(metadata_key,metadata_value) VALUES('audit_chain_version','1')
                   ON CONFLICT(metadata_key) DO UPDATE SET metadata_value=excluded.metadata_value"""
            ).use { it.executeUpdate() }
            connection.commit()
        } catch (failure: Throwable) {
            try {
                connection.rollback()
            } catch (rollbackFailure: java.sql.SQLException) {
                failure.addSuppressed(rollbackFailure)
            }
            throw failure
        } finally {
            connection.autoCommit = wasAutoCommit
        }
    }

    fun verify(connection: Connection): Boolean = verify(loadRows(connection))

    private fun loadRows(connection: Connection): List<AuditRow> =
        connection.createStatement().use { statement ->
            statement.executeQuery(
                """SELECT id,username,action,details,created_at,previous_hash,entry_hash
                   FROM audit_log ORDER BY id"""
            ).use { result ->
                buildList {
                    while (result.next()) {
                        add(
                            AuditRow(
                                result.getLong("id"),
                                result.getString("username"),
                                result.getString("action"),
                                result.getString("details"),
                                result.getString("created_at"),
                                result.getString("previous_hash"),
                                result.getString("entry_hash")
                            )
                        )
                    }
                }
            }
        }

    private fun verify(rows: List<AuditRow>): Boolean {
        var previousHash = ""
        for (row in rows) {
            if (row.previousHash != previousHash) return false
            val expected = hash(previousHash, row.username, row.action, row.details, row.createdAt)
            if (row.entryHash != expected) return false
            previousHash = row.entryHash
        }
        return true
    }
}
