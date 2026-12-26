package com.schoolsystem.app.domain

import com.schoolsystem.app.core.config.AppConfig
import java.sql.DriverManager
import kotlin.test.Test

class DatabaseInspectionTest {
    @Test
    fun inspectDistinctValues() {
        val dbFile = AppConfig.databaseFile.toFile()
        println("Database path: ${dbFile.absolutePath}, exists=${dbFile.exists()}")
        if (!dbFile.exists()) return

        DriverManager.getConnection("jdbc:sqlite:${dbFile.absolutePath}").use { conn ->
            println("--- students.grade ---")
            conn.createStatement().executeQuery("SELECT DISTINCT grade FROM students").use { rs ->
                while (rs.next()) println(rs.getString(1))
            }

            println("--- schedules.grade ---")
            conn.createStatement().executeQuery("SELECT DISTINCT grade FROM schedules").use { rs ->
                while (rs.next()) println(rs.getString(1))
            }

            println("--- schedules.day_of_week ---")
            conn.createStatement().executeQuery("SELECT DISTINCT day_of_week FROM schedules").use { rs ->
                while (rs.next()) println(rs.getString(1))
            }

            println("--- exams_schedule.day_name ---")
            conn.createStatement().executeQuery("SELECT DISTINCT day_name FROM exams_schedule").use { rs ->
                while (rs.next()) println(rs.getString(1))
            }
        }
    }
}
