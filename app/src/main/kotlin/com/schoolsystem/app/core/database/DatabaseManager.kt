package com.schoolsystem.app.core.database

import com.schoolsystem.app.core.config.AppConfig
import com.schoolsystem.app.core.audit.AuditIntegrity
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.sql.Connection
import java.sql.DriverManager
import java.sql.SQLException

class DatabaseIntegrityException(message: String, cause: Throwable? = null) : IllegalStateException(message, cause)

object DatabaseManager {
    fun initialize() {
        Files.createDirectories(AppConfig.dataDirectory)
        Files.createDirectories(AppConfig.backupDirectory)
        Files.createDirectories(AppConfig.exportDirectory)
        Class.forName("org.sqlite.JDBC")

        if (Files.exists(AppConfig.databaseFile) && Files.size(AppConfig.databaseFile) > 0) {
            val integrity = try {
                integrityCheck(AppConfig.databaseFile)
            } catch (exception: SQLException) {
                throw DatabaseIntegrityException("تعذر فحص سلامة قاعدة البيانات: ${exception.message}", exception)
            }
            if (integrity != "ok") {
                throw DatabaseIntegrityException(
                    "تعذر فتح قاعدة البيانات بسبب تلفها.\nنتيجة فحص SQLite: $integrity"
                )
            }
        }

        withConnection { connection ->
            val journalMode = connection.createStatement().use { statement ->
                statement.executeQuery("PRAGMA journal_mode=WAL").use { result ->
                    if (result.next()) result.getString(1) else ""
                }
            }
            check(journalMode.equals("wal", ignoreCase = true)) {
                "تعذر تفعيل وضع WAL لقاعدة البيانات (المتاح: $journalMode)"
            }

            executeResourceSql(connection, "/db/schema.sql")
            ensureAuditHashColumns(connection)
            ensureStageColumns(connection)
            ensureUserColumns(connection)
            SchemaMigrations.run(connection)
            AuditIntegrity.backfillLegacyRows(connection)
            ensureIntegrityTriggers(connection)
            if (!AuditIntegrity.verify(connection)) {
                throw DatabaseIntegrityException("سلسلة سجل التدقيق غير سليمة؛ أوقف التطبيق لحماية السجل.")
            }
            ensureForeignKeyIntegrity(connection)
            ensureValidGrades(connection)
            executeResourceSql(connection, "/db/seed.sql")
        }
    }

    fun connection(): Connection {
        val connection = DriverManager.getConnection("jdbc:sqlite:${AppConfig.databaseFile}")
        try {
            connection.createStatement().use { statement ->
                statement.execute("PRAGMA foreign_keys=ON")
                statement.execute("PRAGMA busy_timeout=5000")
                statement.execute("PRAGMA synchronous=NORMAL")
                statement.execute("PRAGMA recursive_triggers=ON")
            }
        } catch (exception: SQLException) {
            connection.close()
            throw exception
        }
        return connection
    }

    fun integrityCheck(database: Path = AppConfig.databaseFile): String {
        val connection = DriverManager.getConnection("jdbc:sqlite:$database")
        connection.use {
            connection.createStatement().use { statement ->
                statement.executeQuery("PRAGMA integrity_check").use { result ->
                    val messages = buildList {
                        while (result.next()) add(result.getString(1))
                    }
                    return if (messages.size == 1 && messages.single() == "ok") "ok"
                    else messages.joinToString("; ").ifBlank { "فشل فحص سلامة قاعدة البيانات دون تفاصيل" }
                }
            }
        }
    }

    @Synchronized
    fun <T> transaction(block: (Connection) -> T): T {
        val connection = connection()
        connection.use {
            connection.autoCommit = false
            try {
                val value = block(connection)
                connection.commit()
                return value
            } catch (failure: Throwable) {
                try {
                    connection.rollback()
                } catch (rollbackFailure: SQLException) {
                    failure.addSuppressed(rollbackFailure)
                }
                throw failure
            }
        }
    }

    private fun ensureAuditHashColumns(connection: Connection) {
        val columns = connection.createStatement().use { statement ->
            statement.executeQuery("PRAGMA table_info(audit_log)").use { result ->
                buildSet {
                    while (result.next()) add(result.getString("name"))
                }
            }
        }
        if ("previous_hash" !in columns) {
            connection.createStatement().use {
                it.execute("ALTER TABLE audit_log ADD COLUMN previous_hash TEXT NOT NULL DEFAULT ''")
            }
        }
        if ("entry_hash" !in columns) {
            connection.createStatement().use {
                it.execute("ALTER TABLE audit_log ADD COLUMN entry_hash TEXT NOT NULL DEFAULT ''")
            }
        }
    }

    private fun ensureStageColumns(connection: Connection) {
        val studentColumns = connection.createStatement().use { statement ->
            statement.executeQuery("PRAGMA table_info(students)").use { result ->
                buildSet { while (result.next()) add(result.getString("name")) }
            }
        }
        if ("stage" !in studentColumns) {
            connection.createStatement().use { it.execute("ALTER TABLE students ADD COLUMN stage TEXT NOT NULL DEFAULT 'SECONDARY'") }
        }

        val subjectColumns = connection.createStatement().use { statement ->
            statement.executeQuery("PRAGMA table_info(subjects)").use { result ->
                buildSet { while (result.next()) add(result.getString("name")) }
            }
        }
        if ("stage" !in subjectColumns) {
            connection.createStatement().use { it.execute("ALTER TABLE subjects ADD COLUMN stage TEXT NOT NULL DEFAULT 'SECONDARY'") }
        }
    }

    private fun ensureUserColumns(connection: Connection) {
        val userColumns = connection.createStatement().use { statement ->
            statement.executeQuery("PRAGMA table_info(users)").use { result ->
                buildSet { while (result.next()) add(result.getString("name")) }
            }
        }
        if ("must_change_password" !in userColumns) {
            connection.createStatement().use { it.execute("ALTER TABLE users ADD COLUMN must_change_password INTEGER NOT NULL DEFAULT 0") }
        }
        if ("failed_login_attempts" !in userColumns) {
            connection.createStatement().use {
                it.execute("ALTER TABLE users ADD COLUMN failed_login_attempts INTEGER NOT NULL DEFAULT 0")
            }
        }
        if ("lockout_until" !in userColumns) {
            connection.createStatement().use {
                it.execute("ALTER TABLE users ADD COLUMN lockout_until TEXT NOT NULL DEFAULT ''")
            }
        }
    }

    private fun ensureIntegrityTriggers(connection: Connection) {
        val triggers = listOf(
            """CREATE TRIGGER IF NOT EXISTS grades_validate_insert
               BEFORE INSERT ON grades
               WHEN NEW.score < 0 OR NEW.max_score <= 0 OR NEW.score > NEW.max_score
               BEGIN SELECT RAISE(ABORT, 'invalid grade range'); END""",
            """CREATE TRIGGER IF NOT EXISTS grades_validate_update
               BEFORE UPDATE OF score,max_score ON grades
               WHEN NEW.score < 0 OR NEW.max_score <= 0 OR NEW.score > NEW.max_score
               BEGIN SELECT RAISE(ABORT, 'invalid grade range'); END""",
            """CREATE TRIGGER IF NOT EXISTS audit_log_no_update
               BEFORE UPDATE ON audit_log
               BEGIN SELECT RAISE(ABORT, 'audit log is append-only'); END""",
            """CREATE TRIGGER IF NOT EXISTS audit_log_no_delete
               BEFORE DELETE ON audit_log
               BEGIN SELECT RAISE(ABORT, 'audit log is append-only'); END""",
            """CREATE TRIGGER IF NOT EXISTS app_metadata_no_update
               BEFORE UPDATE ON app_metadata
               BEGIN SELECT RAISE(ABORT, 'application metadata is immutable'); END""",
            """CREATE TRIGGER IF NOT EXISTS app_metadata_no_delete
               BEFORE DELETE ON app_metadata
               BEGIN SELECT RAISE(ABORT, 'application metadata is immutable'); END"""
        )
        connection.createStatement().use { statement ->
            triggers.forEach { statement.execute(it) }
        }
    }

    private fun ensureForeignKeyIntegrity(connection: Connection) {
        connection.createStatement().use { statement ->
            statement.executeQuery("PRAGMA foreign_key_check").use { result ->
                if (result.next()) {
                    throw DatabaseIntegrityException(
                        "قاعدة البيانات تحتوي علاقات غير سليمة: ${result.getString(1)} rowid=${result.getString(2)}"
                    )
                }
            }
        }
    }

    private fun ensureValidGrades(connection: Connection) {
        val invalidGrades = connection.createStatement().use { statement ->
            statement.executeQuery(
                "SELECT COUNT(*) FROM grades WHERE score < 0 OR max_score <= 0 OR score > max_score"
            ).use { result -> if (result.next()) result.getLong(1) else 0L }
        }
        if (invalidGrades != 0L) {
            throw DatabaseIntegrityException("قاعدة البيانات تحتوي $invalidGrades درجة خارج المجال المسموح.")
        }
    }

    private fun executeResourceSql(connection: Connection, path: String) {
        val sql = DatabaseManager::class.java.getResourceAsStream(path)?.use {
            String(it.readBytes(), StandardCharsets.UTF_8)
        } ?: throw IllegalStateException("Missing required database resource: $path")
        connection.createStatement().use { statement ->
            sql.split(';').map(String::trim).filter(String::isNotEmpty).forEach { statement.execute(it) }
        }
    }

    fun <T> withConnection(block: (Connection) -> T): T =
        try {
            connection().use(block)
        } catch (exception: SQLException) {
            throw IllegalStateException("Database operation failed: ${exception.message}", exception)
        }
}
