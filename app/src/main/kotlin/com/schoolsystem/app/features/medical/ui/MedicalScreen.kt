package com.schoolsystem.app.features.medical.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.schoolsystem.app.core.database.DatabaseManager
import com.schoolsystem.app.designsystem.components.*
import com.schoolsystem.app.domain.MedicalRecord
import com.schoolsystem.app.domain.Student
import com.schoolsystem.app.features.medical.data.MedicalRepository
import com.schoolsystem.app.features.students.data.StudentRepository
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val recordTypes = listOf(
    "VISIT" to "زيارة",
    "MEDICATION" to "دواء",
    "INJURY" to "إصابة",
    "ALLERGY" to "حساسية",
    "CHRONIC" to "حالة مزمنة"
)

@Composable
fun MedicalScreen() {
    val repository = remember { MedicalRepository() }
    val studentRepository = remember { StudentRepository() }
    val scope = rememberCoroutineScope()

    var search by remember { mutableStateOf("") }
    var version by remember { mutableStateOf(0) }
    var records by remember { mutableStateOf<List<MedicalRecord>>(emptyList()) }
    var students by remember { mutableStateOf<List<Student>>(emptyList()) }

    var selectedStudentId by remember { mutableStateOf<Long?>(null) }
    var recordDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var recordType by remember { mutableStateOf("VISIT") }
    var details by remember { mutableStateOf("") }
    var treatment by remember { mutableStateOf("") }
    var confidential by remember { mutableStateOf(true) }

    LaunchedEffect(search, version) {
        val loaded = withContext(Dispatchers.IO) {
            repository.allRecords(search) to studentRepository.all(statusFilter = "ACTIVE", limit = 500)
        }
        records = loaded.first
        students = loaded.second
        if (selectedStudentId == null) selectedStudentId = loaded.second.firstOrNull()?.id
    }

    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader("العيادة الطبية", "توثيق الزيارات والحالات الصحية والإصابات للطلاب محلياً")

        SectionCard("إضافة سجل طبي جديد", subtitle = "اختر الطالب ونوع الحالة وتفاصيل العلاج", icon = Icons.Outlined.Add) {
            FormRow {
                StudentPicker(students, selectedStudentId) { selectedStudentId = it.id }
                TextEntry("التاريخ (YYYY-MM-DD)", recordDate, { recordDate = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                recordTypes.forEach { (key, label) ->
                    ActionButton(label, isSecondary = recordType != key) { recordType = key }
                }
            }
            FormRow {
                TextEntry("التفاصيل", details, { details = it }, Modifier.weight(1.3f))
                TextEntry("العلاج / الإجراء", treatment, { treatment = it }, Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Checkbox(checked = confidential, onCheckedChange = { confidential = it })
                Text("سجل سري")
                Spacer(Modifier.weight(1f))
                ActionButton(
                    label = "حفظ السجل الطبي",
                    icon = Icons.Outlined.Add,
                    enabled = selectedStudentId != null && details.isNotBlank()
                ) {
                    val sid = selectedStudentId ?: return@ActionButton
                    scope.launch {
                        runCatching {
                            withContext(Dispatchers.IO) {
                                DatabaseManager.transaction { conn ->
                                    repository.addRecord(conn, sid, recordDate.trim(), recordType, details.trim(), treatment.trim(), confidential)
                                }
                            }
                        }.onSuccess {
                            details = ""
                            treatment = ""
                            version++
                            NotificationManager.showSuccess("تم حفظ السجل الطبي بنجاح")
                        }.onFailure {
                            NotificationManager.showError(it.message ?: "تعذر حفظ السجل الطبي")
                        }
                    }
                }
            }
        }

        SectionCard("سجلات العيادة (${records.size})", subtitle = "الأرشيف الطبي المحفوظ", icon = Icons.Outlined.LocalHospital) {
            TextEntry("بحث في السجلات الطبية", search, { search = it }, Modifier.fillMaxWidth(), placeholder = "ابحث باسم الطالب أو التفاصيل...")
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("الطالب", modifier = Modifier.weight(1.2f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text("التاريخ", modifier = Modifier.weight(0.8f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text("النوع", modifier = Modifier.weight(0.8f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text("التفاصيل", modifier = Modifier.weight(1.4f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text("العلاج", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text("الخصوصية", modifier = Modifier.weight(0.65f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
            }
            HorizontalDivider(color = colors.outlineVariant)
            if (records.isEmpty()) {
                EmptyStateBox("لا توجد سجلات طبية مسجلة بعد", icon = Icons.Outlined.LocalHospital)
            } else {
                records.forEach { rec ->
                    val typeLabel = recordTypes.firstOrNull { it.first == rec.recordType }?.second ?: rec.recordType
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(rec.studentName, modifier = Modifier.weight(1.2f), fontWeight = FontWeight.Medium)
                        Text(rec.date, modifier = Modifier.weight(0.8f), style = MaterialTheme.typography.bodySmall)
                        Row(modifier = Modifier.weight(0.8f)) { StatusBadge(typeLabel, StatusType.INFO) }
                        Text(rec.details, modifier = Modifier.weight(1.4f), style = MaterialTheme.typography.bodySmall)
                        Text(rec.treatment.ifBlank { "—" }, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        Row(modifier = Modifier.weight(0.65f)) {
                            StatusBadge(if (rec.confidential) "سري" else "عام", if (rec.confidential) StatusType.WARNING else StatusType.SUCCESS)
                        }
                    }
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.4f))
                }
            }
        }
    }
}
