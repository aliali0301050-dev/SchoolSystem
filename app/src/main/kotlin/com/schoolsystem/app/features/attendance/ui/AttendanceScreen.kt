package com.schoolsystem.app.features.attendance.ui

import com.schoolsystem.app.core.i18n.I18n
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.schoolsystem.app.core.security.SchoolService
import com.schoolsystem.app.designsystem.components.ActionButton
import com.schoolsystem.app.designsystem.components.EmptyStateBox
import com.schoolsystem.app.designsystem.components.NotificationManager
import com.schoolsystem.app.designsystem.components.PageHeader
import com.schoolsystem.app.designsystem.components.PaginationControls
import com.schoolsystem.app.designsystem.components.SectionCard
import com.schoolsystem.app.designsystem.components.StatusBadge
import com.schoolsystem.app.designsystem.components.StatusType
import com.schoolsystem.app.designsystem.components.TextEntry
import com.schoolsystem.app.domain.AttendanceInput
import com.schoolsystem.app.features.attendance.data.AttendanceRepository
import com.schoolsystem.app.features.students.data.StudentRepository
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun statusMeta(status: String): Pair<String, StatusType> = when (status) {
    "PRESENT" -> com.schoolsystem.app.core.i18n.I18n.t("status_present") to StatusType.SUCCESS
    "ABSENT" -> com.schoolsystem.app.core.i18n.I18n.t("status_absent") to StatusType.ERROR
    "LATE" -> com.schoolsystem.app.core.i18n.I18n.t("status_late") to StatusType.WARNING
    "EXCUSED" -> com.schoolsystem.app.core.i18n.I18n.t("status_excused") to StatusType.INFO
    else -> status to StatusType.INFO
}

@Composable
fun AttendanceScreen(service: SchoolService) {
    val studentRepository = remember { StudentRepository() }
    val attendanceRepository = remember { AttendanceRepository() }
    val pageSize = 50
    val studentCount = remember { studentRepository.count(statusFilter = "ACTIVE") }
    var studentPage by remember { mutableStateOf(0) }
    val students = remember(studentPage) {
        studentRepository.all(limit = pageSize, offset = studentPage * pageSize, statusFilter = "ACTIVE")
    }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var selectedStatus by remember { mutableStateOf("PRESENT") }
    var recordsPage by remember { mutableStateOf(0) }
    var records by remember(date, recordsPage) {
        mutableStateOf(attendanceRepository.recent(date, 200, recordsPage * 200))
    }
    var recordCount by remember(date) { mutableStateOf(attendanceRepository.count(date)) }
    var savingAll by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val totalRecordsPages = maxOf(1, (recordCount + 199) / 200)
    val totalStudentPages = maxOf(1, (studentCount + pageSize - 1) / pageSize)
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader(com.schoolsystem.app.core.i18n.I18n.t("attendance"), com.schoolsystem.app.core.i18n.I18n.t("attendance_subtitle"))

        SectionCard(
            title = com.schoolsystem.app.core.i18n.I18n.t("record_daily_attendance"),
            subtitle = com.schoolsystem.app.core.i18n.I18n.t("record_daily_attendance_sub"),
            icon = Icons.Outlined.EventAvailable
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextEntry(
                    label = I18n.t("scr_date_label"),
                    value = date,
                    onValueChange = {
                        date = it
                        recordsPage = 0
                        recordCount = attendanceRepository.count(it)
                        records = attendanceRepository.recent(it, 200, 0)
                    },
                    modifier = Modifier.weight(1f)
                )

                ActionButton(
                    label = I18n.t("scr_mark_all", studentCount),
                    icon = Icons.Outlined.DoneAll,
                    enabled = !savingAll
                ) {
                    val batchDate = date
                    val batchStatus = selectedStatus
                    savingAll = true
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) {
                                service.recordAttendanceForAllActive(batchDate, batchStatus)
                            }
                            if (date == batchDate) {
                                recordCount = attendanceRepository.count(batchDate)
                                recordsPage = 0
                                records = attendanceRepository.recent(batchDate, 200, 0)
                            }
                            NotificationManager.showSuccess(I18n.t("scr_mark_all_ok"))
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (exception: Exception) {
                            NotificationManager.showError(exception.message ?: I18n.t("scr_mark_all_fail"))
                        } finally {
                            savingAll = false
                        }
                    }
                }
            }

            val statusesMap = remember(date, students, records) {
                attendanceRepository.statusesFor(students.map { it.id }, date)
            }

            if (savingAll) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(I18n.t("scr_student_number"), modifier = Modifier.weight(0.7f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(I18n.t("scr_student_name"), modifier = Modifier.weight(1.3f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(I18n.t("scr_grade"), modifier = Modifier.weight(0.7f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(I18n.t("status"), modifier = Modifier.weight(1.8f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
            }
            HorizontalDivider(color = colors.outlineVariant)

            if (students.isEmpty()) {
                EmptyStateBox(I18n.t("scr_no_active"), icon = Icons.Outlined.EventAvailable)
            } else {
                students.forEach { student ->
                    val currentStatus = statusesMap[student.id]
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(student.studentNumber, modifier = Modifier.weight(0.7f), fontWeight = FontWeight.SemiBold)
                        Text(student.fullName, modifier = Modifier.weight(1.3f), fontWeight = FontWeight.Medium)
                        Text(student.grade, modifier = Modifier.weight(0.7f), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        Row(
                            modifier = Modifier.weight(1.8f),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(
                                "PRESENT" to I18n.t("status_present"),
                                "ABSENT" to I18n.t("status_absent"),
                                "LATE" to I18n.t("status_late"),
                                "EXCUSED" to I18n.t("status_excused")
                            ).forEach { (key, label) ->
                                val isSelected = currentStatus == key
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            try {
                                                service.recordAttendance(AttendanceInput(student.id, date, key))
                                                recordCount = attendanceRepository.count(date)
                                                records = attendanceRepository.recent(date, 200, recordsPage * 200)
                                                NotificationManager.showSuccess(I18n.t("scr_record_ok", student.fullName))
                                            } catch (exception: Exception) {
                                                NotificationManager.showError(exception.message ?: I18n.t("scr_record_fail"))
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (isSelected) colors.primaryContainer else Color.Transparent,
                                        contentColor = if (isSelected) colors.onPrimaryContainer else colors.onSurface
                                    ),
                                    border = BorderStroke(1.dp, if (isSelected) colors.primary else colors.outlineVariant)
                                ) {
                                    Text(if (isSelected) "✓ $label" else label, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.4f))
                }
            }

            if (totalStudentPages > 1) {
                PaginationControls(
                    currentPage = studentPage,
                    totalPages = totalStudentPages,
                    onPrevious = { if (studentPage > 0) studentPage-- },
                    onNext = { if (studentPage + 1 < totalStudentPages) studentPage++ }
                )
            }
        }

        SectionCard(
            title = com.schoolsystem.app.core.i18n.I18n.t("attendance_log_title", date, recordCount),
            subtitle = com.schoolsystem.app.core.i18n.I18n.t("attendance_log_sub"),
            icon = Icons.Outlined.History
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(com.schoolsystem.app.core.i18n.I18n.t("student_name"), modifier = Modifier.weight(1.4f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(com.schoolsystem.app.core.i18n.I18n.t("date"), modifier = Modifier.weight(0.9f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(com.schoolsystem.app.core.i18n.I18n.t("status"), modifier = Modifier.weight(0.8f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(com.schoolsystem.app.core.i18n.I18n.t("note"), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
            }
            HorizontalDivider(color = colors.outlineVariant)

            if (records.isEmpty()) {
                EmptyStateBox(com.schoolsystem.app.core.i18n.I18n.t("no_attendance_log_records"), icon = Icons.Outlined.History)
            } else {
                records.forEach { r ->
                    val (label, badgeType) = statusMeta(r.status)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(r.studentName, modifier = Modifier.weight(1.4f), fontWeight = FontWeight.Medium)
                        Text(r.date, modifier = Modifier.weight(0.9f), style = MaterialTheme.typography.bodySmall)
                        Row(modifier = Modifier.weight(0.8f)) {
                            StatusBadge(label, badgeType)
                        }
                        Text(r.note.ifBlank { "—" }, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.4f))
                }
            }
            PaginationControls(
                currentPage = recordsPage,
                totalPages = totalRecordsPages,
                onPrevious = {
                    if (recordsPage > 0) {
                        recordsPage--
                        records = attendanceRepository.recent(date, 200, recordsPage * 200)
                    }
                },
                onNext = {
                    if (recordsPage + 1 < totalRecordsPages) {
                        recordsPage++
                        records = attendanceRepository.recent(date, 200, recordsPage * 200)
                    }
                }
            )
        }
    }
}
