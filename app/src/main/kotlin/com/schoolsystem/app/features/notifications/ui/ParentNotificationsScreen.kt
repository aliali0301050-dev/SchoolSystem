package com.schoolsystem.app.features.notifications.ui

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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader("إشعارات أولياء الأمور (WhatsApp & SMS)", "توليد وإرسال وحفظ تنبيهات الغياب والسلوك والمستوى الدراسي")

        SectionCard("1. تحديد الطالب ونوع التنبيه", subtitle = "اختر الطالب ونوع الإشعار المطلوب إنشاؤه وحفظه بالسجل") {
            FormRow {
                StudentPicker(students, selectedStudentId) { selectedStudentId = it.id }
            }

            Spacer(Modifier.height(8.dp))

            Text("نوع الإشعار:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    NotificationNoticeType.ABSENCE_WARNING to "إنذار غياب",
                    NotificationNoticeType.BEHAVIORAL_NOTICE to "ملاحظة سلوكية",
                    NotificationNoticeType.LOW_GRADE_ALERT to "تنبيه المستوى الدراسي",
                    NotificationNoticeType.GENERAL_ANNOUNCEMENT to "إعلان عام"
                ).forEach { (type, label) ->
                    ActionButton(
                        label = label,
                        isSecondary = selectedType != type
                    ) {
                        selectedType = type
                    }
                }
            }
        }

        SectionCard("إرسال جماعي حسب الصف", subtitle = "حفظ إشعار موحد لجميع طلاب الصف المحدد") {
            FormRow {
                TextEntry(
                    label = "الصف الدراسي (اتركه فارغاً للجميع)",
                    value = bulkGrade,
                    onValueChange = { bulkGrade = it },
                    placeholder = "مثال: الثالث الابتدائي",
                    modifier = Modifier.weight(1f)
                )
                ActionButton("حفظ الإشعار لجميع طلاب الصف") {
                    try {
                        val targets = students.filter {
                            bulkGrade.isBlank() || it.grade.contains(bulkGrade.trim(), ignoreCase = true)
                        }
                        require(targets.isNotEmpty()) { "لا يوجد طلاب مطابقون للصف المحدد" }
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
                        NotificationManager.showSuccess("تم حفظ ${targets.size} إشعاراً في السجل")
                    } catch (exception: Exception) {
                        NotificationManager.showError(exception.message ?: "تعذر الإرسال الجماعي")
                    }
                }
            }
        }

        SectionCard("2. تفاصيل ومحتوى الإشعار", subtitle = "تخصيص نص الرسالة وإرسالها أو حفظها") {

            Spacer(Modifier.height(8.dp))

            TextEntry(
                label = "تفاصيل الملاحظة أو المادة أو سبب التنبيه",
                value = customDetails,
                onValueChange = { customDetails = it },
                placeholder = "اكتب أي تفاصيل إضافية للرسالة...",
                modifier = Modifier.fillMaxWidth()
            )
        }

        notice?.let { generatedNotice ->
            SectionCard("3. معاينة وحفظ وتوليد الرسالة الجاهزة", subtitle = "حفظ الإشعار بقاعدة البيانات والإرسال الفوري عبر الواتساب") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "ولي الأمر: ${generatedNotice.student.guardianName} | هاتف: ${generatedNotice.student.guardianPhone.ifBlank { "غير مسجل" }}",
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
                        ActionButton("حفظ السجل وإرسال عبر WhatsApp 💬") {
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
                                        NotificationManager.showSuccess("تم حفظ الإشعار وفتح الواتساب بنجاح")
                                    } else {
                                        clipboardManager.setText(AnnotatedString(generatedNotice.messageText))
                                        NotificationManager.showSuccess("تم حفظ الإشعار ونسخ النص للحافظة")
                                    }
                                } else {
                                    NotificationManager.showError("رقم هاتف ولي الأمر غير مسجل")
                                }
                            } catch (e: Exception) {
                                NotificationManager.showError(e.message ?: "تعذر حفظ الإشعار")
                            }
                        }

                        ActionButton("نسخ النص للحافظة 📋", isSecondary = true) {
                            clipboardManager.setText(AnnotatedString(generatedNotice.messageText))
                            NotificationManager.showSuccess("تم نسخ نص الرسالة للحافظة بنجاح")
                        }
                    }
                }
            }
        }

        SectionCard("سجل الإشعارات المرسلة (${recentHistory.size})", subtitle = "الأرشيف المحفوظ لقاعدة البيانات للإشعارات الموجهة لأولياء الأمور") {
            DataTableHeader(listOf("الطالب", "نوع الإشعار", "العنوان", "التاريخ والوقت"))
            recentHistory.forEachIndexed { index, item ->
                DataLine(
                    listOf(item.studentName, item.noticeType, item.title, item.sentAt),
                    isEven = index % 2 == 1
                )
            }
            if (recentHistory.isEmpty()) {
                Text("لا توجد إشعارات مسجلة بعد.")
            }
        }
    }
}
