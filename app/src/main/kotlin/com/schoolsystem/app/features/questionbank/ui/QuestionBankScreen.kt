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

private val questionTemplates = listOf(
    "فروع (أ / ب)" to "\n(أ) \n(ب) ",
    "فروع (أ / ب / ج)" to "\n(أ) \n(ب) \n(ج) ",
    "اختيارات" to "اختر الإجابة الصحيحة من بين الأقواس لما يلي:\n1- \n2- \n3- ",
    "صح أم خطأ" to "ضع كلمة (صح) أمام العبارة الصحيحة وكلمة (خطأ) أمام العبارة الخاطئة:\n1- \n2- ",
    "علل" to "علل ما يلي تعليلاً علمياً دقيقاً:\n1- \n2- ",
    "عرّف" to "عرّف المفاهيم والمصطلحات التالية واذكر مثالاً توضيحياً عنها:\n1- ",
    "قارن" to "قارن بين المصطلحات والمفاهيم التالية مع ذكر النقاط الأساسية:\n"
)

@Composable
fun QuestionBankScreen(
    service: SchoolService,
    schoolProfile: SchoolProfile? = null
) {
    val allSubjects = remember { SubjectRepository().all() }
    val subjects = remember(allSubjects, schoolProfile) {
        if (schoolProfile == null) allSubjects
        else allSubjects.filter { it.stage == schoolProfile.stage.dbStage }
    }
    val repository = remember { QuestionBankRepository() }

    var subjectId by remember(subjects) { mutableStateOf<Long?>(subjects.firstOrNull()?.id) }
    var tab by remember { mutableStateOf(0) }

    val subjectPicks = remember { mutableStateMapOf<Long?, SnapshotStateList<Pick>>() }

    var ministryText by remember { mutableStateOf("جمهورية العراق - وزارة التربية") }
    var schoolName by remember(schoolProfile) {
        mutableStateOf(schoolProfile?.name ?: "مدرسة الأمل النموذجية")
    }
    var examTitle by remember { mutableStateOf("الامتحان الشهري - الشهر الأول") }
    var gradeName by remember(schoolProfile) {
        mutableStateOf(schoolProfile?.let { SchoolProfileStore.gradesFor(it.stage).first() } ?: "الأول متوسط")
    }
    var durationText by remember { mutableStateOf("الوقت: ساعة واحدة") }
    var teacherName by remember { mutableStateOf("أستاذ المادة المحترم") }
    var examNote by remember { mutableStateOf("ملاحظة: الإجابة عن جميع الأسئلة الآتية.") }
    var answerLines by remember { mutableStateOf("0") }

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
                    title = "تم تصدير ملف الأسئلة / الامتحان"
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
        PageHeader("بنك الأسئلة", "إدارة الأسئلة وتوليد الامتحانات الوزارية")

        TabRow(selectedTabIndex = tab) {
            listOf("إنشاء ورقة الامتحان", "مكتبة الأسئلة").forEachIndexed { index, label ->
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
                    title = "1. بيانات الورقة والترويسة الامتحانية",
                    subtitle = "$ministryText • $schoolName • $gradeName • $durationText",
                    trailingContent = {
                        TextButton(onClick = { showAdvancedHeader = !showAdvancedHeader }) {
                            Text(if (showAdvancedHeader) "إخفاء الترويسة" else "تعديل الترويسة والقالب")
                        }
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("قوالب الدول والوزارات:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            listOf(
                                "🇮🇶 العراق" to "جمهورية العراق - وزارة التربية",
                                "🇸🇦 السعودية" to "المملكة العربية السعودية - وزارة التعليم",
                                "🇰🇼 الكويت" to "دولة الكويت - وزارة التربية",
                                "🇪🇬 مصر" to "جمهورية مصر العربية - وزارة التربية والتعليم",
                                "🌐 مخصص / دولي" to "المؤسسة التعليمية"
                            ).forEach { (label, presetMinistry) ->
                                FilterChip(
                                    selected = ministryText == presetMinistry,
                                    onClick = { ministryText = presetMinistry },
                                    label = { Text(label) }
                                )
                            }
                        }
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
                            TextEntry("الدولة / الوزارة", ministryText, { ministryText = it }, Modifier.weight(1.2f))
                            TextEntry("عنوان الامتحان", examTitle, { examTitle = it }, Modifier.weight(1.2f))
                            TextEntry("الصف", gradeName, { gradeName = it }, Modifier.weight(1f))
                        }
                        if (showAdvancedHeader) {
                            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
                                TextEntry("اسم المدرسة", schoolName, { schoolName = it }, Modifier.weight(1f))
                                TextEntry("الوقت", durationText, { durationText = it }, Modifier.weight(1f))
                                TextEntry("مدرس المادة", teacherName, { teacherName = it }, Modifier.weight(1f))
                                TextEntry("أسطر الإجابة", answerLines, { answerLines = it }, Modifier.weight(0.7f))
                            }
                            TextEntry("الملاحظة", examNote, { examNote = it }, Modifier.fillMaxWidth())
                        }
                    }
                }

                SectionCard(
                    title = "2. إضافة سؤال للورقة مباشرة",
                    subtitle = "اكتب السؤال هنا ليُضاف للورقة ويُحفظ تلقائياً في البنك",
                    trailingContent = {
                        TextButton(onClick = { showSavedPicker = !showSavedPicker }) {
                            Text(
                                if (showSavedPicker) "إخفاء المحفوظة (${allSubjectQuestions.size})"
                                else "اختيار من المحفوظة (${allSubjectQuestions.size})"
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
                            Text("قوالب:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            label = { Text("نص السؤال") },
                            placeholder = { Text("اكتب السؤال أو استخدم القوالب أعلاه...") },
                            singleLine = false,
                            minLines = 3,
                            maxLines = 8,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                            TextEntry("الإجابة النموذجية (اختياري)", quickAnswer, { quickAnswer = it }, Modifier.weight(1.5f))
                            TextEntry("الدرجة", quickMarks, { quickMarks = it }, Modifier.weight(0.5f))
                            ActionButton(
                                label = "إضافة للورقة",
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
                    title = "3. أسئلة الورقة الجاهزة (${activePicks.size})",
                    subtitle = "المجموع: ${marks.sumOf { it ?: 0 }} درجة"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (activePicks.isEmpty()) {
                            EmptyStateBox(
                                title = "لم تضف أي سؤال للورقة بعد",
                                subtitle = "اكتب سؤالاً في الخطوة 2 أو اختر من الأسئلة المحفوظة",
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
                                    }
                                )
                                export("exam-paper") { PdfReportService.exportExamPaper(data, it) }
                            }) { Text("تصدير وطباعة ورقة الامتحان") }

                            OutlinedButton(enabled = ready, onClick = {
                                val title = "نموذج الإجابة: $name - $gradeName"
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
                            }) { Text("تصدير نموذج الإجابة") }
                        }
                    }
                }
            }

            else -> SectionCard(
                title = "مكتبة الأسئلة ($totalQuestions سؤال)",
                subtitle = "بحث وترشيح مباشر من قاعدة البيانات",
                icon = Icons.Outlined.Quiz
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextEntry("ابحث في الأسئلة", query, { query = it; page = 0 }, Modifier.fillMaxWidth())
                    DataTableHeader(listOf("نص السؤال", "الإجابة النموذجية"))
                    if (currentQuestions.isEmpty()) {
                        EmptyStateBox(
                            title = "لا توجد أسئلة مطابقة",
                            subtitle = "أضف أسئلة جديدة من تبويب «إضافة سؤال»",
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
