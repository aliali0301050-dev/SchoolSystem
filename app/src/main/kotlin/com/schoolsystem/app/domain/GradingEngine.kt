package com.schoolsystem.app.domain

object GradingEngine {
    fun assess(score: Double, maxScore: Double): GradeAssessment {
        val percentage = percentage(score, maxScore)
        return GradeAssessment(
            percentage = percentage,
            suggestedGrade = letterGrade(percentage),
            usLetterGrade = usLetterGrade(percentage),
            gpa = gpaScore(percentage)
        )
    }

    fun percentage(score: Double, maxScore: Double): Double {
        require(maxScore > 0 && score >= 0 && score <= maxScore) { "درجة غير صالحة" }
        return score / maxScore * 100
    }

    fun letterGrade(percentage: Double): String = when {
        percentage >= 90 -> "ممتاز"
        percentage >= 80 -> "جيد جداً"
        percentage >= 70 -> "جيد"
        percentage >= 60 -> "مقبول"
        else -> "يحتاج إلى متابعة"
    }

    fun usLetterGrade(percentage: Double): String = when {
        percentage >= 93 -> "A"
        percentage >= 90 -> "A-"
        percentage >= 87 -> "B+"
        percentage >= 83 -> "B"
        percentage >= 80 -> "B-"
        percentage >= 77 -> "C+"
        percentage >= 73 -> "C"
        percentage >= 70 -> "C-"
        percentage >= 65 -> "D+"
        percentage >= 60 -> "D"
        else -> "F"
    }

    fun gpaScore(percentage: Double): Double = when {
        percentage >= 90 -> 4.0
        percentage >= 80 -> 3.0
        percentage >= 70 -> 2.0
        percentage >= 60 -> 1.0
        else -> 0.0
    }
}
