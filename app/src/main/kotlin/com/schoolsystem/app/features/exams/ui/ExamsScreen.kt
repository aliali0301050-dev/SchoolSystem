package com.schoolsystem.app.features.exams.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.schoolsystem.app.designsystem.components.*
import com.schoolsystem.app.features.exams.data.ExamRepository

@Composable
fun ExamsScreen() {
    val repository = remember { ExamRepository() }
    val exams = remember { repository.allExams() }

    Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader(com.schoolsystem.app.core.i18n.I18n.t("exams_schedule"), com.schoolsystem.app.core.i18n.I18n.t("exams_subtitle"))

        SectionCard("${com.schoolsystem.app.core.i18n.I18n.t("central_exams_schedule")} (${exams.size})", subtitle = com.schoolsystem.app.core.i18n.I18n.t("exam_dates_subjects_halls")) {
            DataTableHeader(listOf(
                com.schoolsystem.app.core.i18n.I18n.t("exam_date"),
                com.schoolsystem.app.core.i18n.I18n.t("day"),
                com.schoolsystem.app.core.i18n.I18n.t("subject"),
                com.schoolsystem.app.core.i18n.I18n.t("grade_level"),
                com.schoolsystem.app.core.i18n.I18n.t("time"),
                com.schoolsystem.app.core.i18n.I18n.t("hall")
            ))
            exams.forEachIndexed { index, exam ->
                DataLine(
                    listOf(
                        exam.examDate,
                        exam.dayName,
                        exam.subjectName,
                        exam.grade,
                        exam.examTime,
                        exam.hallName
                    ),
                    isEven = index % 2 == 1
                )
            }
            if (exams.isEmpty()) {
                DataLine(listOf(com.schoolsystem.app.core.i18n.I18n.t("no_exams_recorded"), "", "", "", "", ""), isEven = false)
            }
        }
    }
}
