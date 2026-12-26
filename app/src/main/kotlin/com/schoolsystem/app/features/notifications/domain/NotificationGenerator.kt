package com.schoolsystem.app.features.notifications.domain

import com.schoolsystem.app.core.config.SchoolProfileStore
import com.schoolsystem.app.core.i18n.I18n
import com.schoolsystem.app.core.i18n.Language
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
        val lang = I18n.currentLanguage
        val schoolName = schoolNameOverride?.takeIf { it.isNotBlank() }
            ?: runCatching { SchoolProfileStore.load()?.name }.getOrNull()
            ?: when (lang) {
                Language.ENGLISH -> "School Administration"
                Language.KURDISH -> "بەڕێوەبەرایەتی قوتابخانە"
                else -> "إدارة المدرسة"
            }
        val phoneClean = student.guardianPhone.replace(Regex("[^0-9+]"), "").let {
            if (it.startsWith("0")) "964${it.substring(1)}" else it
        }
        val cleanDetails = customDetails.trim()

        val (title, text) = if (lang == Language.ARABIC) {
            when (type) {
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
        } else {
            when (type) {
                NotificationNoticeType.ABSENCE_WARNING -> {
                    when (lang) {
                        Language.ENGLISH -> "Student Absence Notice" to buildString {
                            appendLine("Dear Parent of (${student.fullName}),")
                            appendLine("We inform you that the student was absent from school today. Please contact $schoolName administration.")
                            if (cleanDetails.isNotBlank()) appendLine("Administration Note: $cleanDetails")
                            append("Regards, $schoolName Administration.")
                        }
                        else -> "ئاگاداری نەهاتنی قوتابی" to buildString {
                            appendLine("بەڕێز باوانی قوتابی (${student.fullName})،")
                            appendLine("ئاگادارتان دەکەینەوە کە قوتابی ئەمڕۆ لە دەوامی قوتابخانە نەهاتووە. تکایە پەیوەندی بە بەڕێوەبەرایەتی $schoolName بکەن.")
                            if (cleanDetails.isNotBlank()) appendLine("تێبینی بەڕێوەبەرایەتی: $cleanDetails")
                            append("لەگەڵ ڕێزگرتن، بەڕێوەبەرایەتی $schoolName.")
                        }
                    }
                }
                NotificationNoticeType.ABSENCE_WARNING_LEVEL_1 -> {
                    when (lang) {
                        Language.ENGLISH -> "First Absence Warning (3 Days)" to buildString {
                            appendLine("Dear Parent of (${student.fullName}),")
                            appendLine("We note that the student's absence has reached 3 days. Please visit $schoolName administration to avoid a second warning.")
                            if (cleanDetails.isNotBlank()) appendLine("Details: $cleanDetails")
                            append("$schoolName Administration.")
                        }
                        else -> "ئاگاداری یەکەمی نەهاتن (٣ ڕۆژ)" to buildString {
                            appendLine("بەڕێز باوانی قوتابی (${student.fullName})،")
                            appendLine("ئاگادارتان دەکەینەوە کە نەهاتنی قوتابی گەیشتووەتە ٣ ڕۆژ. تکایە سەردانی بەڕێوەبەرایەتی $schoolName بکەن.")
                            if (cleanDetails.isNotBlank()) appendLine("ووردەکاری: $cleanDetails")
                            append("بەڕێوەبەرایەتی $schoolName.")
                        }
                    }
                }
                NotificationNoticeType.ABSENCE_WARNING_LEVEL_2 -> {
                    when (lang) {
                        Language.ENGLISH -> "Second Absence Warning (7 Days)" to buildString {
                            appendLine("Dear Parent of (${student.fullName}),")
                            appendLine("We inform you of the end of the second warning for the student's continuous absence (7 days). Please visit the administration immediately.")
                            if (cleanDetails.isNotBlank()) appendLine("Details: $cleanDetails")
                            append("$schoolName Administration.")
                        }
                        else -> "ئاگاداری دووەمی نەهاتن (٧ ڕۆژ)" to buildString {
                            appendLine("بەڕێز باوانی قوتابی (${student.fullName})،")
                            appendLine("ئاگادارتان دەکەینەوە کە کۆتایی ئاگاداری دووەمە بۆ نەهاتنی بەردەوامی قوتابی (٧ ڕۆژ). تکایە دەستبەجێ سەردانی بەڕێوەبەرایەتی بکەن.")
                            if (cleanDetails.isNotBlank()) appendLine("ووردەکاری: $cleanDetails")
                            append("بەڕێوەبەرایەتی $schoolName.")
                        }
                    }
                }
                NotificationNoticeType.ABSENCE_DISMISSAL_NOTICE -> {
                    when (lang) {
                        Language.ENGLISH -> "Final Dismissal Warning (15 Days Absence)" to buildString {
                            appendLine("Dear Parent of (${student.fullName}),")
                            appendLine("We inform you that the student's absence has reached 15 days, which is the final limit specified before dismissal.")
                            if (cleanDetails.isNotBlank()) appendLine("Details: $cleanDetails")
                            append("$schoolName Administration.")
                        }
                        else -> "ئاگاداری کۆتایی دەرکردن (١٥ ڕۆژ نەهاتن)" to buildString {
                            appendLine("بەڕێز باوانی قوتابی (${student.fullName})،")
                            appendLine("ئاگادارتان دەکەینەوە کە نەهاتنی قوتابی گەیشتووەتە ١٥ ڕۆژ، کە دواسنووری دیاریکراوە پێش دەرکردن.")
                            if (cleanDetails.isNotBlank()) appendLine("ووردەکاری: $cleanDetails")
                            append("بەڕێوەبەرایەتی $schoolName.")
                        }
                    }
                }
                NotificationNoticeType.BEHAVIORAL_NOTICE -> {
                    when (lang) {
                        Language.ENGLISH -> "Behavioral Notice" to buildString {
                            appendLine("Dear Parent of (${student.fullName}),")
                            appendLine("A behavioral note regarding the student was recorded with the class counselor at $schoolName.")
                            if (cleanDetails.isNotBlank()) appendLine("Note details: $cleanDetails")
                            append("We hope you visit the school to support the student's best interests.")
                        }
                        else -> "ئاگاداری ڕەفتاری" to buildString {
                            appendLine("بەڕێز باوانی قوتابی (${student.fullName})،")
                            appendLine("تێبینییەک لەسەر ڕەفتاری قوتابی لەلایەن ڕێنیشاندەری پۆلەوە لە $schoolName تۆمارکرا.")
                            if (cleanDetails.isNotBlank()) appendLine("وردەکاری تێبینی: $cleanDetails")
                            append("هیواخوازین سەردانی قوتابخانە بکەن بۆ بەرژەوەندی قوتابی.")
                        }
                    }
                }
                NotificationNoticeType.LOW_GRADE_ALERT -> {
                    when (lang) {
                        Language.ENGLISH -> "Academic Level Alert" to buildString {
                            appendLine("Dear Parent of (${student.fullName}),")
                            appendLine("We inform you of the need to follow up on the student's academic level in recent tests.")
                            if (cleanDetails.isNotBlank()) appendLine("Assessment details: $cleanDetails")
                            append("Regards, $schoolName Administration.")
                        }
                        else -> "ئاگاداری ئاستی خوێندن" to buildString {
                            appendLine("بەڕێز باوانی قوتابی (${student.fullName})،")
                            appendLine("ئاگادارتان دەکەینەوە لە پێویستی بەدواداچوون بۆ ئاستی خوێندنی قوتابی لە تاقیکردنەوەکانی دواییدا.")
                            if (cleanDetails.isNotBlank()) appendLine("ووردەکاری نرخاندن: $cleanDetails")
                            append("لەگەڵ ڕێزگرتن، بەڕێوەبەرایەتی $schoolName.")
                        }
                    }
                }
                NotificationNoticeType.GENERAL_ANNOUNCEMENT -> {
                    when (lang) {
                        Language.ENGLISH -> "Important School Announcement" to buildString {
                            appendLine("Dear Parent of (${student.fullName}),")
                            if (cleanDetails.isNotBlank()) appendLine(cleanDetails)
                            append("$schoolName Administration.")
                        }
                        else -> "ڕاگەیاندنی گرنگی قوتابخانە" to buildString {
                            appendLine("بەڕێز باوانی قوتابی (${student.fullName})،")
                            if (cleanDetails.isNotBlank()) appendLine(cleanDetails)
                            append("بەڕێوەبەرایەتی $schoolName.")
                        }
                    }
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
