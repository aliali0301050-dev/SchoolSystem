package com.schoolsystem.app.features.questionbank.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Preview
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.schoolsystem.app.core.config.AppConfig
import com.schoolsystem.app.core.config.SchoolProfile
import com.schoolsystem.app.core.config.SchoolProfileStore
import com.schoolsystem.app.core.reports.ExamPaperData
import com.schoolsystem.app.core.reports.ExamQuestion
import com.schoolsystem.app.core.reports.PdfReportService
import com.schoolsystem.app.core.reports.ReportHeader
import com.schoolsystem.app.features.questionbank.data.QuestionBankRepository
import com.schoolsystem.app.features.grades.data.SubjectRepository
import com.schoolsystem.app.core.security.SchoolService
import com.schoolsystem.app.designsystem.components.ActionButton
import com.schoolsystem.app.designsystem.components.DataTableHeader
import com.schoolsystem.app.designsystem.components.EmptyStateBox
import com.schoolsystem.app.designsystem.components.PageHeader
import com.schoolsystem.app.designsystem.components.PaginationControls
import com.schoolsystem.app.designsystem.components.SectionCard
import com.schoolsystem.app.designsystem.components.StatusBadge
import com.schoolsystem.app.designsystem.components.StatusType
import com.schoolsystem.app.designsystem.components.SubjectPicker
import com.schoolsystem.app.designsystem.components.TextEntry
import com.schoolsystem.app.designsystem.components.NotificationManager
import com.schoolsystem.app.domain.NewQuestion
import java.nio.file.Path
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class Pick(val prompt: String, val answer: String, val marks: String = "10")
private data class QuestionDraft(
    val prompt: String = "",
    val answer: String = ""
)

@Composable
private fun getQuestionTemplates() = listOf(
    com.schoolsystem.app.core.i18n.I18n.t("template_branches_ab") to "\n(أ) \n(ب) ",
    com.schoolsystem.app.core.i18n.I18n.t("template_branches_abc") to "\n(أ) \n(ب) \n(ج) ",
    com.schoolsystem.app.core.i18n.I18n.t("template_mcq") to "اختر الإجابة الصحيحة من بين الأقواس لما يلي:\n1- \n2- \n3- ",
    com.schoolsystem.app.core.i18n.I18n.t("template_true_false") to "ضع كلمة (صح) أمام العبارة الصحيحة وكلمة (خطأ) مع تصحيح الخطأ:\n1- \n2- ",
    com.schoolsystem.app.core.i18n.I18n.t("template_fill_blanks") to "أكمل الفراغات الآتية بما يناسبها علمياً:\n1- \n2- ",
    com.schoolsystem.app.core.i18n.I18n.t("template_matching") to "زاوج بين عناصر القائمة (أ) وما يناسبها من القائمة (ب):\nالقائمة أ: [1- ...]  |  القائمة ب: [أ- ...]",
    com.schoolsystem.app.core.i18n.I18n.t("template_explain") to "علل ما يلي تعليلاً علمياً دقيقاً:\n1- \n2- ",
    com.schoolsystem.app.core.i18n.I18n.t("template_define") to "عرّف المفاهيم والمصطلحات التالية واذكر مثالاً عنها:\n1- ",
    com.schoolsystem.app.core.i18n.I18n.t("template_compare") to "قارن بين المصطلحات التالية مع ذكر النقاط الأساسية:\n1- ",
    com.schoolsystem.app.core.i18n.I18n.t("template_skip_note") to "ملاحظة: الإجابة عن أربعة أسئلة فقط (لكل سؤال 10 درجات)."
)

@Composable
fun QuestionBankScreen(
    service: SchoolService,
    schoolProfile: SchoolProfile? = null
) {
    val questionTemplates = getQuestionTemplates()
    val allSubjects = remember { SubjectRepository().all() }
    val subjects = remember(allSubjects, schoolProfile) {
        if (schoolProfile == null) allSubjects
        else allSubjects.filter { it.stage == schoolProfile.stage.dbStage }
    }
    val repository = remember { QuestionBankRepository() }

    var subjectId by remember(subjects) { mutableStateOf<Long?>(subjects.firstOrNull()?.id) }
    var tab by remember { mutableStateOf(0) }

    val subjectPicks = remember { mutableStateMapOf<Long?, SnapshotStateList<Pick>>() }

    var ministryText by remember { mutableStateOf(com.schoolsystem.app.core.i18n.I18n.t("default_ministry_text")) }
    var schoolName by remember(schoolProfile) {
        mutableStateOf(schoolProfile?.name ?: com.schoolsystem.app.core.i18n.I18n.t("default_school_name"))
    }
    var examTitle by remember { mutableStateOf(com.schoolsystem.app.core.i18n.I18n.t("default_exam_title")) }
    var gradeName by remember(schoolProfile) {
        mutableStateOf(schoolProfile?.let { SchoolProfileStore.gradesFor(it.stage).first() } ?: com.schoolsystem.app.core.i18n.I18n.t("grade_middle_1"))
    }
    var durationText by remember { mutableStateOf(com.schoolsystem.app.core.i18n.I18n.t("default_duration_text")) }
    var teacherName by remember { mutableStateOf(com.schoolsystem.app.core.i18n.I18n.t("default_teacher_name")) }
    var examNote by remember { mutableStateOf(com.schoolsystem.app.core.i18n.I18n.t("default_exam_note")) }
    var answerLines by remember { mutableStateOf("0") }

    val today = remember { java.time.LocalDate.now() }
    var examDateText by remember { mutableStateOf(today.toString()) }
    var examDayText by remember(examDateText, com.schoolsystem.app.core.i18n.I18n.currentLanguage) {
        val parsed = parseDate(examDateText)
        mutableStateOf(
            if (parsed != null) dayName(parsed)
            else when (today.dayOfWeek) {
                java.time.DayOfWeek.SUNDAY -> com.schoolsystem.app.core.i18n.I18n.t("day_sunday")
                java.time.DayOfWeek.MONDAY -> com.schoolsystem.app.core.i18n.I18n.t("day_monday")
                java.time.DayOfWeek.TUESDAY -> com.schoolsystem.app.core.i18n.I18n.t("day_tuesday")
                java.time.DayOfWeek.WEDNESDAY -> com.schoolsystem.app.core.i18n.I18n.t("day_wednesday")
                java.time.DayOfWeek.THURSDAY -> com.schoolsystem.app.core.i18n.I18n.t("day_thursday")
                java.time.DayOfWeek.FRIDAY -> com.schoolsystem.app.core.i18n.I18n.t("day_friday")
                java.time.DayOfWeek.SATURDAY -> com.schoolsystem.app.core.i18n.I18n.t("day_saturday")
                else -> ""
            }
        )
    }
    var examYearText by remember { mutableStateOf("${today.year}-${today.year + 1}") }

    var questionCount by remember { mutableIntStateOf(1) }
    val questionDrafts = remember { mutableStateListOf(QuestionDraft()) }
    var questionVersion by remember { mutableIntStateOf(0) }

    var query by remember { mutableStateOf("") }
    var page by remember { mutableStateOf(0) }
    val pageSize = 50

    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val totalQuestions = remember(subjectId, query, questionVersion) {
        repository.count(subjectId = subjectId, query = query)
    }
    val totalPages = maxOf(1, (totalQuestions + pageSize - 1) / pageSize)

    val currentQuestions = remember(subjectId, query, page, questionVersion) {
        repository.all(subjectId = subjectId, query = query, limit = pageSize, offset = page * pageSize)
    }

    val allSubjectQuestions = remember(subjectId, questionVersion) {
        repository.all(subjectId = subjectId, limit = 500, offset = 0)
    }

    fun selectSubject(id: Long?) {
        subjectId = id
        page = 0
    }

    fun subjectName(id: Long?) = subjects.firstOrNull { it.id == id }?.name

    fun export(prefix: String, write: (Path) -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
                val target = AppConfig.exportDirectory.resolve("$prefix-$stamp.pdf")
                withContext(Dispatchers.IO) { write(target) }
                NotificationManager.showSuccess("تم التصدير: $target")
                com.schoolsystem.app.designsystem.components.ExportActionManager.notifyExported(
                    path = target,
                    title = com.schoolsystem.app.core.i18n.I18n.t("exported_question_file_title")
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: Exception) {
                NotificationManager.showError(exception.message ?: "تعذر التصدير")
            } finally {
                busy = false
            }
        }
    }

    val activePicks = subjectPicks.getOrPut(subjectId) { mutableStateListOf() }
    val marks = activePicks.map { it.marks.toIntOrNull() }
    val marksValid = marks.all { it != null && it > 0 }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader(com.schoolsystem.app.core.i18n.I18n.t("question_bank"), com.schoolsystem.app.core.i18n.I18n.t("question_bank_subtitle"))

        TabRow(selectedTabIndex = tab) {
            listOf(com.schoolsystem.app.core.i18n.I18n.t("create_exam_paper"), com.schoolsystem.app.core.i18n.I18n.t("question_library")).forEachIndexed { index, label ->
                Tab(selected = tab == index, onClick = { tab = index }, text = { Text(label) })
            }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())

        SubjectPicker(subjects, subjectId) { selectSubject(it.id) }

        when (tab) {
            0 -> {
                var showAdvancedHeader by remember { mutableStateOf(false) }
                var quickPrompt by remember { mutableStateOf("") }
                var quickAnswer by remember { mutableStateOf("") }
                var quickMarks by remember { mutableStateOf("10") }
                var showSavedPicker by remember { mutableStateOf(false) }

                SectionCard(
                    title = com.schoolsystem.app.core.i18n.I18n.t("exam_header_data"),
                    subtitle = "$ministryText • $schoolName • $gradeName • $durationText",
                    trailingContent = {
                        TextButton(onClick = { showAdvancedHeader = !showAdvancedHeader }) {
                            Text(if (showAdvancedHeader) com.schoolsystem.app.core.i18n.I18n.t("hide_header") else com.schoolsystem.app.core.i18n.I18n.t("edit_header"))
                        }
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
                            com.schoolsystem.app.designsystem.components.DropdownSelectEntry(
                                label = com.schoolsystem.app.core.i18n.I18n.t("country_ministry"),
                                value = ministryText,
                                options = listOf(
                                    "جمهورية العراق - وزارة التربية",
                                    "اقليم كردستان - وزارة التربية",
                                    "Republic of Iraq - Ministry of Education",
                                    "Kurdistan Region - Ministry of Education"
                                ),
                                onValueChange = { ministryText = it },
                                modifier = Modifier.weight(1.2f)
                            )
                            com.schoolsystem.app.designsystem.components.DropdownSelectEntry(
                                label = com.schoolsystem.app.core.i18n.I18n.t("exam_title_label"),
                                value = examTitle,
                                options = listOf(
                                    "الامتحان الشهري - الشهر الأول",
                                    "الامتحان الشهري - الشهر الثاني",
                                    "امتحانات نصف السنة",
                                    "امتحانات نهاية السنة",
                                    "الامتحان الوزاري",
                                    "Monthly Exam - 1st Month",
                                    "Mid-Term Exam",
                                    "Final Exam"
                                ),
                                onValueChange = { examTitle = it },
                                modifier = Modifier.weight(1.2f)
                            )
                            TextEntry(com.schoolsystem.app.core.i18n.I18n.t("grade_label"), gradeName, { gradeName = it }, Modifier.weight(1f))
                        }
                        if (showAdvancedHeader) {
                            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
                                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("school_name_label"), schoolName, { schoolName = it }, Modifier.weight(1f))
                                com.schoolsystem.app.designsystem.components.DropdownSelectEntry(
                                    label = com.schoolsystem.app.core.i18n.I18n.t("duration_label"),
                                    value = durationText,
                                    options = listOf(
                                        "الوقت: ساعة واحدة",
                                        "الوقت: ساعتان",
                                        "الوقت: ساعة ونصف",
                                        "الوقت: ساعتان ونصف",
                                        "Duration: 1 Hour",
                                        "Duration: 2 Hours",
                                        "Duration: 1.5 Hours"
                                    ),
                                    onValueChange = { durationText = it },
                                    modifier = Modifier.weight(1f)
                                )
                                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("subject_teacher_label"), teacherName, { teacherName = it }, Modifier.weight(1f))
                                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("answer_lines_label"), answerLines, { answerLines = it }, Modifier.weight(0.7f))
                            }
                            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
                                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("sch_date"), examDateText, { examDateText = it }, Modifier.weight(1f))
                                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("sch_day"), examDayText, { examDayText = it }, Modifier.weight(1f))
                                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("academic_year_label"), examYearText, { examYearText = it }, Modifier.weight(1f))
                            }
                            TextEntry(com.schoolsystem.app.core.i18n.I18n.t("note_label"), examNote, { examNote = it }, Modifier.fillMaxWidth())
                        }
                    }
                }

                SectionCard(
                    title = com.schoolsystem.app.core.i18n.I18n.t("add_question_to_paper_step"),
                    subtitle = com.schoolsystem.app.core.i18n.I18n.t("add_question_to_paper_sub"),
                    trailingContent = {
                        TextButton(onClick = { showSavedPicker = !showSavedPicker }) {
                            Text(
                                if (showSavedPicker) com.schoolsystem.app.core.i18n.I18n.t("hide_saved", allSubjectQuestions.size)
                                else com.schoolsystem.app.core.i18n.I18n.t("select_from_saved", allSubjectQuestions.size)
                            )
                        }
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(com.schoolsystem.app.core.i18n.I18n.t("templates_label"), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            questionTemplates.forEach { (label, snippet) ->
                                AssistChip(
                                    onClick = {
                                        quickPrompt = if (quickPrompt.isBlank()) snippet.trimStart('\n')
                                        else quickPrompt.trimEnd() + snippet
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = quickPrompt,
                            onValueChange = { quickPrompt = it },
                            label = { Text(com.schoolsystem.app.core.i18n.I18n.t("question_prompt_label")) },
                            placeholder = { Text(com.schoolsystem.app.core.i18n.I18n.t("question_prompt_placeholder")) },
                            singleLine = false,
                            minLines = 3,
                            maxLines = 8,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                            TextEntry(com.schoolsystem.app.core.i18n.I18n.t("sample_answer_optional"), quickAnswer, { quickAnswer = it }, Modifier.weight(1.5f))
                            TextEntry(com.schoolsystem.app.core.i18n.I18n.t("marks_label"), quickMarks, { quickMarks = it }, Modifier.weight(0.5f))
                            ActionButton(
                                label = com.schoolsystem.app.core.i18n.I18n.t("add_to_paper"),
                                icon = Icons.Outlined.AddCircleOutline,
                                enabled = subjectId != null && quickPrompt.isNotBlank() && !busy
                            ) {
                                val promptText = quickPrompt.trim()
                                val answerText = quickAnswer.trim()
                                val markVal = quickMarks.toIntOrNull()?.takeIf { it > 0 }?.toString() ?: "10"
                                runCatching {
                                    val alreadyInDb = allSubjectQuestions.any {
                                        it.prompt.trim().equals(promptText, ignoreCase = true)
                                    }
                                    if (!alreadyInDb) {
                                        service.addQuestions(subjectId, listOf(NewQuestion(promptText, answerText)))
                                        questionVersion++
                                    }
                                    if (activePicks.none { it.prompt.trim().equals(promptText, ignoreCase = true) }) {
                                        activePicks.add(Pick(promptText, answerText, markVal))
                                    }
                                }.onSuccess {
                                    quickPrompt = ""
                                    quickAnswer = ""
                                    NotificationManager.showSuccess("تمت إضافة السؤال إلى الورقة")
                                }.onFailure {
                                    NotificationManager.showError(it.message ?: "تعذر إضافة السؤال")
                                }
                            }
                        }

                        if (showSavedPicker) {
                            HorizontalDivider()
                            if (allSubjectQuestions.isEmpty()) {
                                Text("لا توجد أسئلة محفوظة لهذه المادة بعد.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                allSubjectQuestions.forEach { q ->
                                    val chosen = activePicks.any { it.prompt == q.prompt }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(
                                            checked = chosen,
                                            onCheckedChange = { checked ->
                                                if (!checked) activePicks.removeAll { it.prompt == q.prompt }
                                                else if (!chosen) activePicks.add(Pick(q.prompt, q.answer))
                                            }
                                        )
                                        Text(q.prompt, Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                SectionCard(
                    title = com.schoolsystem.app.core.i18n.I18n.t("ready_paper_questions_count", activePicks.size),
                    subtitle = com.schoolsystem.app.core.i18n.I18n.t("total_marks_sum", marks.sumOf { it ?: 0 })
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (activePicks.isEmpty()) {
                            EmptyStateBox(
                                title = com.schoolsystem.app.core.i18n.I18n.t("no_questions_in_paper_title"),
                                subtitle = com.schoolsystem.app.core.i18n.I18n.t("no_questions_in_paper_sub"),
                                icon = Icons.Outlined.Quiz
                            )
                        }
                        activePicks.forEachIndexed { i, pick ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("س${i + 1}: ${pick.prompt}", Modifier.weight(1f))
                                OutlinedTextField(
                                    value = pick.marks,
                                    onValueChange = { activePicks[i] = pick.copy(marks = it) },
                                    label = { Text("الدرجة") },
                                    isError = marks[i] == null,
                                    singleLine = true,
                                    modifier = Modifier.width(90.dp)
                                )
                                TextButton(onClick = { activePicks.add(i - 1, activePicks.removeAt(i)) }, enabled = i > 0) {
                                    Text("أعلى")
                                }
                                TextButton(onClick = { activePicks.add(i + 1, activePicks.removeAt(i)) }, enabled = i < activePicks.lastIndex) {
                                    Text("أسفل")
                                }
                                IconButton(onClick = { activePicks.removeAt(i) }) {
                                    Icon(Icons.Outlined.Clear, contentDescription = "إزالة من الورقة")
                                }
                            }
                        }
                        val name = subjectName(subjectId)
                        val ready = activePicks.isNotEmpty() && marksValid && name != null && !busy
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(enabled = ready, onClick = {
                                val lines = answerLines.toIntOrNull()?.coerceIn(0, 20) ?: 0
                                val data = ExamPaperData(
                                    ministry = ministryText,
                                    schoolName = schoolName,
                                    examTitle = examTitle,
                                    duration = durationText,
                                    grade = gradeName,
                                    subjectName = name.orEmpty(),
                                    note = examNote,
                                    teacherName = teacherName,
                                    detailedQuestions = activePicks.map {
                                        ExamQuestion(it.prompt, it.marks.toInt(), answerLines = lines)
                                    },
                                    date = examDateText,
                                    dayName = examDayText,
                                    year = examYearText
                                )
                                export("exam-paper") { PdfReportService.exportExamPaper(data, it) }
                            }) { Text(com.schoolsystem.app.core.i18n.I18n.t("export_exam_paper_btn")) }

                            OutlinedButton(enabled = ready, onClick = {
                                val title = com.schoolsystem.app.core.i18n.I18n.t("answer_model_title", name.orEmpty(), gradeName)
                                val lines = activePicks.mapIndexed { i, p ->
                                    "س${i + 1} (${p.marks} درجة): ${p.prompt}\nالجواب: ${p.answer}"
                                }
                                export("answer-key") {
                                    PdfReportService.export(
                                        title = title,
                                        lines = lines,
                                        target = it,
                                        header = ReportHeader(schoolName = schoolName)
                                    )
                                }
                            }) { Text(com.schoolsystem.app.core.i18n.I18n.t("export_answer_key_btn")) }
                        }
                    }
                }
            }

            else -> SectionCard(
                title = com.schoolsystem.app.core.i18n.I18n.t("question_library_count", totalQuestions),
                subtitle = com.schoolsystem.app.core.i18n.I18n.t("question_library_sub"),
                icon = Icons.Outlined.Quiz
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextEntry(com.schoolsystem.app.core.i18n.I18n.t("search_questions_label"), query, { query = it; page = 0 }, Modifier.fillMaxWidth())
                    DataTableHeader(listOf(com.schoolsystem.app.core.i18n.I18n.t("col_question_text"), com.schoolsystem.app.core.i18n.I18n.t("col_model_answer")))
                    if (currentQuestions.isEmpty()) {
                        EmptyStateBox(
                            title = com.schoolsystem.app.core.i18n.I18n.t("no_matching_questions_title"),
                            subtitle = com.schoolsystem.app.core.i18n.I18n.t("no_matching_questions_sub"),
                            icon = Icons.Outlined.Quiz
                        )
                    } else {
                        currentQuestions.forEach { q ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(q.prompt, modifier = Modifier.weight(1.3f), style = MaterialTheme.typography.bodyMedium)
                                Text(q.answer.ifBlank { "—" }, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        }
                    }
                    PaginationControls(
                        currentPage = page,
                        totalPages = totalPages,
                        onPrevious = { if (page > 0) page-- },
                        onNext = { if (page + 1 < totalPages) page++ }
                    )
                }
            }
        }
    }
}

private fun dayName(date: java.time.LocalDate) = when (date.dayOfWeek) {
    java.time.DayOfWeek.SUNDAY -> com.schoolsystem.app.core.i18n.I18n.t("day_sunday")
    java.time.DayOfWeek.MONDAY -> com.schoolsystem.app.core.i18n.I18n.t("day_monday")
    java.time.DayOfWeek.TUESDAY -> com.schoolsystem.app.core.i18n.I18n.t("day_tuesday")
    java.time.DayOfWeek.WEDNESDAY -> com.schoolsystem.app.core.i18n.I18n.t("day_wednesday")
    java.time.DayOfWeek.THURSDAY -> com.schoolsystem.app.core.i18n.I18n.t("day_thursday")
    java.time.DayOfWeek.FRIDAY -> com.schoolsystem.app.core.i18n.I18n.t("day_friday")
    java.time.DayOfWeek.SATURDAY -> com.schoolsystem.app.core.i18n.I18n.t("day_saturday")
    else -> ""
}

private fun parseDate(text: String): java.time.LocalDate? {
    val normalized = text.trim().map { if (it.isDigit()) Character.digit(it, 10).toString() else it.toString() }
        .joinToString("")
    return runCatching { java.time.LocalDate.parse(normalized) }.getOrNull()
}
