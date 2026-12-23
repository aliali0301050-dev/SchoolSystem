package com.schoolsystem.app.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DomainEngineTest {
    @Test
    fun dropoutAssessmentExplainsNoRecordedDays() {
        val result = DropoutEngine.assess(absentDays = 0, recordedDays = 0)

        assertEquals(0, result.riskScore)
        assertEquals("مستقر", result.suggestedStatus)
        assertEquals("لا توجد سجلات حضور كافية لتقدير المؤشر", result.reason)
    }

    @Test
    fun dropoutAssessmentUsesSharedRiskBoundaries() {
        assertEquals("متابعة دورية", DropoutEngine.assess(3, 20).suggestedStatus)
        assertEquals("متابعة عاجلة", DropoutEngine.assess(6, 20).suggestedStatus)
    }

    @Test
    fun gradingAssessmentUsesSharedPercentageAndGrade() {
        val result = GradingEngine.assess(score = 90.0, maxScore = 100.0)

        assertEquals(90.0, result.percentage)
        assertEquals("ممتاز", result.suggestedGrade)
    }

    @Test
    fun gradingRejectsScoresOutsideValidRange() {
        assertFailsWith<IllegalArgumentException> { GradingEngine.assess(101.0, 100.0) }
        assertFailsWith<IllegalArgumentException> { GradingEngine.assess(0.0, 0.0) }
    }
}
