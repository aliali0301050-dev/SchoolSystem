package com.schoolsystem.app.domain

import kotlin.math.roundToInt

object DropoutEngine {
    fun assess(absentDays: Int, recordedDays: Int): DropoutAssessment {
        require(absentDays >= 0 && recordedDays >= 0) { "عدد الأيام لا يمكن أن يكون سالباً" }
        val rate = if (recordedDays == 0) 0.0
        else (absentDays.toDouble() / recordedDays * 100).coerceIn(0.0, 100.0)
        val score = rate.roundToInt()
        val status = when {
            rate >= 30 -> "متابعة عاجلة"
            rate >= 15 -> "متابعة دورية"
            else -> "مستقر"
        }
        val reason = when {
            recordedDays == 0 -> "لا توجد سجلات حضور كافية لتقدير المؤشر"
            else -> "غياب $absentDays من $recordedDays يومًا مسجلًا (${rate.roundToInt()}%)"
        }
        return DropoutAssessment(score, status, reason)
    }
}
