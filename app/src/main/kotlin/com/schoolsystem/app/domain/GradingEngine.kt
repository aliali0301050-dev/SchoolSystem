package com.schoolsystem.app.domain

object GradingEngine {
    fun assess(score: Double, maxScore: Double): GradeAssessment {
        val percentage = percentage(score, maxScore)
        return GradeAssessment(percentage, letterGrade(percentage))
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
}
