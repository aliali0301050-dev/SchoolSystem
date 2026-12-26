package com.schoolsystem.app.features.students.ui

import com.schoolsystem.app.core.i18n.I18n
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SyncAlt
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.schoolsystem.app.core.config.AppConfig
import com.schoolsystem.app.core.config.SchoolProfile
import com.schoolsystem.app.core.config.SchoolProfileStore
import com.schoolsystem.app.core.reports.PdfReportService
import com.schoolsystem.app.core.reports.ReportHeader
import com.schoolsystem.app.core.security.SchoolService
import com.schoolsystem.app.designsystem.components.ActionButton
import com.schoolsystem.app.designsystem.components.DataTableHeader
import com.schoolsystem.app.designsystem.components.EmptyStateBox
import com.schoolsystem.app.designsystem.components.FormRow
import com.schoolsystem.app.designsystem.components.NotificationManager
import com.schoolsystem.app.designsystem.components.PageHeader
import com.schoolsystem.app.designsystem.components.PaginationControls
import com.schoolsystem.app.designsystem.components.SectionCard
import com.schoolsystem.app.designsystem.components.StatusBadge
import com.schoolsystem.app.designsystem.components.StatusType
import com.schoolsystem.app.designsystem.components.TextEntry
import com.schoolsystem.app.domain.Student
import com.schoolsystem.app.features.grades.data.GradeRepository
import com.schoolsystem.app.features.students.data.StudentExcelImporter
import com.schoolsystem.app.features.students.data.StudentRepository
import com.schoolsystem.app.features.students.domain.AcademicYearPromoter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun StudentsScreen(
    service: SchoolService,
    globalStage: String = "ALL",
    schoolProfile: SchoolProfile? = null
) {
    val repository = remember { StudentRepository() }
    val gradeRepository = remember { GradeRepository() }
    val scope = rememberCoroutineScope()
    val pageSize = 50
    var page by remember { mutableStateOf(0) }
    var selectedStageFilter by remember(schoolProfile) {
        mutableStateOf(schoolProfile?.stage?.dbStage ?: globalStage)
    }
    var statusFilter by remember { mutableStateOf("ALL") }
    var search by remember { mutableStateOf("") }

    var students by remember { mutableStateOf<List<Student>>(emptyList()) }
    var total by remember { mutableStateOf(0) }

    var editingId by remember { mutableStateOf<Long?>(null) }
    var editingActive by remember { mutableStateOf(true) }
    var number by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var grade by remember { mutableStateOf("") }
    var classroom by remember { mutableStateOf("") }
    var guardian by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var studentStage by remember(schoolProfile) {
        mutableStateOf(schoolProfile?.stage?.dbStage ?: if (globalStage == "PRIMARY") "PRIMARY" else "SECONDARY")
    }

    var pendingDelete by remember { mutableStateOf<Student?>(null) }
    var pendingToggleStatus by remember { mutableStateOf<Student?>(null) }
    var confirmPromote by remember { mutableStateOf(false) }

    val totalPages = maxOf(1, (total + pageSize - 1) / pageSize)

    fun clearForm() {
        editingId = null
        editingActive = true
        number = ""
        name = ""
        grade = ""
        classroom = ""
        guardian = ""
        phone = ""
    }

    fun refreshData() {
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val rawList = repository.all(search, pageSize, page * pageSize, selectedStageFilter, statusFilter)
                val list = if (schoolProfile != null) {
                    rawList.filter { SchoolProfileStore.matchesStudent(schoolProfile.stage, it.stage, it.grade) }
                } else {
                    rawList
                }
                val cnt = if (schoolProfile != null) list.size else repository.count(search, selectedStageFilter, statusFilter)
                list to cnt
            }
            students = loaded.first
            total = loaded.second
        }
    }

    LaunchedEffect(globalStage, schoolProfile) {
        selectedStageFilter = schoolProfile?.stage?.dbStage ?: globalStage
        page = 0
        refreshData()
    }

    LaunchedEffect(search, page, selectedStageFilter, statusFilter) {
        refreshData()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader(
            title = com.schoolsystem.app.core.i18n.I18n.t("students_management"),
            subtitle = com.schoolsystem.app.core.i18n.I18n.t("students_registry")
        )

        SectionCard(
            title = if (editingId == null) com.schoolsystem.app.core.i18n.I18n.t("add_new_student") else I18n.t("stu_edit_title", name),
            subtitle = if (schoolProfile != null) I18n.t("stu_form_school", schoolProfile.name) else I18n.t("stu_form"),
            icon = if (editingId == null) Icons.Outlined.PersonAdd else Icons.Outlined.Edit
        ) {
            if (schoolProfile == null) {
                FormRow {
                    ActionButton(
                        label = if (studentStage == "PRIMARY") I18n.t("stu_primary_on") else I18n.t("stu_primary"),
                        isSecondary = studentStage != "PRIMARY"
                    ) { studentStage = "PRIMARY" }
                    ActionButton(
                        label = if (studentStage == "SECONDARY") I18n.t("stu_secondary_on") else I18n.t("stu_secondary"),
                        isSecondary = studentStage != "SECONDARY"
                    ) { studentStage = "SECONDARY" }
                }
            }
            FormRow {
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("student_number"), number, { number = it }, Modifier.weight(1f))
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("student_full_name"), name, { name = it }, Modifier.weight(1.4f))
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("grade_level"), grade, { grade = it }, Modifier.weight(1f))
            }
            FormRow {
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("section"), classroom, { classroom = it }, Modifier.weight(0.8f))
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("guardian_name"), guardian, { guardian = it }, Modifier.weight(1.2f))
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("phone_number"), phone, { phone = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionButton(
                    label = if (editingId == null) com.schoolsystem.app.core.i18n.I18n.t("save_student") else I18n.t("stu_save_changes"),
                    icon = Icons.Outlined.Save
                ) {
                    try {
                        service.saveStudent(
                            Student(
                                id = editingId ?: 0L,
                                studentNumber = number,
                                fullName = name,
                                grade = grade,
                                className = classroom,
                                guardianName = guardian,
                                guardianPhone = phone,
                                active = editingActive,
                                stage = studentStage
                            )
                        )
                        val wasEditing = editingId != null
                        clearForm()
                        page = 0
                        refreshData()
                        NotificationManager.showSuccess(if (wasEditing) I18n.t("stu_updated") else I18n.t("stu_saved"))
                    } catch (exception: Exception) {
                        NotificationManager.showError(exception.message ?: I18n.t("stu_save_fail"))
                    }
                }

                if (editingId != null) {
                    ActionButton(I18n.t("stu_cancel_edit"), isSecondary = true, icon = Icons.Outlined.Clear) {
                        clearForm()
                    }
                }

                ActionButton(com.schoolsystem.app.core.i18n.I18n.t("import_csv"), isSecondary = true, icon = Icons.Outlined.UploadFile) {
                    val chooser = javax.swing.JFileChooser().apply {
                        dialogTitle = com.schoolsystem.app.core.i18n.I18n.t("select_csv_file_title")
                        fileFilter = javax.swing.filechooser.FileNameExtensionFilter(com.schoolsystem.app.core.i18n.I18n.t("csv_files_filter"), "csv", "txt")
                    }
                    if (chooser.showOpenDialog(null) == javax.swing.JFileChooser.APPROVE_OPTION) {
                        val file = chooser.selectedFile
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                StudentExcelImporter.importFromCsv(file)
                            }
                            refreshData()
                            if (result.importedCount > 0) {
                                NotificationManager.showSuccess(I18n.t("stu_imported", result.importedCount))
                            } else {
                                NotificationManager.showError(I18n.t("stu_import_none"))
                            }
                        }
                    }
                }

                ActionButton(com.schoolsystem.app.core.i18n.I18n.t("promote_academic_year"), isSecondary = true, icon = Icons.Outlined.School) {
                    confirmPromote = true
                }
            }
        }

        val currentLang = com.schoolsystem.app.core.i18n.I18n.currentLanguage
        val stageFilters = remember(currentLang) {
            listOf("ALL" to com.schoolsystem.app.core.i18n.I18n.t("all"), "PRIMARY" to com.schoolsystem.app.core.i18n.I18n.t("stage_primary"), "SECONDARY" to com.schoolsystem.app.core.i18n.I18n.t("stage_secondary"))
        }
        val statusFilters = remember(currentLang) {
            listOf("ALL" to com.schoolsystem.app.core.i18n.I18n.t("all"), "ACTIVE" to com.schoolsystem.app.core.i18n.I18n.t("active_students_tab"), "DROPPED" to com.schoolsystem.app.core.i18n.I18n.t("dropped_out"))
        }

        SectionCard(
            title = "${com.schoolsystem.app.core.i18n.I18n.t("students_registry")} ($total)",
            subtitle = if (schoolProfile != null) I18n.t("stu_stage_only", schoolProfile.stage.label) else I18n.t("stu_filter_hint"),
            icon = Icons.Outlined.People
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (schoolProfile == null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        stageFilters.forEach { (key, label) ->
                            ActionButton(label = label, isSecondary = selectedStageFilter != key) {
                                selectedStageFilter = key
                                page = 0
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    statusFilters.forEach { (key, label) ->
                        ActionButton(label = label, isSecondary = statusFilter != key) {
                            statusFilter = key
                            page = 0
                        }
                    }
                }
            }

            TextEntry(
                label = com.schoolsystem.app.core.i18n.I18n.t("search_students"),
                value = search,
                onValueChange = {
                    search = it
                    page = 0
                },
                placeholder = com.schoolsystem.app.core.i18n.I18n.t("search_students_placeholder"),
                modifier = Modifier.fillMaxWidth()
            )

            val colors = MaterialTheme.colorScheme
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceContainerHigh.copy(alpha = 0.7f), RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(com.schoolsystem.app.core.i18n.I18n.t("student_number"), modifier = Modifier.weight(0.75f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(com.schoolsystem.app.core.i18n.I18n.t("student_full_name"), modifier = Modifier.weight(1.35f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(com.schoolsystem.app.core.i18n.I18n.t("grade_level"), modifier = Modifier.weight(0.95f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(com.schoolsystem.app.core.i18n.I18n.t("guardian_name"), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(com.schoolsystem.app.core.i18n.I18n.t("status"), modifier = Modifier.weight(0.7f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(com.schoolsystem.app.core.i18n.I18n.t("actions"), modifier = Modifier.weight(1.1f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
            }

            if (students.isEmpty()) {
                EmptyStateBox(
                    title = com.schoolsystem.app.core.i18n.I18n.t("no_matching_students"),
                    subtitle = com.schoolsystem.app.core.i18n.I18n.t("no_matching_students_sub"),
                    icon = Icons.Outlined.People
                )
            } else {
                students.forEach { student ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = student.studentNumber,
                            modifier = Modifier.weight(0.75f),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = student.fullName,
                            modifier = Modifier.weight(1.35f),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = student.grade,
                            modifier = Modifier.weight(0.95f),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            text = student.guardianName.ifBlank { "—" },
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(modifier = Modifier.weight(0.7f)) {
                            StatusBadge(
                                text = if (student.active) I18n.t("stu_active") else I18n.t("stu_dropped"),
                                type = if (student.active) StatusType.SUCCESS else StatusType.WARNING
                            )
                        }
                        Row(
                            modifier = Modifier.weight(1.1f),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = {
                                editingId = student.id
                                editingActive = student.active
                                number = student.studentNumber
                                name = student.fullName
                                grade = student.grade
                                classroom = student.className
                                guardian = student.guardianName
                                phone = student.guardianPhone
                                studentStage = student.stage
                            }) {
                                Icon(Icons.Outlined.Edit, contentDescription = I18n.t("stu_edit"), tint = colors.primary)
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    try {
                                        val subjectScores = withContext(Dispatchers.IO) {
                                            gradeRepository.averageBySubjectForStudent(student.id)
                                        }
                                        if (subjectScores.isEmpty()) {
                                            NotificationManager.showWarning(I18n.t("stu_no_grades", student.fullName))
                                            return@launch
                                        }
                                        val target = AppConfig.exportDirectory.resolve("transcript-${student.studentNumber}.pdf")
                                        withContext(Dispatchers.IO) {
                                            PdfReportService.exportStudentReportCard(
                                                studentName = student.fullName,
                                                studentNumber = student.studentNumber,
                                                grade = student.grade,
                                                className = student.className,
                                                subjectScores = subjectScores,
                                                target = target,
                                                header = ReportHeader(schoolName = schoolProfile?.name ?: com.schoolsystem.app.core.i18n.I18n.t("default_school_name"))
                                            )
                                        }
                                        NotificationManager.showSuccess(I18n.t("stu_card_exported", target))
                                        com.schoolsystem.app.designsystem.components.ExportActionManager.notifyExported(
                                            path = target,
                                            title = com.schoolsystem.app.core.i18n.I18n.t("student_transcript_prepared_title")
                                        )
                                    } catch (e: Exception) {
                                        NotificationManager.showError(e.message ?: I18n.t("stu_card_fail"))
                                    }
                                }
                            }) {
                                Icon(Icons.Outlined.PictureAsPdf, contentDescription = I18n.t("stu_card_pdf"), tint = colors.secondary)
                            }
                            IconButton(onClick = { pendingToggleStatus = student }) {
                                Icon(Icons.Outlined.SyncAlt, contentDescription = if (student.active) com.schoolsystem.app.core.i18n.I18n.t("mark_dropout") else com.schoolsystem.app.core.i18n.I18n.t("reactivate"), tint = colors.onSurfaceVariant)
                            }
                            if (service.canDeleteStudent()) {
                                IconButton(onClick = { pendingDelete = student }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = I18n.t("stu_delete"), tint = colors.error)
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.45f))
                }
            }

            PaginationControls(
                currentPage = page,
                totalPages = totalPages,
                onPrevious = { if (page > 0) page-- },
                onNext = { if (page + 1 < totalPages) page++ }
            )
        }

        if (confirmPromote) {
            AlertDialog(
                onDismissRequest = { confirmPromote = false },
                title = { Text(I18n.t("stu_promote_title"), fontWeight = FontWeight.Bold) },
                text = { Text(I18n.t("stu_promote_body")) },
                confirmButton = {
                    Button(onClick = {
                        confirmPromote = false
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                AcademicYearPromoter.promoteAllActiveStudents()
                            }
                            refreshData()
                            NotificationManager.showSuccess(I18n.t("stu_promoted", result.promotedCount, result.graduatedCount))
                        }
                    }) { Text(I18n.t("stu_promote_ok")) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmPromote = false }) { Text(I18n.t("stu_cancel")) }
                }
            )
        }

        pendingToggleStatus?.let { student ->
            AlertDialog(
                onDismissRequest = { pendingToggleStatus = null },
                title = { Text(I18n.t("stu_status_title"), fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        if (student.active)
                            I18n.t("stu_mark_dropped", student.fullName)
                        else
                            I18n.t("stu_reactivate", student.fullName)
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        try {
                            service.saveStudent(student.copy(active = !student.active))
                            refreshData()
                            NotificationManager.showSuccess(I18n.t("stu_status_ok"))
                        } catch (exception: Exception) {
                            NotificationManager.showError(exception.message ?: I18n.t("stu_status_fail"))
                        } finally {
                            pendingToggleStatus = null
                        }
                    }) { Text(I18n.t("stu_confirm")) }
                },
                dismissButton = {
                    TextButton(onClick = { pendingToggleStatus = null }) { Text(I18n.t("stu_cancel")) }
                }
            )
        }

        pendingDelete?.let { student ->
            AlertDialog(
                onDismissRequest = { pendingDelete = null },
                title = { Text(I18n.t("stu_delete_title"), fontWeight = FontWeight.Bold) },
                text = { Text(I18n.t("stu_delete_body", student.fullName)) },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        onClick = {
                            try {
                                service.deleteStudent(student.id)
                                if (editingId == student.id) clearForm()
                                refreshData()
                                NotificationManager.showSuccess(I18n.t("stu_deleted"))
                            } catch (exception: Exception) {
                                NotificationManager.showError(exception.message ?: I18n.t("stu_delete_fail"))
                            } finally {
                                pendingDelete = null
                            }
                        }
                    ) { Text(I18n.t("stu_delete_confirm")) }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDelete = null }) { Text(I18n.t("stu_cancel")) }
                }
            )
        }
    }
}
