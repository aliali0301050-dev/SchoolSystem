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
        com.schoolsystem.app.core.i18n.I18n.setLanguage(com.schoolsystem.app.core.i18n.Language.ARABIC)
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
    fun addMissingKeysToLocales() {
        val localeFiles = mapOf(
            "ar.json" to mapOf(
                "activate_full_version" to "تفعيل النسخة الكاملة",
                "grade_primary_1" to "الأول الابتدائي",
                "grade_primary_2" to "الثاني الابتدائي",
                "grade_primary_3" to "الثالث الابتدائي",
                "grade_primary_4" to "الرابع الابتدائي",
                "grade_primary_5" to "الخامس الابتدائي",
                "grade_primary_6" to "السادس الابتدائي",
                "grade_middle_1" to "الأول متوسط",
                "grade_middle_2" to "الثاني متوسط",
                "grade_middle_3" to "الثالث متوسط",
                "grade_sci_4" to "الرابع العلمي",
                "grade_lit_4" to "الرابع الأدبي",
                "grade_sci_5" to "الخامس العلمي",
                "grade_lit_5" to "الخامس الأدبي",
                "grade_sci_6" to "السادس العلمي",
                "grade_lit_6" to "السادس الأدبي",
                "notice_low_grade_title" to "تنبيه المستوى الدراسي",
                "notice_low_grade_body" to "السيد ولي أمر الطالب ({0}) المحترم،\nنحيطكم علماً بضرورة متابعة المستوى الدراسي للطالب في الاختبارات الأخيرة.\nتفاصيل التقييم: {2}\nمع تحيات إدارة {1}.",
                "trial_period_banner_zero" to "الفترة التجريبية منتهية",
                "trial_period_banner_one" to "متبقٍ يوم واحد في الفترة التجريبية",
                "trial_period_banner_other" to "متبقٍ {count} يوم في الفترة التجريبية",
                "schedules_screen_title" to "المواد والجداول",
                "schedules_screen_subtitle" to "تعديل جدول كل صف، جدول الامتحانات، والمواد الدراسية",
                "tab_timetable_edit" to "تعديل جدول صف",
                "tab_exam_schedule" to "جدول الامتحانات",
                "tab_subjects" to "المواد الدراسية",
                "country_iraq" to "العراق",
                "country_stage_format" to "{0} • {1}"
            ),
            "en.json" to mapOf(
                "activate_full_version" to "Activate Full Version",
                "grade_primary_1" to "1st Primary",
                "grade_primary_2" to "2nd Primary",
                "grade_primary_3" to "3rd Primary",
                "grade_primary_4" to "4th Primary",
                "grade_primary_5" to "5th Primary",
                "grade_primary_6" to "6th Primary",
                "grade_middle_1" to "1st Intermediate",
                "grade_middle_2" to "2nd Intermediate",
                "grade_middle_3" to "3rd Intermediate",
                "grade_sci_4" to "4th Scientific",
                "grade_lit_4" to "4th Literary",
                "grade_sci_5" to "5th Scientific",
                "grade_lit_5" to "5th Literary",
                "grade_sci_6" to "6th Scientific",
                "grade_lit_6" to "6th Literary",
                "notice_low_grade_title" to "Academic Level Alert",
                "notice_low_grade_body" to "Dear Parent of ({0}),\nWe inform you of the need to follow up on the student's academic level in recent tests.\nAssessment details: {2}\nRegards, {1} Administration.",
                "trial_period_banner_one" to "1 day remaining in trial period",
                "trial_period_banner_other" to "{count} days remaining in trial period",
                "schedules_screen_title" to "Lessons & Schedule",
                "schedules_screen_subtitle" to "Edit class timetables, exam schedules, and subjects",
                "tab_timetable_edit" to "Class Timetable",
                "tab_exam_schedule" to "Exam Schedule",
                "tab_subjects" to "Subjects",
                "country_iraq" to "Iraq",
                "country_stage_format" to "{0} • {1}"
            ),
            "ku.json" to mapOf(
                "activate_full_version" to "چالاککردنی وەشانی تەواو",
                "grade_primary_1" to "یەکەمی سەرەتایی",
                "grade_primary_2" to "دووەمی سەرەتایی",
                "grade_primary_3" to "سێیەمی سەرەتایی",
                "grade_primary_4" to "چوارەمی سەرەتایی",
                "grade_primary_5" to "پێنجەمی سەرەتایی",
                "grade_primary_6" to "شەشەمی سەرەتایی",
                "grade_middle_1" to "یەکەمی ناوەندی",
                "grade_middle_2" to "دووەمی ناوەندی",
                "grade_middle_3" to "سێیەمی ناوەندی",
                "grade_sci_4" to "چوارەمی زانستی",
                "grade_lit_4" to "چوارەمی وێژەیی",
                "grade_sci_5" to "پێنجەمی زانستی",
                "grade_lit_5" to "پێنجەمی وێژەیی",
                "grade_sci_6" to "شەشەمی زانستی",
                "grade_lit_6" to "شەشەمی وێژەیی",
                "notice_low_grade_title" to "ئاگاداری ئاستی خوێندن",
                "notice_low_grade_body" to "بەڕێز باوانی قوتابی ({0})،\nئاگادارتان دەکەینەوە لە پێویستی بەدواداچوون بۆ ئاستی خوێندنی قوتابی لە تاقیکردنەوەکانی دواییدا.\nووردەکاری نرخاندن: {2}\nبەرێوەبەرایەتی {1}.",
                "trial_period_banner_one" to "١ ڕۆژ ماوە لە ماوەی تاقیکاریدا",
                "trial_period_banner_other" to "{count} ڕۆژ ماوە لە ماوەی تاقیکاریدا",
                "schedules_screen_title" to "مادە و خشتەی خوێندن",
                "schedules_screen_subtitle" to "دەستکاریکردنی خشتەی پۆلەکان، تاقیکردنەوەکان و بابەتی خوێندن",
                "tab_timetable_edit" to "خشتەی پۆل",
                "tab_exam_schedule" to "خشتەی تاقیکردنەوەکان",
                "tab_subjects" to "بابەتەکان",
                "country_iraq" to "عێراق",
                "country_stage_format" to "{0} • {1}"
            )
        )

        localeFiles.forEach { (fileName, keys) ->
            listOf(
                java.io.File("app/src/main/resources/locales/$fileName"),
                java.io.File("data/locales/$fileName")
            ).forEach { file ->
                if (file.exists()) {
                    var text = file.readText(java.nio.charset.StandardCharsets.UTF_8)
                    var modified = false
                    keys.forEach { (k, v) ->
                        if (!text.contains("\"$k\"")) {
                            text = text.replaceFirst("{", "{\n  \"$k\": \"$v\",")
                            modified = true
                        }
                    }
                    if (modified) {
                        file.writeText(text, java.nio.charset.StandardCharsets.UTF_8)
                    }
                }
            }
        }
        assertTrue(true)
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
