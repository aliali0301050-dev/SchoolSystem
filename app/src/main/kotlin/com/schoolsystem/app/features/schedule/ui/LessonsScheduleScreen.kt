package com.schoolsystem.app.features.schedule.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.outlined.ArrowDropDown
import com.schoolsystem.app.core.config.AppConfig
import com.schoolsystem.app.core.config.SchoolProfile
import com.schoolsystem.app.core.config.SchoolProfileStore
import com.schoolsystem.app.core.i18n.I18n
import com.schoolsystem.app.core.reports.ExamScheduleEntry
import com.schoolsystem.app.core.reports.PdfReportService
import com.schoolsystem.app.core.reports.ReportHeader
import com.schoolsystem.app.designsystem.components.ActionButton
import com.schoolsystem.app.designsystem.components.EmptyStateBox
import com.schoolsystem.app.designsystem.components.ExportActionManager
import com.schoolsystem.app.designsystem.components.NotificationManager
import com.schoolsystem.app.designsystem.components.PageHeader
import com.schoolsystem.app.designsystem.components.SectionCard
import com.schoolsystem.app.designsystem.components.SubjectPicker
import com.schoolsystem.app.designsystem.components.TextEntry
import com.schoolsystem.app.domain.Subject
import com.schoolsystem.app.domain.User
import com.schoolsystem.app.features.grades.data.SubjectRepository
import com.schoolsystem.app.features.schedule.data.ExamRow
import com.schoolsystem.app.features.schedule.data.TimetableSlot
import com.schoolsystem.app.features.schedule.domain.ScheduleService
import java.nio.file.Path
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun getWeekDays() = listOf(
    I18n.t("day_sunday"),
    I18n.t("day_monday"),
    I18n.t("day_tuesday"),
    I18n.t("day_wednesday"),
    I18n.t("day_thursday")
)
private const val PERIODS = 6
private val stageNames = listOf("PRIMARY" to "الابتدائية", "SECONDARY" to "الثانوية")
private val classes = listOf("أ", "ب", "ج", "د")

private fun gradesOf(stage: String) =
    if (stage == "PRIMARY") {
        listOf("الأول", "الثاني", "الثالث", "الرابع", "الخامس", "السادس").map { "$it الابتدائي" }
    } else {
        listOf(
            "الأول متوسط", "الثاني متوسط", "الثالث متوسط",
            "الرابع العلمي", "الرابع الأدبي",
            "الخامس العلمي", "الخامس الأدبي",
            "السادس العلمي", "السادس الأدبي"
        )
    }

private fun defaultExamTitle(): String {
    val now = LocalDate.now()
    val start = if (now.monthValue >= 9) now.year else now.year - 1
    return "جدول الامتحانات - العام الدراسي $start-${start + 1}"
}

private fun dayName(date: LocalDate) = when (date.dayOfWeek) {
    DayOfWeek.SUNDAY -> "الأحد"
    DayOfWeek.MONDAY -> "الإثنين"
    DayOfWeek.TUESDAY -> "الثلاثاء"
    DayOfWeek.WEDNESDAY -> "الأربعاء"
    DayOfWeek.THURSDAY -> "الخميس"
    DayOfWeek.FRIDAY -> "الجمعة"
    DayOfWeek.SATURDAY -> "السبت"
}

private fun parseDate(text: String): LocalDate? {
    val normalized = text.trim().map { if (it.isDigit()) Character.digit(it, 10).toString() else it.toString() }
        .joinToString("")
    return runCatching { LocalDate.parse(normalized) }.getOrNull()
}

@Composable
private fun Chips(options: List<String>, selected: String, enabled: Boolean = true, onSelect: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
        options.forEach {
            FilterChip(selected = selected == it, enabled = enabled, onClick = { onSelect(it) }, label = { Text(it) })
        }
    }
}

private fun attempt(failure: String, block: () -> Unit): Boolean = try {
    block()
    true
} catch (exception: Exception) {
    NotificationManager.showError(exception.message ?: failure)
    false
}

@Composable
fun LessonsScheduleScreen(
    user: User,
    schoolProfile: SchoolProfile? = null,
    initialTab: Int = 0
) {
    val service = remember(user) { ScheduleService(user) }
    var subjectsVersion by remember { mutableStateOf(0) }
    val allSubjects = remember(subjectsVersion) { runCatching { SubjectRepository().all() }.getOrDefault(emptyList()) }
    var tab by remember(initialTab) {
        mutableStateOf(
            when (initialTab) {
                1 -> 2
                2 -> 3
                else -> 0
            }
        )
    }
    var stageName by remember(schoolProfile) {
        mutableStateOf(
            when (schoolProfile?.stage?.dbStage) {
                "PRIMARY" -> "الابتدائية"
                else -> "الثانوية"
            }
        )
    }
    var dirty by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val stage = schoolProfile?.stage?.dbStage ?: stageNames.first { it.second == stageName }.first
    val otherStage = stageNames.first { it.first != stage }.second
    val subjects = allSubjects.filter { it.stage == stage || (it.stage.isBlank() && it.grade != otherStage) }
    val activeGrades = schoolProfile?.let { SchoolProfileStore.gradesFor(it.stage) } ?: gradesOf(stage)
    var headerMinistry by remember { mutableStateOf(I18n.t("default_ministry_text")) }
    var headerSchoolCode by remember { mutableStateOf(I18n.t("default_school_code")) }
    val reportHeader = ReportHeader(
        ministry = headerMinistry,
        schoolName = headerSchoolCode.ifBlank { schoolProfile?.name ?: "مدرسة الأمل النموذجية" }
    )

    fun export(prefix: String, write: (Path) -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
                val target = AppConfig.exportDirectory.resolve("$prefix-$stamp.pdf")
                withContext(Dispatchers.IO) { write(target) }
                NotificationManager.showSuccess(I18n.t("sch_exported_to", target))
                ExportActionManager.notifyExported(path = target, title = com.schoolsystem.app.core.i18n.I18n.t("schedule_exported_success_title"))
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: Exception) {
                NotificationManager.showError(exception.message ?: I18n.t("sch_export_fail"))
            } finally {
                busy = false
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader(I18n.t("schedules_screen_title"), I18n.t("schedules_screen_subtitle"))
        TabRow(selectedTabIndex = tab) {
            listOf(I18n.t("tab_timetable_edit"), I18n.t("tab_exam_schedule"), I18n.t("tab_subjects")).forEachIndexed { index, label ->
                Tab(selected = tab == index, enabled = !dirty, onClick = { tab = index }, text = { Text(label) })
            }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (tab != 2 && schoolProfile == null) Chips(stageNames.map { it.second }, stageName, !dirty) { stageName = it }

        when (tab) {
            0 -> key(stage, activeGrades) {
                TimetableTab(
                    service = service,
                    stage = stage,
                    grades = activeGrades,
                    subjects = subjects,
                    busy = busy,
                    headerMinistry = headerMinistry,
                    headerSchoolCode = headerSchoolCode,
                    onMinistryChange = { headerMinistry = it },
                    onSchoolCodeChange = { headerSchoolCode = it },
                    onDirty = { dirty = it },
                    onExport = { snapshot, label ->
                        val customHeader = ReportHeader(
                            ministry = headerMinistry,
                            schoolName = headerSchoolCode.ifBlank { reportHeader.schoolName }
                        )
                        export("class-timetable") {
                            PdfReportService.exportTeacherScheduleA3(
                                target = it,
                                schedule = snapshot,
                                header = customHeader,
                                title = com.schoolsystem.app.core.i18n.I18n.t("weekly_schedule_label_title", label)
                            )
                        }
                    }
                )
            }
            1 -> key(stage, activeGrades) {
                ExamsTab(service, stage, activeGrades, subjects, busy) { title, entries ->
                    export("exams-schedule") { PdfReportService.exportExamsSchedule(title, entries, it, reportHeader) }
                }
            }
            else -> SubjectsTab(schoolProfile, onChanged = { subjectsVersion++ })
        }
    }
}

private val subjectPalette = listOf(
    androidx.compose.ui.graphics.Color(0xFF1D4ED8),
    androidx.compose.ui.graphics.Color(0xFF059669),
    androidx.compose.ui.graphics.Color(0xFF7C3AED),
    androidx.compose.ui.graphics.Color(0xFFD97706),
    androidx.compose.ui.graphics.Color(0xFF0284C7),
    androidx.compose.ui.graphics.Color(0xFFBE185D),
    androidx.compose.ui.graphics.Color(0xFF0F766E)
)

private fun subjectAccent(name: String): androidx.compose.ui.graphics.Color {
    if (name.isBlank()) return androidx.compose.ui.graphics.Color(0xFF64748B)
    return subjectPalette[kotlin.math.abs(name.hashCode()) % subjectPalette.size]
}

@Composable
private fun TimetableTab(
    service: ScheduleService,
    stage: String,
    grades: List<String>,
    subjects: List<Subject>,
    busy: Boolean,
    headerMinistry: String,
    headerSchoolCode: String,
    onMinistryChange: (String) -> Unit,
    onSchoolCodeChange: (String) -> Unit,
    onDirty: (Boolean) -> Unit,
    onExport: (Map<String, List<String>>, String) -> Unit
) {
    val weekDays = getWeekDays()
    var grade by remember(grades) { mutableStateOf(grades.first()) }
    var className by remember { mutableStateOf(classes.first()) }
    var version by remember { mutableStateOf(0) }
    var dirty by remember { mutableStateOf(false) }
    var editingCell by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var confirmClearWeek by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    val loaded = remember(stage, grade, className, version) {
        runCatching { service.timetable(stage, grade, className) }
    }
    val conflictMap = remember(stage, grade, className, version) {
        runCatching { service.teacherConflicts(stage, grade, className) }.getOrDefault(emptyMap())
    }
    val teacherSuggestions = remember(stage, version) {
        runCatching { service.teacherSuggestions(stage) }.getOrDefault(emptyList())
    }
    val slots = remember(loaded) {
        mutableStateMapOf<Pair<String, Int>, TimetableSlot>().apply {
            loaded.getOrNull().orEmpty().forEach { put(it.day to it.period, it) }
        }
    }
    fun markDirty(value: Boolean) {
        dirty = value
        onDirty(value)
    }
    val editable = service.canEditTimetable && loaded.isSuccess
    val totalAssigned = slots.values.count { it.subjectId != null || it.subjectName.isNotBlank() }

    SectionCard(
        title = com.schoolsystem.app.core.i18n.I18n.t("weekly_schedule_grade_class", grade, className),
        subtitle = if (dirty) com.schoolsystem.app.core.i18n.I18n.t("unsaved_changes_save_prompt") else com.schoolsystem.app.core.i18n.I18n.t("timetable_edit_instruction", totalAssigned, weekDays.size * PERIODS),
        icon = Icons.Outlined.Schedule,
        trailingContent = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (service.canEditTimetable) {
                    ActionButton(I18n.t("sch_save_table"), icon = Icons.Outlined.Save, enabled = dirty) {
                        val rows = slots.values.filter { it.subjectId != null || it.teacherName.isNotBlank() }
                        val saved = attempt(I18n.t("sch_save_table_fail")) {
                            service.saveTimetable(stage, grade, className, rows)
                        }
                        if (saved) {
                            markDirty(false)
                            version++
                            NotificationManager.showSuccess(I18n.t("sch_table_saved", grade.toString(), className.toString()))
                        }
                    }
                    if (dirty) {
                        TextButton(onClick = { markDirty(false); version++ }) { Text(I18n.t("sch_undo")) }
                    }
                    if (slots.isNotEmpty()) {
                        TextButton(onClick = { confirmClearWeek = true }) {
                            Text(I18n.t("sch_clear_all"), color = colors.error)
                        }
                    }
                }
                ActionButton(
                    label = I18n.t("sch_export_class"),
                    isSecondary = true,
                    icon = Icons.Outlined.PictureAsPdf,
                    enabled = !busy && !dirty && slots.isNotEmpty()
                ) {
                    val table = weekDays.associateWith { d ->
                        (1..PERIODS).map { p ->
                            slots[d to p]?.let {
                                listOf(it.subjectName, it.teacherName).filter(String::isNotBlank).joinToString("\n")
                            }.orEmpty()
                        }
                    }
                    onExport(table, "$grade - شعبة $className")
                }
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
                TextEntry(I18n.t("country_ministry"), headerMinistry, onMinistryChange, Modifier.weight(1.5f))
                TextEntry(I18n.t("school_code_label"), headerSchoolCode, onSchoolCodeChange, Modifier.weight(0.8f))
            }
            Chips(grades, grade, !dirty) { grade = it }
            Chips(classes.map { I18n.t("sch_section", it.toString()) }, I18n.t("sch_section", className.toString()), !dirty) { className = it.removePrefix(I18n.t("sch_section", "")) }
            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
            if (loaded.isFailure) Text(I18n.t("sch_load_table_fail"), color = colors.error)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.width(86.dp).height(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(I18n.t("sch_period"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                    }
                }
                weekDays.forEach { d ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(d, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.onPrimaryContainer)
                        }
                    }
                }
            }

            (1..PERIODS).forEach { period ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceContainerLow,
                        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.width(86.dp).height(76.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(com.schoolsystem.app.core.i18n.I18n.t("period_number", period), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurface)
                        }
                    }

                    weekDays.forEach { d ->
                        val slot = slots[d to period]
                        val hasData = slot != null && (slot.subjectName.isNotBlank() || slot.teacherName.isNotBlank())
                        val accent = if (hasData) subjectAccent(slot!!.subjectName) else colors.outlineVariant
                        val conflictClass = slot?.teacherName?.trim()?.lowercase()?.takeIf { it.isNotBlank() }?.let {
                            conflictMap[Triple(d, period, it)]
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (hasData) accent.copy(alpha = 0.10f) else colors.surface,
                            border = BorderStroke(
                                width = if (conflictClass != null) 1.5.dp else 1.dp,
                                color = when {
                                    conflictClass != null -> colors.error
                                    hasData -> accent.copy(alpha = 0.45f)
                                    else -> colors.outlineVariant.copy(alpha = 0.6f)
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(76.dp)
                                .clickable(enabled = editable) { editingCell = d to period }
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (hasData) {
                                    Text(
                                        text = slot!!.subjectName.ifBlank { com.schoolsystem.app.core.i18n.I18n.t("no_subject") },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                        maxLines = 1
                                    )
                                    if (slot.teacherName.isNotBlank()) {
                                        Text(
                                            text = slot.teacherName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    if (conflictClass != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = colors.error, modifier = Modifier.size(12.dp))
                                            Text(com.schoolsystem.app.core.i18n.I18n.t("conflict"), style = MaterialTheme.typography.labelSmall, color = colors.error, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                } else {
                                    Text(
                                        text = if (editable) I18n.t("sch_add_cell") else "—",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.onSurfaceVariant.copy(alpha = 0.6f)
                                    )
                                }
                            }
                        }
                    }
                }

                if (period == 3) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.secondaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth().height(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = I18n.t("sch_break"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }
    }

    val subjectCounts = slots.values
        .filter { it.subjectName.isNotBlank() }
        .groupingBy { it.subjectName }
        .eachCount()
        .entries
        .sortedByDescending { it.value }
    val teacherCounts = slots.values
        .filter { it.teacherName.isNotBlank() }
        .groupingBy { it.teacherName.trim() }
        .eachCount()
        .entries
        .sortedByDescending { it.value }

    if (subjectCounts.isNotEmpty() || teacherCounts.isNotEmpty()) {
        SectionCard(
            title = com.schoolsystem.app.core.i18n.I18n.t("weekly_quota_summary"),
            subtitle = com.schoolsystem.app.core.i18n.I18n.t("quota_summary_subtitle", grade, className),
            icon = Icons.Outlined.MenuBook
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (subjectCounts.isNotEmpty()) {
                    Text(I18n.t("sch_subjects"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        subjectCounts.forEach { (name, count) ->
                            val accent = subjectAccent(name)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = accent.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = I18n.t("sch_count", name.toString(), count.toString()),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
                if (teacherCounts.isNotEmpty()) {
                    Text(I18n.t("sch_teachers"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        teacherCounts.forEach { (name, count) ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colors.surfaceContainerHigh
                            ) {
                                Text(
                                    text = I18n.t("sch_count", name.toString(), count.toString()),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmClearWeek) {
        AlertDialog(
            onDismissRequest = { confirmClearWeek = false },
            title = { Text(I18n.t("sch_clear_week_title"), fontWeight = FontWeight.Bold) },
            text = { Text(I18n.t("sch_clear_week_body", grade.toString(), className.toString())) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = colors.error),
                    onClick = {
                        slots.clear()
                        markDirty(true)
                        confirmClearWeek = false
                    }
                ) { Text(I18n.t("sch_clear_all")) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearWeek = false }) { Text(I18n.t("sch_cancel")) }
            }
        )
    }

    editingCell?.let { (cellDay, cellPeriod) ->
        val existing = slots[cellDay to cellPeriod]
        var pickedSubjectId by remember(cellDay, cellPeriod) { mutableStateOf(existing?.subjectId) }
        var pickedSubjectName by remember(cellDay, cellPeriod) { mutableStateOf(existing?.subjectName.orEmpty()) }
        var teacherInput by remember(cellDay, cellPeriod) { mutableStateOf(existing?.teacherName.orEmpty()) }
        val cellConflict = teacherInput.trim().lowercase().takeIf { it.isNotBlank() }?.let {
            conflictMap[Triple(cellDay, cellPeriod, it)]
        }

        AlertDialog(
            onDismissRequest = { editingCell = null },
            title = { Text(I18n.t("sch_cell_title", cellDay.toString(), cellPeriod.toString()), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SubjectPicker(subjects, pickedSubjectId) {
                        pickedSubjectId = it.id
                        pickedSubjectName = it.name
                    }
                    TeacherPicker(teacherSuggestions, teacherInput) {
                        teacherInput = it
                    }
                    TextEntry(I18n.t("sch_teacher_name"), teacherInput, { teacherInput = it }, Modifier.fillMaxWidth(), placeholder = I18n.t("sch_teacher_example"))
                    if (teacherSuggestions.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            teacherSuggestions.take(12).forEach { suggestion ->
                                AssistChip(
                                    onClick = { teacherInput = suggestion },
                                    label = { Text(suggestion) }
                                )
                            }
                        }
                    }
                    if (cellConflict != null) {
                        Text(
                            text = I18n.t("sch_conflict", cellConflict.toString()),
                            color = colors.error,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pickedSubjectId == null && teacherInput.isBlank()) {
                        slots.remove(cellDay to cellPeriod)
                    } else {
                        slots[cellDay to cellPeriod] = TimetableSlot(
                            day = cellDay,
                            period = cellPeriod,
                            subjectId = pickedSubjectId,
                            teacherName = teacherInput.trim(),
                            subjectName = pickedSubjectName
                        )
                    }
                    markDirty(true)
                    editingCell = null
                }) { Text(I18n.t("sch_apply")) }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (existing != null) {
                        TextButton(onClick = {
                            slots.remove(cellDay to cellPeriod)
                            markDirty(true)
                            editingCell = null
                        }) { Text(I18n.t("sch_clear_cell"), color = colors.error) }
                    }
                    TextButton(onClick = { editingCell = null }) { Text(I18n.t("sch_cancel")) }
                }
            }
        )
    }
}

@Composable
private fun ExamsTab(
    service: ScheduleService,
    stage: String,
    grades: List<String>,
    subjects: List<Subject>,
    busy: Boolean,
    onExport: (String, List<ExamScheduleEntry>) -> Unit
) {
    var version by remember { mutableStateOf(0) }
    val loaded = remember(stage, version) { runCatching { service.exams(stage) } }
    val exams = loaded.getOrNull().orEmpty()
    var title by remember { mutableStateOf(defaultExamTitle()) }
    var grade by remember(grades) { mutableStateOf(grades.first()) }
    var subjectId by remember(subjects) { mutableStateOf<Long?>(subjects.firstOrNull()?.id) }
    var date by remember { mutableStateOf(LocalDate.now().plusDays(1).toString()) }
    var time by remember { mutableStateOf("08:00 صباحاً") }
    var hall by remember { mutableStateOf("القاعة الامتحانية الرئيسية") }
    val parsed = parseDate(date)
    val clash = exams.any { it.date == parsed?.toString() && it.grade == grade && it.time == time.trim() }
    val colors = MaterialTheme.colorScheme

    if (service.canEditExams) {
        SectionCard(com.schoolsystem.app.core.i18n.I18n.t("add_new_exam"), subtitle = com.schoolsystem.app.core.i18n.I18n.t("day_calculated_auto"), icon = Icons.Outlined.Add) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Chips(grades, grade) { grade = it }
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    SubjectPicker(subjects, subjectId) { subjectId = it.id }
                    TextEntry(I18n.t("sch_date"), date, { date = it }, Modifier.weight(1f))
                    TextEntry(I18n.t("sch_time"), time, { time = it }, Modifier.weight(1f))
                    TextEntry(I18n.t("sch_hall"), hall, { hall = it }, Modifier.weight(1f))
                }
                if (date.isNotBlank() && parsed == null) {
                    Text(I18n.t("sch_date_format"), color = colors.error)
                }
                if (clash) Text(I18n.t("sch_exam_clash"), color = colors.error)
                ActionButton(
                    label = I18n.t("sch_add_to_table"),
                    icon = Icons.Outlined.Add,
                    enabled = parsed != null && !clash && subjectId != null && time.isNotBlank() && hall.isNotBlank()
                ) {
                    val d = parsed ?: return@ActionButton
                    val saved = attempt(I18n.t("sch_exam_add_fail")) {
                        service.addExam(ExamRow(d.toString(), dayName(d), subjectId, grade, time.trim(), hall.trim(), stage))
                    }
                    if (saved) {
                        version++
                        NotificationManager.showSuccess(I18n.t("sch_exam_added"))
                    }
                }
            }
        }
    }

    SectionCard(
        title = com.schoolsystem.app.core.i18n.I18n.t("exam_schedule_count", exams.size),
        subtitle = com.schoolsystem.app.core.i18n.I18n.t("sorted_by_date_auto"),
        icon = Icons.Outlined.EventNote
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (loaded.isFailure) {
                Text(I18n.t("sch_exams_load_fail"), color = colors.error)
            } else if (exams.isEmpty()) {
                EmptyStateBox(I18n.t("sch_no_exams"), icon = Icons.Outlined.EventNote)
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceContainerHigh.copy(alpha = 0.7f), RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(I18n.t("sch_date_day"), modifier = Modifier.weight(1.1f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                    Text(I18n.t("sch_subject"), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                    Text(I18n.t("sch_grade"), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                    Text(I18n.t("sch_time"), modifier = Modifier.weight(0.9f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                    Text(I18n.t("sch_hall"), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                    if (service.canEditExams) {
                        Text(I18n.t("sch_delete"), modifier = Modifier.width(48.dp), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                    }
                }
                exams.forEach { exam ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("${exam.dayName} • ${exam.date}", modifier = Modifier.weight(1.1f), fontWeight = FontWeight.Medium)
                        Text(exam.localizedSubjectName, modifier = Modifier.weight(1f))
                        Text(exam.grade, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        Text(exam.time, modifier = Modifier.weight(0.9f), style = MaterialTheme.typography.bodySmall)
                        Text(exam.hall, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        if (service.canEditExams) {
                            IconButton(
                                modifier = Modifier.width(48.dp),
                                onClick = {
                                    if (attempt(I18n.t("sch_delete_fail")) { service.deleteExam(exam) }) {
                                        version++
                                        NotificationManager.showSuccess(I18n.t("sch_exam_deleted"))
                                    }
                                }
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = I18n.t("sch_delete"), tint = colors.error)
                            }
                        }
                    }
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.4f))
                }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                TextEntry(I18n.t("sch_print_title"), title, { title = it }, Modifier.weight(1f))
                ActionButton(
                    label = I18n.t("sch_export_pdf"),
                    icon = Icons.Outlined.PictureAsPdf,
                    enabled = !busy && exams.isNotEmpty()
                ) {
                    onExport(title, exams.map {
                        ExamScheduleEntry(it.date, it.dayName, it.localizedSubjectName, it.grade, it.time, it.hall)
                    })
                }
            }
        }
    }
}

@Composable
private fun SubjectsTab(schoolProfile: SchoolProfile? = null, onChanged: () -> Unit = {}) {
    val repo = remember { SubjectRepository() }
    var version by remember { mutableStateOf(0) }
    val stageFilter = schoolProfile?.stage?.dbStage ?: "ALL"
    val result = remember(version, stageFilter) { runCatching { repo.all(stageFilter) } }
    var query by remember { mutableStateOf("") }
    var newSubjectName by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<Subject?>(null) }
    val colors = MaterialTheme.colorScheme

    SectionCard(
        title = com.schoolsystem.app.core.i18n.I18n.t("subjects_guide_title"),
        subtitle = if (schoolProfile != null) com.schoolsystem.app.core.i18n.I18n.t("subjects_guide_subtitle_stage", schoolProfile.stage.label) else com.schoolsystem.app.core.i18n.I18n.t("subjects_guide_subtitle_all"),
        icon = Icons.Outlined.MenuBook
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextEntry(I18n.t("sch_new_subject"), newSubjectName, { newSubjectName = it }, Modifier.weight(1f))
                ActionButton(I18n.t("sch_add_subject"), icon = Icons.Outlined.Add, enabled = newSubjectName.isNotBlank()) {
                    if (attempt(I18n.t("sch_add_subject_fail")) {
                            repo.add(
                                name = newSubjectName.trim(),
                                grade = schoolProfile?.stage?.label ?: "الثانوية",
                                stage = schoolProfile?.stage?.dbStage ?: "SECONDARY"
                            )
                        }
                    ) {
                        newSubjectName = ""
                        version++
                        onChanged()
                        NotificationManager.showSuccess(I18n.t("sch_subject_added"))
                    }
                }
            }

            TextEntry(I18n.t("sch_search_subject"), query, { query = it }, Modifier.fillMaxWidth())

            val all = result.getOrNull()
            if (all == null) {
                Text(I18n.t("sch_subjects_load_fail"), color = colors.error)
            } else {
                val shown = all.filter {
                    it.name.contains(query.trim(), true) || it.grade.contains(query.trim(), true)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceContainerHigh.copy(alpha = 0.7f), RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("#", modifier = Modifier.width(48.dp), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                    Text(I18n.t("sch_subject_name"), modifier = Modifier.weight(1.4f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                    Text(I18n.t("sch_stage"), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                    Text(I18n.t("sch_delete"), modifier = Modifier.width(48.dp), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                }
                if (shown.isEmpty()) {
                    EmptyStateBox(I18n.t("sch_no_subjects"), icon = Icons.Outlined.MenuBook)
                } else {
                    shown.forEach { subject ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(subject.id.toString(), modifier = Modifier.width(48.dp), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            Text(subject.name, modifier = Modifier.weight(1.4f), fontWeight = FontWeight.Medium)
                            Text(subject.grade.ifBlank { I18n.t("sch_all_grades") }, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            IconButton(
                                modifier = Modifier.width(48.dp),
                                onClick = { pendingDelete = subject }
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = I18n.t("sch_delete_subject"), tint = colors.error)
                            }
                        }
                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }

    pendingDelete?.let { subject ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(I18n.t("sch_delete_subject_title"), fontWeight = FontWeight.Bold) },
            text = { Text(I18n.t("sch_delete_subject_body", subject.name)) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = colors.error),
                    onClick = {
                        if (attempt(I18n.t("sch_delete_subject_fail")) { repo.delete(subject.id) }) {
                            version++
                            onChanged()
                            NotificationManager.showSuccess(I18n.t("sch_subject_deleted"))
                        }
                        pendingDelete = null
                    }
                ) { Text(I18n.t("sch_delete")) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(I18n.t("sch_cancel")) }
            }
        )
    }
}

@Composable
private fun TeacherPicker(
    teachers: List<String>,
    selectedTeacher: String,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    Box {
        OutlinedButton(
            onClick = { expanded = true },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, colors.outlineVariant),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedTeacher.ifBlank { I18n.t("sch_teacher_example") },
                    color = if (selectedTeacher.isBlank()) colors.onSurfaceVariant else colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(Icons.Outlined.ArrowDropDown, contentDescription = null)
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.widthIn(min = 280.dp)
        ) {
            DropdownMenuItem(
                text = { Text("— بدون مدرس —") },
                onClick = { onSelected(""); expanded = false }
            )
            teachers.forEach { teacher ->
                DropdownMenuItem(
                    text = { Text(teacher) },
                    onClick = { onSelected(teacher); expanded = false }
                )
            }
        }
    }
}
