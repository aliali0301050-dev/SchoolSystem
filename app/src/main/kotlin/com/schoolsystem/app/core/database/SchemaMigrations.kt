package com.schoolsystem.app.core.database

import com.schoolsystem.app.core.config.AppConfig
import java.sql.Connection

object SchemaMigrations {
    fun run(connection: Connection) {
        if (gradesNeedRestrict(connection)) {
            backup(connection)
            restrictSubjectDelete(connection)
        }
        connection.createStatement().use { statement ->
            statement.execute("DELETE FROM subjects WHERE name IN ('النشيد', 'نشيد')")
        }
        runCatching {
            connection.createStatement().use { statement ->
                statement.execute("ALTER TABLE staff_members ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
            }
        }
        ensureNotificationsTable(connection)
        uniqueIndex(connection, "ux_grades_assessment", "grades",
            "student_id, subject_id, assessment")
        uniqueIndex(connection, "ux_schedules_slot", "schedules",
            "day_of_week, period_number, stage, grade, class_name")
        uniqueIndex(connection, "ux_exams_slot", "exams_schedule",
            "exam_date, exam_time, stage, grade")
    }

    private fun ensureNotificationsTable(connection: Connection) {
        connection.createStatement().use { statement ->
            statement.execute(
                """CREATE TABLE IF NOT EXISTS notifications (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    student_id INTEGER NOT NULL REFERENCES students(id) ON DELETE CASCADE,
                    notice_type TEXT NOT NULL,
                    title TEXT NOT NULL,
                    message TEXT NOT NULL,
                    sent_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                )"""
            )
        }
    }

    private fun gradesNeedRestrict(connection: Connection): Boolean =
        connection.createStatement().use { statement ->
            statement.executeQuery("PRAGMA foreign_key_list(grades)").use { result ->
                var needed = false
                while (result.next()) {
                    if (result.getString("table") == "subjects" &&
                        result.getString("on_delete") != "RESTRICT"
                    ) needed = true
                }
                needed
            }
        }

    private fun backup(connection: Connection) {
        val target = AppConfig.backupDirectory
            .resolve("pre-migration-${System.currentTimeMillis()}.db")
            .toString().replace("'", "''")
        connection.createStatement().use { it.execute("VACUUM INTO '$target'") }
    }

    private fun restrictSubjectDelete(connection: Connection) {
        val steps = listOf(
            """CREATE TABLE grades_new (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                student_id INTEGER NOT NULL REFERENCES students(id) ON DELETE CASCADE,
                subject_id INTEGER NOT NULL REFERENCES subjects(id) ON DELETE RESTRICT,
                assessment TEXT NOT NULL,
                score REAL NOT NULL CHECK(score >= 0 AND score <= max_score),
                max_score REAL NOT NULL CHECK(max_score > 0),
                recorded_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
            )""",
            """INSERT INTO grades_new (id, student_id, subject_id, assessment, score, max_score, recorded_at)
               SELECT id, student_id, subject_id, assessment, score, max_score, recorded_at FROM grades""",
            "DROP TABLE grades",
            "ALTER TABLE grades_new RENAME TO grades",
            "CREATE INDEX idx_grades_student ON grades(student_id)",
            "CREATE INDEX idx_grades_subject_assessment ON grades(subject_id,assessment)"
        )
        connection.autoCommit = false
        try {
            connection.createStatement().use { statement -> steps.forEach { statement.execute(it) } }
            connection.commit()
        } catch (failure: Throwable) {
            connection.rollback()
            throw failure
        } finally {
            connection.autoCommit = true
        }
    }

    private fun uniqueIndex(connection: Connection, name: String, table: String, columns: String) {
        connection.createStatement().use { statement ->
            val duplicated = statement.executeQuery(
                "SELECT 1 FROM $table GROUP BY $columns HAVING COUNT(*) > 1 LIMIT 1"
            ).use { it.next() }
            if (duplicated) {
                System.err.println("Skipped $name: duplicate rows in $table")
            } else {
                statement.execute("CREATE UNIQUE INDEX IF NOT EXISTS $name ON $table($columns)")
            }
        }
    }
}
