package com.schoolsystem.app.features.grades.ui

import com.schoolsystem.app.core.i18n.I18n
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.schoolsystem.app.domain.GradeInput
import com.schoolsystem.app.features.grades.data.GradeRepository
import com.schoolsystem.app.features.grades.data.SubjectRepository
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
import com.schoolsystem.app.designsystem.components.SubjectPicker
import com.schoolsystem.app.designsystem.components.TextEntry
import com.schoolsystem.app.designsystem.components.NotificationManager

@Composable
fun GradesScreen(service: SchoolService) {
    val students = remember { StudentRepository().all(statusFilter = "ACTIVE") }
    val subjects = remember { SubjectRepository().all() }
    val repository = remember { GradeRepository() }
    val pageSize = 100
    var page by remember { mutableStateOf(0) }
    var studentId by remember { mutableStateOf<Long?>(students.firstOrNull()?.id) }
    var subjectId by remember { mutableStateOf<Long?>(subjects.firstOrNull()?.id) }
    var assessment by remember { mutableStateOf("") }
    var score by remember { mutableStateOf("") }
    var maxScore by remember { mutableStateOf("100") }
    var records by remember { mutableStateOf(repository.all(limit = pageSize)) }
    var totalRecords by remember { mutableStateOf(repository.count()) }

    val totalPages = maxOf(1, (totalRecords + pageSize - 1) / pageSize)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader(com.schoolsystem.app.core.i18n.I18n.t("grades_management"), com.schoolsystem.app.core.i18n.I18n.t("grades_subtitle"))

        SectionCard(com.schoolsystem.app.core.i18n.I18n.t("add_new_grade"), subtitle = com.schoolsystem.app.core.i18n.I18n.t("add_grade_subtitle")) {
            FormRow {
                StudentPicker(students, studentId) { studentId = it.id }
                SubjectPicker(subjects, subjectId) { subjectId = it.id }
            }
            FormRow {
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("assessment_name"), assessment, { assessment = it }, Modifier.weight(1.5f))
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("earned_score"), score, { score = it }, Modifier.weight(1f))
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("max_score"), maxScore, { maxScore = it }, Modifier.weight(1f))
            }
            ActionButton(com.schoolsystem.app.core.i18n.I18n.t("save_grade")) {
                try {
                    val actualScore = score.toDouble()
                    val maximum = maxScore.toDouble()
                    val student = studentId ?: error(I18n.t("scr_pick_student"))
                    val subject = subjectId ?: error(I18n.t("scr_pick_subject"))
                    service.addGrade(GradeInput(student, subject, assessment, actualScore, maximum))
                    records = repository.all(limit = pageSize, offset = page * pageSize)
                    totalRecords = repository.count()
                    assessment = ""; score = ""
                    NotificationManager.showSuccess(I18n.t("scr_grade_ok"))
                } catch (exception: Exception) {
                    NotificationManager.showError(exception.message ?: I18n.t("scr_grade_fail"))
                }
            }
        }

        SectionCard("${com.schoolsystem.app.core.i18n.I18n.t("grades_registry")} ($totalRecords)", subtitle = com.schoolsystem.app.core.i18n.I18n.t("grades_registry_sub")) {
            DataTableHeader(listOf(
                com.schoolsystem.app.core.i18n.I18n.t("student"),
                com.schoolsystem.app.core.i18n.I18n.t("subject"),
                com.schoolsystem.app.core.i18n.I18n.t("assessment"),
                com.schoolsystem.app.core.i18n.I18n.t("score"),
                com.schoolsystem.app.core.i18n.I18n.t("percentage"),
                com.schoolsystem.app.core.i18n.I18n.t("grade")
            ))
            records.forEachIndexed { index, grade ->
                val gradeAssessment = service.assessGrade(grade.score, grade.maxScore)
                DataLine(
                    listOf(
                        grade.studentName, grade.subjectName, grade.assessment,
                        "${grade.score}/${grade.maxScore}",
                        "%.1f%%".format(gradeAssessment.percentage),
                        gradeAssessment.suggestedGrade
                    ),
                    isEven = index % 2 == 1
                )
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
