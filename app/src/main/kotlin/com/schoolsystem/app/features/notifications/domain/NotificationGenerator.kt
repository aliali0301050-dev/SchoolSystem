package com.schoolsystem.app.features.notifications.domain

import com.schoolsystem.app.core.config.SchoolProfileStore
import com.schoolsystem.app.domain.Student
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

enum class NotificationNoticeType {
    ABSENCE_WARNING,
    ABSENCE_WARNING_LEVEL_1,
    ABSENCE_WARNING_LEVEL_2,
    ABSENCE_DISMISSAL_NOTICE,
    BEHAVIORAL_NOTICE,
    LOW_GRADE_ALERT,
    GENERAL_ANNOUNCEMENT
}

data class NotificationNotice(
    val student: Student,
    val type: NotificationNoticeType,
    val title: String,
    val messageText: String,
    val whatsappUrl: String
)

object NotificationGenerator {

    fun generateNotice(
        student: Student,
        type: NotificationNoticeType,
        customDetails: String = "",
        schoolNameOverride: String? = null
    ): NotificationNotice {
        val schoolName = schoolNameOverride?.takeIf { it.isNotBlank() }
            ?: runCatching { SchoolProfileStore.load()?.name }.getOrNull()
            ?: "إدارة المدرسة"
        val phoneClean = student.guardianPhone.replace(Regex("[^0-9+]"), "").let {
            if (it.startsWith("0")) "964${it.substring(1)}" else it
        }
        val cleanDetails = customDetails.trim()

        val (title, text) = when (type) {
            NotificationNoticeType.ABSENCE_WARNING -> {
                "إشعار غياب طالب" to buildString {
                    appendLine("السيد ولي أمر الطالب (${student.fullName}) المحترم،")
                    appendLine("نود إعلامكم بتغيب الطالب عن الدوام المدرسي بتاريخ اليوم. يرجى التواصل مع إدارة $schoolName للمتابعة.")
                    if (cleanDetails.isNotBlank()) appendLine("ملاحظة الإدارة: $cleanDetails")
                    append("مع تحيات إدارة $schoolName.")
                }
            }
            NotificationNoticeType.ABSENCE_WARNING_LEVEL_1 -> {
                "إشعار إنذار غياب أول (3 أيام)" to buildString {
                    appendLine("السيد ولي أمر الطالب (${student.fullName}) المحترم،")
                    appendLine("نسترعي انتباهكم بأن غياب الطالب بلغ (3 أيام). يرجى مراجعة إدارة $schoolName لتلافي الإنذار الثاني.")
                    if (cleanDetails.isNotBlank()) appendLine("التفاصيل: $cleanDetails")
                    append("إدارة $schoolName.")
                }
            }
            NotificationNoticeType.ABSENCE_WARNING_LEVEL_2 -> {
                "إشعار إنذار غياب ثاني (7 أيام)" to buildString {
                    appendLine("السيد ولي أمر الطالب (${student.fullName}) المحترم،")
                    appendLine("نود إحاطتكم بنهاية الإنذار الثاني لغياب الطالب المستمر (7 أيام). يرجى الحضور فوراً للإدارة.")
                    if (cleanDetails.isNotBlank()) appendLine("التفاصيل: $cleanDetails")
                    append("إدارة $schoolName.")
                }
            }
            NotificationNoticeType.ABSENCE_DISMISSAL_NOTICE -> {
                "إنذار نهائي بالفصل (15 يوم غياب)" to buildString {
                    appendLine("السيد ولي أمر الطالب (${student.fullName}) المحترم،")
                    appendLine("تنسب إبلاغكم بوصول غياب الطالب إلى (15 يوماً)، وهو الحد النهائي المنصوص عليه قبل الفصل.")
                    if (cleanDetails.isNotBlank()) appendLine("التفاصيل: $cleanDetails")
                    append("إدارة $schoolName.")
                }
            }
            NotificationNoticeType.BEHAVIORAL_NOTICE -> {
                "إشعار ملاحظة سلوكية" to buildString {
                    appendLine("السيد ولي أمر الطالب (${student.fullName}) المحترم،")
                    appendLine("تم تسجيل ملاحظة سلوكية تخص الطالب لدى مرشد الصف في $schoolName.")
                    if (cleanDetails.isNotBlank()) appendLine("تفاصيل الملاحظة: $cleanDetails")
                    append("نأمل زيارتكم للمدرسة للحفاظ على مصلحة الطالب.")
                }
            }
            NotificationNoticeType.LOW_GRADE_ALERT -> {
                "تنبيه المستوى الدراسي" to buildString {
                    appendLine("السيد ولي أمر الطالب (${student.fullName}) المحترم،")
                    appendLine("نحيطكم علماً بضرورة متابعة المستوى الدراسي للطالب في الاختبارات الأخيرة.")
                    if (cleanDetails.isNotBlank()) appendLine("تفاصيل التقييم: $cleanDetails")
                    append("مع تحيات إدارة $schoolName.")
                }
            }
            NotificationNoticeType.GENERAL_ANNOUNCEMENT -> {
                "إعلان مدرسي هام" to buildString {
                    appendLine("السيد ولي أمر الطالب (${student.fullName}) المحترم،")
                    if (cleanDetails.isNotBlank()) appendLine(cleanDetails)
                    append("إدارة $schoolName.")
                }
            }
        }

        val encodedText = URLEncoder.encode(text, StandardCharsets.UTF_8.toString())
        val whatsappLink = if (phoneClean.isNotBlank()) "https://wa.me/$phoneClean?text=$encodedText" else ""

        return NotificationNotice(
            student = student,
            type = type,
            title = title,
            messageText = text,
            whatsappUrl = whatsappLink
        )
    }
}
