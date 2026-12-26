package com.schoolsystem.app.features.notifications.ui

import com.schoolsystem.app.core.i18n.I18n
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.schoolsystem.app.features.notifications.data.NotificationRepository
import com.schoolsystem.app.features.notifications.domain.NotificationGenerator
import com.schoolsystem.app.features.notifications.domain.NotificationNoticeType
import com.schoolsystem.app.features.students.data.StudentRepository
import com.schoolsystem.app.designsystem.components.ActionButton
import com.schoolsystem.app.designsystem.components.DataLine
import com.schoolsystem.app.designsystem.components.DataTableHeader
import com.schoolsystem.app.designsystem.components.FormRow
import com.schoolsystem.app.designsystem.components.PageHeader
import com.schoolsystem.app.designsystem.components.SectionCard
import com.schoolsystem.app.designsystem.components.StudentPicker
import com.schoolsystem.app.designsystem.components.TextEntry
import com.schoolsystem.app.designsystem.components.NotificationManager
import java.awt.Desktop
import java.net.URI

@Composable
fun ParentNotificationsScreen() {
    val studentRepository = remember { StudentRepository() }
    val notificationRepository = remember { NotificationRepository() }
    val students = remember { studentRepository.all(statusFilter = "ACTIVE", limit = 500) }
    val clipboardManager = LocalClipboardManager.current

    var selectedStudentId by remember { mutableStateOf<Long?>(students.firstOrNull()?.id) }
    var selectedType by remember { mutableStateOf(NotificationNoticeType.ABSENCE_WARNING) }
    var customDetails by remember { mutableStateOf("") }
    var historyVersion by remember { mutableStateOf(0) }
    var bulkGrade by remember { mutableStateOf("") }

    val recentHistory = remember(historyVersion) { notificationRepository.recent(50) }

    val student = students.firstOrNull { it.id == selectedStudentId }
    val notice = remember(student, selectedType, customDetails) {
        student?.let { NotificationGenerator.generateNotice(it, selectedType, customDetails) }
    }

    val currentLang = com.schoolsystem.app.core.i18n.I18n.currentLanguage
    val noticeTypes = remember(currentLang) {
        listOf(
            NotificationNoticeType.ABSENCE_WARNING to com.schoolsystem.app.core.i18n.I18n.t("notice_absence_warning"),
            NotificationNoticeType.BEHAVIORAL_NOTICE to com.schoolsystem.app.core.i18n.I18n.t("notice_behavioral"),
            NotificationNoticeType.LOW_GRADE_ALERT to com.schoolsystem.app.core.i18n.I18n.t("notice_low_grade"),
            NotificationNoticeType.GENERAL_ANNOUNCEMENT to com.schoolsystem.app.core.i18n.I18n.t("notice_general")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        PageHeader(com.schoolsystem.app.core.i18n.I18n.t("parent_notifications"), com.schoolsystem.app.core.i18n.I18n.t("parent_notifications_subtitle"))

        SectionCard(com.schoolsystem.app.core.i18n.I18n.t("select_student_notice_type"), subtitle = com.schoolsystem.app.core.i18n.I18n.t("select_student_notice_type_sub")) {
            FormRow {
                StudentPicker(students, selectedStudentId) { selectedStudentId = it.id }
            }

            Spacer(Modifier.height(8.dp))

            Text(com.schoolsystem.app.core.i18n.I18n.t("notice_type"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                noticeTypes.forEach { (type, label) ->
                    ActionButton(
                        label = label,
                        isSecondary = selectedType != type
                    ) {
                        selectedType = type
                    }
                }
            }
        }

        SectionCard(com.schoolsystem.app.core.i18n.I18n.t("bulk_send_by_grade"), subtitle = com.schoolsystem.app.core.i18n.I18n.t("bulk_send_sub")) {
            FormRow {
                TextEntry(
                    label = com.schoolsystem.app.core.i18n.I18n.t("grade_level_optional"),
                    value = bulkGrade,
                    onValueChange = { bulkGrade = it },
                    placeholder = I18n.t("par2_grade_example"),
                    modifier = Modifier.weight(1f)
                )
                ActionButton(com.schoolsystem.app.core.i18n.I18n.t("save_notice_all_grade")) {
                    try {
                        val targets = students.filter {
                            bulkGrade.isBlank() || it.grade.contains(bulkGrade.trim(), ignoreCase = true)
                        }
                        require(targets.isNotEmpty()) { I18n.t("par2_no_targets") }
                        targets.forEach { target ->
                            val generated = NotificationGenerator.generateNotice(
                                target,
                                selectedType,
                                customDetails
                            )
                            notificationRepository.save(
                                target.id,
                                generated.type.name,
                                generated.title,
                                generated.messageText
                            )
                        }
                        historyVersion++
                        NotificationManager.showSuccess(I18n.t("par2_bulk_saved", targets.size))
                    } catch (exception: Exception) {
                        NotificationManager.showError(exception.message ?: I18n.t("par2_bulk_fail"))
                    }
                }
            }
        }

        SectionCard(com.schoolsystem.app.core.i18n.I18n.t("notice_details_content"), subtitle = com.schoolsystem.app.core.i18n.I18n.t("notice_details_sub")) {

            Spacer(Modifier.height(8.dp))

            TextEntry(
                label = com.schoolsystem.app.core.i18n.I18n.t("notice_details_label"),
                value = customDetails,
                onValueChange = { customDetails = it },
                placeholder = I18n.t("par2_details_hint"),
                modifier = Modifier.fillMaxWidth()
            )
        }

        notice?.let { generatedNotice ->
            SectionCard(com.schoolsystem.app.core.i18n.I18n.t("preview_save_notice"), subtitle = com.schoolsystem.app.core.i18n.I18n.t("preview_save_sub")) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = I18n.t("par2_guardian_line", generatedNotice.student.guardianName, generatedNotice.student.guardianPhone.ifBlank { I18n.t("par2_not_registered") }),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .padding(16.dp)
                    ) {
                        Text(
                            text = generatedNotice.messageText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ActionButton(com.schoolsystem.app.core.i18n.I18n.t("save_send_whatsapp")) {
                            try {
                                notificationRepository.save(
                                    studentId = generatedNotice.student.id,
                                    noticeType = generatedNotice.type.name,
                                    title = generatedNotice.title,
                                    message = generatedNotice.messageText
                                )
                                historyVersion++

                                if (generatedNotice.whatsappUrl.isNotBlank()) {
                                    if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                                        Desktop.getDesktop().browse(URI(generatedNotice.whatsappUrl))
                                        NotificationManager.showSuccess(I18n.t("par2_whatsapp_ok"))
                                    } else {
                                        clipboardManager.setText(AnnotatedString(generatedNotice.messageText))
                                        NotificationManager.showSuccess(I18n.t("par2_copied_saved"))
                                    }
                                } else {
                                    NotificationManager.showError(I18n.t("par2_no_phone"))
                                }
                            } catch (e: Exception) {
                                NotificationManager.showError(e.message ?: I18n.t("par2_save_fail"))
                            }
                        }

                        ActionButton(com.schoolsystem.app.core.i18n.I18n.t("copy_text_clipboard"), isSecondary = true) {
                            clipboardManager.setText(AnnotatedString(generatedNotice.messageText))
                            NotificationManager.showSuccess(I18n.t("par2_copied"))
                        }
                    }
                }
            }
        }

        SectionCard("${com.schoolsystem.app.core.i18n.I18n.t("sent_notifications_registry")} (${recentHistory.size})", subtitle = com.schoolsystem.app.core.i18n.I18n.t("sent_notifications_sub")) {
            DataTableHeader(listOf(
                com.schoolsystem.app.core.i18n.I18n.t("student"),
                com.schoolsystem.app.core.i18n.I18n.t("type"),
                com.schoolsystem.app.core.i18n.I18n.t("title"),
                com.schoolsystem.app.core.i18n.I18n.t("date_time")
            ))
            recentHistory.forEachIndexed { index, item ->
                DataLine(
                    listOf(item.studentName, item.noticeType, item.title, item.sentAt),
                    isEven = index % 2 == 1
                )
            }
            if (recentHistory.isEmpty()) {
                Text(com.schoolsystem.app.core.i18n.I18n.t("no_notifications_recorded"))
            }
        }
    }
}
