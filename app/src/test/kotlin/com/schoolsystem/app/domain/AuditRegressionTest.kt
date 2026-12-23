package com.schoolsystem.app.domain

import com.schoolsystem.app.core.config.SchoolProfileStore
import com.schoolsystem.app.core.config.SchoolStage
import com.schoolsystem.app.core.license.Ed25519
import com.schoolsystem.app.core.license.LicenseConfig
import com.schoolsystem.app.core.license.LicenseManager
import com.schoolsystem.app.core.license.LicensePayload
import com.schoolsystem.app.core.license.LicenseStateStore
import com.schoolsystem.app.core.license.LicenseStatus
import com.schoolsystem.app.core.license.LicenseToken
import com.schoolsystem.app.core.reports.MasterScheduleEntry
import com.schoolsystem.app.core.reports.PdfReportService
import com.schoolsystem.app.core.reports.ReportHeader
import com.schoolsystem.app.features.notifications.domain.NotificationGenerator
import com.schoolsystem.app.features.notifications.domain.NotificationNoticeType
import com.schoolsystem.app.features.students.domain.AcademicYearPromoter
import java.nio.file.Files
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AuditRegressionTest {

    @Test
    fun lowGradeAlertKeepsSchoolSignatureWhenDetailsProvided() {
        val student = Student(1, "S1", "أحمد علي", "الأول متوسط", "أ", "علي", "07701234567", true, "SECONDARY")
        val notice = NotificationGenerator.generateNotice(
            student = student,
            type = NotificationNoticeType.LOW_GRADE_ALERT,
            customDetails = "الرياضيات 45/100",
            schoolNameOverride = "مدرسة الرملة"
        )
        assertTrue(notice.messageText.contains("الرياضيات 45/100"))
        assertTrue(notice.messageText.contains("مع تحيات إدارة مدرسة الرملة."))
        assertTrue(notice.whatsappUrl.startsWith("https://wa.me/9647701234567?text="))
    }

    @Test
    fun promoterSupportsLiteraryAndPrimaryBranches() {
        assertEquals("الثاني الابتدائي" to false, AcademicYearPromoter.nextGradeFor("PRIMARY", "الأول الابتدائي"))
        assertEquals(null to true, AcademicYearPromoter.nextGradeFor("PRIMARY", "السادس الابتدائي"))
        assertEquals("الخامس الأدبي" to false, AcademicYearPromoter.nextGradeFor("SECONDARY", "الرابع الأدبي"))
        assertEquals(null to true, AcademicYearPromoter.nextGradeFor("SECONDARY", "السادس الأدبي"))
        assertEquals("الخامس العلمي" to false, AcademicYearPromoter.nextGradeFor("SECONDARY", "الرابع العلمي"))
    }

    @Test
    fun schoolProfileMatchesStudentFiltersStagesStrictly() {
        assertTrue(SchoolProfileStore.matchesStudent(SchoolStage.PRIMARY, "PRIMARY", "الأول الابتدائي"))
        assertFalse(SchoolProfileStore.matchesStudent(SchoolStage.PRIMARY, "SECONDARY", "الأول متوسط"))
        assertTrue(SchoolProfileStore.matchesStudent(SchoolStage.INTERMEDIATE, "SECONDARY", "الثاني متوسط"))
        assertFalse(SchoolProfileStore.matchesStudent(SchoolStage.INTERMEDIATE, "SECONDARY", "الرابع العلمي"))
        assertTrue(SchoolProfileStore.matchesStudent(SchoolStage.SECONDARY, "SECONDARY", "السادس العلمي"))
    }

    @Test
    fun masterScheduleA3CountsConsecutiveAndGeneratesPdf() {
        val entries = listOf(
            MasterScheduleEntry("الأول الابتدائي - أ", "الأحد", 1, "عربي", "فراس"),
            MasterScheduleEntry("الأول الابتدائي - أ", "الأحد", 2, "انكليزي", "حسام"),
            MasterScheduleEntry("الثاني الابتدائي - أ", "الأحد", 2, "عربي", "فراس"),
            MasterScheduleEntry("الأول الابتدائي - أ", "الإثنين", 1, "رياضيات", "فاطمة")
        )
        assertEquals(1, PdfReportService.countConsecutiveSlots(entries.filter { it.day == "الأحد" }))

        val out = Files.createTempFile("master-a3-test-", ".pdf")
        try {
            PdfReportService.exportMasterScheduleA3(out, entries, ReportHeader(schoolName = "مدرسة الرملة"))
            assertTrue(Files.size(out) > 10_000L)
        } finally {
            Files.deleteIfExists(out)
        }
    }

    @Test
    fun licenseActivateReportsExpiryAndDeactivateClearsKey() {
        val (priv, pub) = Ed25519.newKeyPairBase64()
        val fp = "0123456789ABCDEF0123456789ABCDEF"
        val start = LocalDate.of(2026, 1, 1)
        var today = start
        val stateFile = Files.createTempFile("license-test-", ".dat").toFile()
        stateFile.delete()
        try {
            val store = LicenseStateStore(stateFile, fp)
            val manager = LicenseManager(pub, store, fp, clock = { today })

            val timedPayload = LicensePayload(
                productCode = LicenseConfig.PRODUCT_CODE,
                fingerprint = fp,
                maxActivations = 2,
                expiry = "2026-01-31",
                issuedOn = "2026-01-01",
                licenseId = "LIC12345"
            )
            val timedKey = LicenseToken.issue(timedPayload, priv)
            val activated = manager.activate(timedKey)
            assertTrue(activated is LicenseStatus.Active)
            assertEquals("2026-01-31", activated.payload.expiry)
            assertEquals(30L, activated.daysLeft)

            // Deactivate within trial window -> returns Trial preserving firstRun
            today = LocalDate.of(2026, 1, 5)
            val afterTrial = manager.deactivate()
            assertTrue(afterTrial is LicenseStatus.Trial)
            assertEquals(start, afterTrial.firstRunDate)
            assertEquals(10, afterTrial.daysRemaining)

            // Re-activate lifetime key and deactivate past trial window -> returns Rejected
            val lifetimePayload = timedPayload.copy(expiry = LicenseConfig.LIFETIME, licenseId = "LIC99999")
            val lifetimeKey = LicenseToken.issue(lifetimePayload, priv)
            today = LocalDate.of(2026, 2, 1)
            val lifeActive = manager.activate(lifetimeKey)
            assertTrue(lifeActive is LicenseStatus.Active)
            assertEquals(null, lifeActive.daysLeft)

            val afterExpired = manager.deactivate()
            assertTrue(afterExpired is LicenseStatus.Rejected)
        } finally {
            stateFile.delete()
        }
    }
}
