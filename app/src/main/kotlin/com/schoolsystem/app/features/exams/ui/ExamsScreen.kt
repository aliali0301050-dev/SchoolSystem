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
        PageHeader("جداول الامتحانات", "عرض جداول الامتحانات الشهرية والنهائية والقاعات الامتحانية محلياً")

        SectionCard("جدول الامتحانات المركزية (${exams.size})", subtitle = "المواعيد، المواد، والقاعات الامتحانية") {
            DataTableHeader(listOf("تاريخ الامتحان", "اليوم", "المادة", "الصف", "الوقت", "القاعة"))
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
                DataLine(listOf("لا توجد امتحانات مسجلة بالجدول بعد", "", "", "", "", ""), isEven = false)
            }
        }
    }
}
