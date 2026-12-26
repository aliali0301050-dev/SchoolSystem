package com.schoolsystem.app.features.behavior.ui

import com.schoolsystem.app.core.i18n.I18n
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.schoolsystem.app.features.attendance.data.AttendanceRepository
import com.schoolsystem.app.features.behavior.data.BehaviorRepository
import com.schoolsystem.app.features.students.data.StudentRepository
import com.schoolsystem.app.core.security.SchoolService
import com.schoolsystem.app.designsystem.components.ActionButton
import com.schoolsystem.app.designsystem.components.DataLine
import com.schoolsystem.app.designsystem.components.DataTableHeader
import com.schoolsystem.app.designsystem.components.FormRow
import com.schoolsystem.app.designsystem.components.PageHeader
import com.schoolsystem.app.designsystem.components.PaginationControls
import com.schoolsystem.app.designsystem.components.SectionCard
import com.schoolsystem.app.designsystem.components.StudentPicker
import com.schoolsystem.app.designsystem.components.TextEntry
import com.schoolsystem.app.designsystem.components.NotificationManager
import java.time.LocalDate

@Composable
fun DropoutBehaviorScreen(service: SchoolService) {
    val studentRepository = remember { StudentRepository() }
    val students = remember { studentRepository.all(statusFilter = "ACTIVE", limit = 500) }
    val repository = remember { BehaviorRepository() }
    val pageSize = 100
    var page by remember { mutableStateOf(0) }
    val riskPageSize = 100
    val riskCount = remember { studentRepository.count(statusFilter = "ACTIVE") }
    var riskPage by remember { mutableStateOf(0) }
    var selectedStudent by remember { mutableStateOf<Long?>(students.firstOrNull()?.id) }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var category by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var points by remember { mutableStateOf("0") }
    var records by remember { mutableStateOf(repository.all(limit = pageSize)) }
    var totalRecords by remember { mutableStateOf(repository.count()) }
    val attendanceRepository = remember { AttendanceRepository() }
    val riskRows = remember(riskPage) {
        attendanceRepository.dropoutSummary(riskPageSize, riskPage * riskPageSize)
    }

    val totalPages = maxOf(1, (totalRecords + pageSize - 1) / pageSize)
    val totalRiskPages = maxOf(1, (riskCount + riskPageSize - 1) / riskPageSize)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader(com.schoolsystem.app.core.i18n.I18n.t("behavior_management"), com.schoolsystem.app.core.i18n.I18n.t("behavior_subtitle"))

        SectionCard(com.schoolsystem.app.core.i18n.I18n.t("absence_tracking_index"), subtitle = com.schoolsystem.app.core.i18n.I18n.t("absence_tracking_sub")) {
            DataTableHeader(listOf(
                com.schoolsystem.app.core.i18n.I18n.t("student"),
                com.schoolsystem.app.core.i18n.I18n.t("absent_days"),
                com.schoolsystem.app.core.i18n.I18n.t("recorded_days"),
                com.schoolsystem.app.core.i18n.I18n.t("risk_index"),
                com.schoolsystem.app.core.i18n.I18n.t("estimated_status")
            ))
            riskRows.forEachIndexed { index, row ->
                DataLine(
                    listOf(
                        row.studentName,
                        row.absentDays.toString(),
                        row.recordedDays.toString(),
                        "${row.assessment.riskScore}%",
                        row.assessment.suggestedStatus
                    ),
                    isEven = index % 2 == 1
                )
            }
            PaginationControls(
                currentPage = riskPage,
                totalPages = totalRiskPages,
                onPrevious = { if (riskPage > 0) riskPage-- },
                onNext = { if (riskPage + 1 < totalRiskPages) riskPage++ }
            )
        }

        SectionCard(com.schoolsystem.app.core.i18n.I18n.t("add_behavior_record"), subtitle = com.schoolsystem.app.core.i18n.I18n.t("add_behavior_sub")) {
            FormRow {
                StudentPicker(students, selectedStudent) { selectedStudent = it.id }
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("date"), date, { date = it }, Modifier.weight(1f))
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("behavior_category"), category, { category = it }, Modifier.weight(1f))
            }
            FormRow {
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("details_and_notes"), details, { details = it }, Modifier.weight(2f))
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("points_plus_minus"), points, { points = it }, Modifier.weight(1f))
            }
            ActionButton(com.schoolsystem.app.core.i18n.I18n.t("save_behavior_record")) {
                try {
                    val studentId = checkNotNull(selectedStudent) { I18n.t("scr_pick_student_first") }
                    service.addBehavior(studentId, date, category, details, points.toInt())
                    records = repository.all(limit = pageSize, offset = page * pageSize)
                    totalRecords = repository.count()
                    category = ""; details = ""; points = "0"
                    NotificationManager.showSuccess(I18n.t("scr_behavior_ok"))
                } catch (exception: Exception) {
                    NotificationManager.showError(exception.message ?: I18n.t("scr_behavior_fail"))
                }
            }
        }

        SectionCard("${com.schoolsystem.app.core.i18n.I18n.t("behavior_registry")} ($totalRecords)", subtitle = com.schoolsystem.app.core.i18n.I18n.t("behavior_registry_sub")) {
            DataTableHeader(listOf(
                com.schoolsystem.app.core.i18n.I18n.t("student"),
                com.schoolsystem.app.core.i18n.I18n.t("date"),
                com.schoolsystem.app.core.i18n.I18n.t("category"),
                com.schoolsystem.app.core.i18n.I18n.t("details"),
                com.schoolsystem.app.core.i18n.I18n.t("points")
            ))
            records.forEachIndexed { index, it ->
                DataLine(listOf(it.studentName, it.date, it.category, it.details, it.points.toString()), isEven = index % 2 == 1)
            }
            PaginationControls(
                currentPage = page,
                totalPages = totalPages,
                onPrevious = {
                    if (page > 0) {
                        page--
                        records = repository.all(limit = pageSize, offset = page * pageSize)
                    }
                },
                onNext = {
                    if (page + 1 < totalPages) {
                        page++
                        records = repository.all(limit = pageSize, offset = page * pageSize)
                    }
                }
            )
        }
    }
}
