package com.schoolsystem.app.core.i18n

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.LayoutDirection
import com.schoolsystem.app.core.config.AppConfig
import java.io.File
import java.nio.charset.StandardCharsets.UTF_8

enum class Language(val code: String, val shortCode: String, val displayName: String, val displayNameKey: String, val isRtl: Boolean) {
    ARABIC("ar", "AR", "العربية", "lang_arabic", true),
    ENGLISH("en", "EN", "English", "lang_english", false),
    KURDISH("ku", "KU", "کوردی", "lang_kurdish", true);

    val isAvailable: Boolean get() = I18n.hasDictionary(code)

    companion object {
        fun fromCode(code: String): Language {
            val matched = entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
            if (matched == null && !code.equals("ar", ignoreCase = true)) {
                System.err.println("⚠️ Unknown language code '$code', falling back to Arabic (ar).")
            }
            return matched ?: ARABIC
        }
    }
}

object I18n {
    private var activeLanguageState by mutableStateOf(Language.ARABIC)
    private val dictionaries = mutableMapOf<String, Map<String, String>>()
    private val settingsFile: File by lazy {
        AppConfig.dataDirectory.resolve("settings.json").toFile()
    }
    private val externalLocalesDir: File by lazy {
        AppConfig.dataDirectory.resolve("locales").toFile()
    }

    val currentLanguage: Language get() = activeLanguageState
    val isRtl: Boolean get() = activeLanguageState.isRtl

    val layoutDirection: LayoutDirection
        get() = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    init {
        loadSettingsAndLocales()
    }

    private fun loadSettingsAndLocales() {
        syncExternalLocales()
        val savedCode = loadSavedLanguageCode()
        val lang = Language.fromCode(savedCode)
        activeLanguageState = lang
        ensureLoaded(Language.ARABIC.code)
        ensureLoaded(lang.code)
    }

    private fun syncExternalLocales() {
        try {
            externalLocalesDir.mkdirs()
            Language.entries.forEach { lang ->
                val code = lang.code
                val extFile = File(externalLocalesDir, "$code.json")
                val stream = I18n::class.java.getResourceAsStream("/locales/$code.json")
                if (stream != null) {
                    val resourceBytes = stream.readBytes()
                    val resourceJson = String(resourceBytes, UTF_8)
                    val resourceVersion = readSchemaVersion(resourceJson).coerceAtLeast(1)

                    if (!extFile.exists()) {
                        extFile.writeBytes(resourceBytes)
                    } else {
                        val extJson = try { extFile.readText(UTF_8) } catch (_: Exception) { "" }
                        val extVersion = readSchemaVersion(extJson)
                        if (extVersion <= resourceVersion || extJson != resourceJson) {
                            extFile.writeBytes(resourceBytes)
                        }
                    }
                }
            }
        } catch (_: Exception) {}
    }

    private fun readSchemaVersion(json: String): Int {
        val regex = Regex("\"_schema_version\"\\s*:\\s*\"?(\\d+)\"?")
        val match = regex.find(json) ?: return 0
        return match.groupValues[1].toIntOrNull() ?: 0
    }

    private fun loadSavedLanguageCode(): String {
        return try {
            if (settingsFile.exists()) {
                val json = settingsFile.readText(UTF_8)
                extractJsonValue(json, "language") ?: "ar"
            } else {
                "ar"
            }
        } catch (_: Exception) {
            "ar"
        }
    }

    fun setLanguage(language: Language) {
        activeLanguageState = language
        ensureLoaded(Language.ARABIC.code)
        ensureLoaded(language.code)
        saveSettings(language.code)
    }

    fun hasDictionary(code: String): Boolean {
        ensureLoaded(code)
        return dictionaries[code]?.isNotEmpty() == true
    }

    fun t(key: String, vararg args: Any, named: Map<String, Any> = emptyMap()): String {
        val currentDict = getOrLoadDict(activeLanguageState.code)
        var value = currentDict[key]

        if (value.isNullOrBlank() && activeLanguageState != Language.ARABIC) {
            val arDict = getOrLoadDict(Language.ARABIC.code)
            value = arDict[key]
        }

        val raw = value?.takeIf { it.isNotBlank() } ?: key
        if (args.isEmpty() && named.isEmpty()) return raw

        var formatted = raw
        args.forEachIndexed { index, arg ->
            formatted = formatted.replace("{$index}", arg.toString())
        }
        named.forEach { (name, v) ->
            formatted = formatted.replace("{$name}", v.toString())
        }
        return formatted
    }

    fun tPlural(key: String, count: Int, vararg args: Any): String {
        val category = pluralCategory(activeLanguageState.code, count)
        val candidates = listOf("${key}_$category", "${key}_other", key)
        val chosenKey = candidates.firstOrNull { hasKey(it) } ?: key
        return t(chosenKey, *args, named = mapOf("count" to count))
    }

    private fun hasKey(key: String): Boolean =
        getOrLoadDict(activeLanguageState.code).containsKey(key) ||
                getOrLoadDict(Language.ARABIC.code).containsKey(key)

    private fun pluralCategory(code: String, n: Int): String {
        return when (code) {
            "ar" -> when {
                n == 0 -> "zero"
                n == 1 -> "one"
                n == 2 -> "two"
                n in 3..10 -> "few"
                n in 11..99 -> "many"
                else -> "other"
            }
            "ku" -> if (n == 1) "one" else "other"
            else -> if (n == 1) "one" else "other"
        }
    }

    private fun getOrLoadDict(code: String): Map<String, String> {
        return dictionaries[code] ?: run {
            ensureLoaded(code)
            dictionaries[code] ?: emptyMap()
        }
    }

    private fun ensureLoaded(code: String) {
        if (dictionaries.containsKey(code)) return
        val map = mutableMapOf<String, String>()

        // 0. Fallback bulletproof default keys
        map.putAll(getDefaultKeysFor(code))

        try {
            val resourcePath = "/locales/$code.json"
            val stream = I18n::class.java.getResourceAsStream(resourcePath)
            if (stream != null) {
                val json = String(stream.readBytes(), UTF_8)
                map.putAll(parseSimpleJsonMap(json))
            }
        } catch (_: Exception) {}

        try {
            if (externalLocalesDir.exists()) {
                val extFile = File(externalLocalesDir, "$code.json")
                if (extFile.exists()) {
                    val json = extFile.readText(UTF_8)
                    map.putAll(parseSimpleJsonMap(json))
                }
            }
        } catch (_: Exception) {}

        dictionaries[code] = map
    }

    private fun getDefaultKeysFor(code: String): Map<String, String> {
        return when (code) {
            "ar" -> mapOf(
                "activate_full_version" to "تفعيل النسخة الكاملة",
                "trial_period_banner_zero" to "الفترة التجريبية منتهية",
                "trial_period_banner_one" to "يوم واحد متبقٍ للتجربة",
                "trial_period_banner_two" to "يومان متبقيان للتجربة",
                "trial_period_banner_few" to "متبقٍ {count} أيام للتجربة",
                "trial_period_banner_many" to "متبقٍ {count} يوماً للتجربة",
                "trial_period_banner_other" to "متبقٍ {count} يوماً للتجربة",
                "schedules_screen_title" to "المواد والجداول",
                "schedules_screen_subtitle" to "تعديل جدول كل صف، جدول الامتحانات، والمواد الدراسية",
                "tab_timetable_edit" to "تعديل جدول صف",
                "tab_exam_schedule" to "جدول الامتحانات",
                "tab_subjects" to "المواد الدراسية",
                "country_iraq" to "العراق",
                "country_stage_format" to "{0} • {1}",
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
                "subject_islamic" to "التربية الإسلامية",
                "subject_arabic" to "اللغة العربية",
                "subject_reading" to "القراءة",
                "subject_english" to "اللغة الإنكليزية",
                "subject_math" to "الرياضيات",
                "subject_science" to "العلوم",
                "subject_social" to "الاجتماعيات",
                "subject_national" to "التربية الوطنية",
                "subject_ethics" to "التربية الأخلاقية",
                "subject_computer" to "الحاسوب",
                "subject_art" to "التربية الفنية",
                "subject_sports" to "التربية الرياضية",
                "subject_anthem" to "النشيد",
                "subject_calligraphy" to "الخط",
                "subject_biology" to "الأحياء",
                "subject_physics" to "الفيزياء",
                "subject_chemistry" to "الكيمياء",
                "edit_header" to "تعديل البيانات الأساسية",
                "hide_header" to "إخفاء البيانات الأساسية",
                "country_ministry" to "الدولة / الوزارة",
                "exam_title_label" to "عنوان الامتحان",
                "grade_label" to "الصف",
                "school_name_label" to "اسم المدرسة",
                "duration_label" to "الوقت",
                "subject_teacher_label" to "مدرس المادة",
                "answer_lines_label" to "أسطر الإجابة",
                "note_label" to "الملاحظة",
                "select_from_saved" to "اختيار من المحفوظة ({0})",
                "hide_saved" to "إخفاء المحفوظة ({0})",
                "templates_label" to "قوالب:",
                "question_prompt_label" to "نص السؤال",
                "question_prompt_placeholder" to "اكتب السؤال أو استخدم القوالب أعلاه...",
                "sample_answer_optional" to "الإجابة النموذجية (اختياري)",
                "marks_label" to "الدرجة",
                "add_to_paper" to "إضافة للورقة",
                "template_branches_ab" to "فروع (أ / ب)",
                "template_branches_abc" to "فروع (أ / ب / ج)",
                "template_mcq" to "اختيارات (MCQ)",
                "template_true_false" to "صح أم خطأ",
                "template_fill_blanks" to "فراغات",
                "template_matching" to "مزاوجة (أ/ب)",
                "template_explain" to "علل وتفسير",
                "template_define" to "عرّف ومصطلحات",
                "template_compare" to "مقارنة وفروق",
                "template_skip_note" to "ملاحظة ترك سؤال",
                "default_ministry_text" to "جمهورية العراق - وزارة التربية",
                "default_school_name" to "مدرسة الأمل النموذجية",
                "default_exam_title" to "الامتحان الشهري - الشهر الأول",
                "default_duration_text" to "الوقت: ساعة واحدة",
                "default_teacher_name" to "أستاذ المادة المحترم",
                "default_exam_note" to "ملاحظة: الإجابة عن جميع الأسئلة الآتية.",
                "default_school_code" to "3243",
                "school_code_label" to "رمز المدرسة / الرقم",
                "academic_year_label" to "العام الدراسي",
                "day_sunday" to "الأحد",
                "day_monday" to "الإثنين",
                "day_tuesday" to "الثلاثاء",
                "day_wednesday" to "الأربعاء",
                "day_thursday" to "الخميس",
                "day_friday" to "الجمعة",
                "day_saturday" to "السبت",
                "export_exam_paper_btn" to "تصدير وطباعة ورقة الامتحان",
                "export_answer_key_btn" to "تصدير نموذج الإجابة",
                "search_questions_label" to "ابحث في الأسئلة",
                "col_question_text" to "نص السؤال",
                "col_model_answer" to "الإجابة النموذجية",
                "section_prefix" to "شعبة {0}",
                "period_col" to "الحصة"
            )
            "en" -> mapOf(
                "activate_full_version" to "Activate Full Version",
                "trial_period_banner_one" to "1 day left in trial",
                "trial_period_banner_other" to "{count} days left in trial",
                "schedules_screen_title" to "Lessons & Schedule",
                "schedules_screen_subtitle" to "Edit class timetables, exam schedules, and subjects",
                "tab_timetable_edit" to "Class Timetable",
                "tab_exam_schedule" to "Exam Schedule",
                "tab_subjects" to "Subjects",
                "country_iraq" to "Iraq",
                "country_stage_format" to "{0} • {1}",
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
                "subject_islamic" to "Islamic Education",
                "subject_arabic" to "Arabic Language",
                "subject_reading" to "Reading",
                "subject_english" to "English Language",
                "subject_math" to "Mathematics",
                "subject_science" to "Science",
                "subject_social" to "Social Studies",
                "subject_national" to "National Education",
                "subject_ethics" to "Ethics & Morals",
                "subject_computer" to "Computer Science",
                "subject_art" to "Art Education",
                "subject_sports" to "Physical Education",
                "subject_anthem" to "Anthem",
                "subject_calligraphy" to "Calligraphy",
                "subject_biology" to "Biology",
                "subject_physics" to "Physics",
                "subject_chemistry" to "Chemistry",
                "edit_header" to "Edit Information",
                "hide_header" to "Hide Information",
                "country_ministry" to "Country / Ministry",
                "exam_title_label" to "Exam Title",
                "grade_label" to "Grade",
                "school_name_label" to "School Name",
                "duration_label" to "Duration",
                "subject_teacher_label" to "Subject Teacher",
                "answer_lines_label" to "Answer Lines",
                "note_label" to "Note",
                "select_from_saved" to "Select from Saved ({0})",
                "hide_saved" to "Hide Saved ({0})",
                "templates_label" to "Templates:",
                "question_prompt_label" to "Question Text",
                "question_prompt_placeholder" to "Type question here or use templates above...",
                "sample_answer_optional" to "Model Answer (Optional)",
                "marks_label" to "Marks",
                "add_to_paper" to "Add to Paper",
                "template_branches_ab" to "Branches (A / B)",
                "template_branches_abc" to "Branches (A / B / C)",
                "template_mcq" to "Multiple Choice (MCQ)",
                "template_true_false" to "True / False",
                "template_fill_blanks" to "Fill Blanks",
                "template_matching" to "Matching (A/B)",
                "template_explain" to "Reason / Explain",
                "template_define" to "Definitions",
                "template_compare" to "Compare",
                "template_skip_note" to "Skip Question Note",
                "default_ministry_text" to "Republic of Iraq - Ministry of Education",
                "default_school_name" to "Hope Model School",
                "default_exam_title" to "Monthly Exam - First Month",
                "default_duration_text" to "Duration: 1 Hour",
                "default_teacher_name" to "Subject Teacher",
                "default_exam_note" to "Note: Answer all the following questions.",
                "default_school_code" to "3243",
                "school_code_label" to "School Code",
                "academic_year_label" to "Academic Year",
                "day_sunday" to "Sunday",
                "day_monday" to "Monday",
                "day_tuesday" to "Tuesday",
                "day_wednesday" to "Wednesday",
                "day_thursday" to "Thursday",
                "day_friday" to "Friday",
                "day_saturday" to "Saturday",
                "export_exam_paper_btn" to "Export & Print Exam Paper",
                "export_answer_key_btn" to "Export Answer Key",
                "search_questions_label" to "Search questions",
                "col_question_text" to "Question Text",
                "col_model_answer" to "Model Answer",
                "section_prefix" to "Section {0}",
                "period_col" to "Period"
            )
            "ku" -> mapOf(
                "activate_full_version" to "چالاککردنی وەشانی تەواو",
                "trial_period_banner_one" to "١ ڕۆژی تاقیکاری ماوە",
                "trial_period_banner_other" to "{count} ڕۆژی تاقیکاری ماوە",
                "schedules_screen_title" to "مادە و خشتەی خوێندن",
                "schedules_screen_subtitle" to "دەستکاریکردنی خشتەی پۆلەکان، تاقیکردنەوەکان و بابەتی خوێندن",
                "tab_timetable_edit" to "خشتەی پۆل",
                "tab_exam_schedule" to "خشتەی تاقیکردنەوەکان",
                "tab_subjects" to "بابەتەکان",
                "country_iraq" to "عێراق",
                "country_stage_format" to "{0} • {1}",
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
                "subject_islamic" to "پەروەردەی ئیسلامی",
                "subject_arabic" to "زمانی عەرەبی",
                "subject_reading" to "خوێندنەوە",
                "subject_english" to "زمانی ئینگلیزی",
                "subject_math" to "بیرکاری",
                "subject_science" to "زانست",
                "subject_social" to "کۆمەڵایەتی",
                "subject_national" to "پەروەردەی نیشتمانی",
                "subject_ethics" to "پەروەردەی ڕەوشت",
                "subject_computer" to "کۆمپیوتەر",
                "subject_art" to "پەروەردەی هونەری",
                "subject_sports" to "پەروەردەی وەرزشی",
                "subject_anthem" to "سرود",
                "subject_calligraphy" to "خەت",
                "subject_biology" to "زیندەوەرزانی",
                "subject_physics" to "فیزیا",
                "subject_chemistry" to "کیمیا",
                "edit_header" to "دەستکاریکردنی زانیاری بنەڕەتی",
                "hide_header" to "شاردمەوەی زانیاری بنەڕەتی",
                "country_ministry" to "وڵات / وەزارەت",
                "exam_title_label" to "ناوی تاقیکردنەوە",
                "grade_label" to "پۆل",
                "school_name_label" to "ناوی قوتابخانە",
                "duration_label" to "کات",
                "subject_teacher_label" to "مامۆستای بابەت",
                "answer_lines_label" to "دێڕەکانی وەڵام",
                "note_label" to "تێبینی",
                "select_from_saved" to "هەڵبژاردن لە پاشەکەوتکراوەکان ({0})",
                "hide_saved" to "شاردمەوەی پاشەکەوتکراوەکان ({0})",
                "templates_label" to "قاڵبەکان:",
                "question_prompt_label" to "دەقی پرسیار",
                "question_prompt_placeholder" to "پرسیار بنووسە یان قاڵبەکانی سەرەوە بەکاربهێنە...",
                "sample_answer_optional" to "وەڵامی نموونەیی (ئارەزوومەندانە)",
                "marks_label" to "نمرە",
                "add_to_paper" to "زیادکردن بۆ پەڕە",
                "template_branches_ab" to "تاکەکان (أ / ب)",
                "template_branches_abc" to "تاکەکان (أ / ب / ج)",
                "template_mcq" to "هەڵبژاردن (MCQ)",
                "template_true_false" to "ڕاست یان هەڵە",
                "template_fill_blanks" to "بۆشاییەکان",
                "template_matching" to "جووتکردن (أ/ب)",
                "template_explain" to "هۆکار و ڕوونکردنەوە",
                "template_define" to "پێناسەکان",
                "template_compare" to "بەراوردکردن",
                "template_skip_note" to "تێبینی وازهێنان لە پرسیار",
                "default_ministry_text" to "کۆماری عێراق - وەزارەتی پەروەردە",
                "default_school_name" to "قوتابخانەی ئاواتی نموونەیی",
                "default_exam_title" to "تاقیکردنەوەی مانگانە - مانگی یەکەم",
                "default_duration_text" to "کات: ۱ کاتژمێر",
                "default_teacher_name" to "مامۆستای بەڕێزی بابەت",
                "default_exam_note" to "تێبینی: وەڵامی سەرجەم پرسیارەکانی خوارەوە بدەرەوە.",
                "default_school_code" to "3243",
                "school_code_label" to "کۆدی قوتابخانە",
                "academic_year_label" to "ساڵی خوێندن",
                "day_sunday" to "یەکشەممە",
                "day_monday" to "دووشەممە",
                "day_tuesday" to "سێشەممە",
                "day_wednesday" to "چوارشەممە",
                "day_thursday" to "پێنجشەممە",
                "day_friday" to "هەینی",
                "day_saturday" to "شەممە",
                "export_exam_paper_btn" to "هەناردەکردن و چاپکردنی پەڕەی تاقیکردنەوە",
                "export_answer_key_btn" to "هەناردەکردن و نموونەی وەڵام",
                "search_questions_label" to "گەڕان لە پرسیارەکان",
                "col_question_text" to "دەقی پرسیار",
                "col_model_answer" to "وەڵامی نموونەیی",
                "section_prefix" to "شۆبە {0}",
                "period_col" to "خۆت"
            )
            else -> emptyMap()
        }
    }

    private fun saveSettings(langCode: String) {
        try {
            AppConfig.dataDirectory.toFile().mkdirs()
            val json = "{\n  \"language\": \"$langCode\"\n}"
            settingsFile.writeText(json, UTF_8)
        } catch (_: Exception) {}
    }

    fun initialize() {
        loadSettingsAndLocales()
    }

    private fun parseSimpleJsonMap(json: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        val regex = Regex("\"([^\"]+)\"\\s*:\\s*\"((?:\\\\\"|[^\"])*)\"")
        regex.findAll(json).forEach { match ->
            val key = match.groupValues[1]
            if (key == "_schema_version") return@forEach
            val value = match.groupValues[2]
                .replace("\\\\", "\\")
                .replace("\\\"", "\"")
                .replace("\\n", "\n")
                .replace("\\r", "\r")
                .replace("\\t", "\t")
            result[key] = value
        }
        return result
    }

    private fun extractJsonValue(json: String, key: String): String? {
        val regex = Regex("\"$key\"\\s*:\\s*\"([^\"]+)\"")
        return regex.find(json)?.groupValues?.get(1)
    }
}
