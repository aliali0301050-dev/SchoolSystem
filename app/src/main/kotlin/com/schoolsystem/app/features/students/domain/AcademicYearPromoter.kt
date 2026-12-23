package com.schoolsystem.app.features.students.domain

import com.schoolsystem.app.core.database.DatabaseManager
import com.schoolsystem.app.domain.Student
import com.schoolsystem.app.features.students.data.StudentRepository

data class PromotionResult(
    val promotedCount: Int,
    val graduatedCount: Int
)

object AcademicYearPromoter {

    private val primaryLadder = listOf(
        "الأول الابتدائي", "الثاني الابتدائي", "الثالث الابتدائي",
        "الرابع الابتدائي", "الخامس الابتدائي", "السادس الابتدائي"
    )

    private val scientificLadder = listOf(
        "الأول متوسط", "الثاني متوسط", "الثالث متوسط",
        "الرابع العلمي", "الخامس العلمي", "السادس العلمي"
    )

    private val literaryLadder = listOf(
        "الأول متوسط", "الثاني متوسط", "الثالث متوسط",
        "الرابع الأدبي", "الخامس الأدبي", "السادس الأدبي"
    )

    fun nextGradeFor(stage: String, currentGrade: String): Pair<String?, Boolean> {
        val clean = currentGrade.trim()
        val ladder = when {
            stage == "PRIMARY" -> primaryLadder
            clean.contains("أدبي") || clean.contains("ادبي") -> literaryLadder
            else -> scientificLadder
        }
        val idx = ladder.indexOfFirst { clean.contains(it) }
        if (idx < 0) return null to false
        return if (idx < ladder.lastIndex) {
            ladder[idx + 1] to false
        } else {
            null to true
        }
    }

    fun promoteAllActiveStudents(): PromotionResult {
        val repository = StudentRepository()
        val allActive = mutableListOf<Student>()
        var offset = 0
        while (true) {
            val page = repository.all(statusFilter = "ACTIVE", limit = 500, offset = offset)
            allActive += page
            if (page.size < 500) break
            offset += page.size
        }

        var promoted = 0
        var graduated = 0

        DatabaseManager.transaction { connection ->
            allActive.forEach { student ->
                val (nextGrade, isGraduated) = nextGradeFor(student.stage, student.grade)
                when {
                    nextGrade != null -> {
                        repository.save(connection, student.copy(grade = nextGrade))
                        promoted++
                    }
                    isGraduated -> {
                        repository.save(connection, student.copy(active = false))
                        graduated++
                    }
                }
            }
        }

        return PromotionResult(promoted, graduated)
    }
}
