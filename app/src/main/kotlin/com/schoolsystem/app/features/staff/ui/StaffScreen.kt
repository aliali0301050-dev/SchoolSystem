package com.schoolsystem.app.features.staff.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.schoolsystem.app.core.database.DatabaseManager
import com.schoolsystem.app.designsystem.components.*
import com.schoolsystem.app.domain.StaffMember
import com.schoolsystem.app.features.staff.data.StaffRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun StaffScreen() {
    val repository = remember { StaffRepository() }
    val scope = rememberCoroutineScope()
    var search by remember { mutableStateOf("") }
    var version by remember { mutableStateOf(0) }
    var staffList by remember { mutableStateOf<List<StaffMember>>(emptyList()) }

    var editingId by remember { mutableStateOf<Long?>(null) }
    var staffNumber by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var roleTitle by remember { mutableStateOf("معلم / مدرس") }
    var department by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var active by remember { mutableStateOf(true) }

    fun clearForm() {
        editingId = null
        staffNumber = ""
        fullName = ""
        roleTitle = "معلم / مدرس"
        department = ""
        phone = ""
        email = ""
        active = true
    }

    LaunchedEffect(search, version) {
        staffList = withContext(Dispatchers.IO) { repository.allStaff(search) }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader("إدارة الكادر المدرسي", "إضافة وتعديل بيانات المعلمين والإداريين ومتابعة حالتهم الوظيفية")

        SectionCard(
            title = if (editingId == null) "إضافة عضو كادر جديد" else "تعديل بيانات: $fullName",
            subtitle = "أدخل الرقم الوظيفي والاسم والمسمى الوظيفي",
            icon = if (editingId == null) Icons.Outlined.PersonAdd else Icons.Outlined.Edit
        ) {
            FormRow {
                TextEntry("الرقم الوظيفي", staffNumber, { staffNumber = it }, Modifier.weight(0.9f))
                TextEntry("الاسم الكامل", fullName, { fullName = it }, Modifier.weight(1.3f))
                TextEntry("المسمى الوظيفي", roleTitle, { roleTitle = it }, Modifier.weight(1f))
            }
            FormRow {
                TextEntry("القسم / الاختصاص", department, { department = it }, Modifier.weight(1f))
                TextEntry("رقم الهاتف", phone, { phone = it }, Modifier.weight(1f))
                TextEntry("البريد الإلكتروني", email, { email = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                ActionButton(
                    label = if (editingId == null) "حفظ الموظف" else "حفظ التعديلات",
                    icon = Icons.Outlined.Save,
                    enabled = staffNumber.isNotBlank() && fullName.isNotBlank()
                ) {
                    val member = StaffMember(
                        id = editingId ?: 0L,
                        staffNumber = staffNumber.trim(),
                        fullName = fullName.trim(),
                        roleTitle = roleTitle.trim().ifBlank { "معلم" },
                        department = department.trim(),
                        phone = phone.trim(),
                        email = email.trim(),
                        active = active
                    )
                    scope.launch {
                        runCatching {
                            withContext(Dispatchers.IO) {
                                DatabaseManager.transaction { conn -> repository.saveStaff(conn, member) }
                            }
                        }.onSuccess {
                            clearForm()
                            version++
                            NotificationManager.showSuccess("تم حفظ بيانات الموظف بنجاح")
                        }.onFailure {
                            NotificationManager.showError(it.message ?: "تعذر حفظ بيانات الموظف")
                        }
                    }
                }
                if (editingId != null) {
                    ActionButton("إلغاء", isSecondary = true, icon = Icons.Outlined.Clear) { clearForm() }
                }
            }
        }

        SectionCard(
            title = "قائمة الكادر (${staffList.size})",
            subtitle = "البيانات المسجلة في قاعدة البيانات",
            icon = Icons.Outlined.Badge
        ) {
            TextEntry("بحث في الكادر", search, { search = it }, Modifier.fillMaxWidth(), placeholder = "اكتب اسم الموظف أو الرقم الوظيفي...")
            val colors = MaterialTheme.colorScheme
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("الرقم", modifier = Modifier.weight(0.75f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text("الاسم الكامل", modifier = Modifier.weight(1.3f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text("المسمى / القسم", modifier = Modifier.weight(1.1f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text("الهاتف", modifier = Modifier.weight(0.9f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text("الحالة", modifier = Modifier.weight(0.65f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text("تعديل", modifier = Modifier.width(48.dp), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
            }
            HorizontalDivider(color = colors.outlineVariant)
            if (staffList.isEmpty()) {
                EmptyStateBox("لا توجد سجلات مسجلة بعد في الكادر المدرسي", icon = Icons.Outlined.Badge)
            } else {
                staffList.forEach { staff ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(staff.staffNumber, modifier = Modifier.weight(0.75f), fontWeight = FontWeight.SemiBold)
                        Text(staff.fullName, modifier = Modifier.weight(1.3f), fontWeight = FontWeight.Medium)
                        Text(
                            listOf(staff.roleTitle, staff.department).filter { it.isNotBlank() }.joinToString(" • "),
                            modifier = Modifier.weight(1.1f),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                        Text(staff.phone.ifBlank { "—" }, modifier = Modifier.weight(0.9f), style = MaterialTheme.typography.bodySmall)
                        Row(modifier = Modifier.weight(0.65f)) {
                            StatusBadge(if (staff.active) "نشط" else "موقوف", if (staff.active) StatusType.SUCCESS else StatusType.WARNING)
                        }
                        IconButton(modifier = Modifier.width(48.dp), onClick = {
                            editingId = staff.id
                            staffNumber = staff.staffNumber
                            fullName = staff.fullName
                            roleTitle = staff.roleTitle
                            department = staff.department
                            phone = staff.phone
                            email = staff.email
                            active = staff.active
                        }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "تعديل", tint = colors.primary)
                        }
                    }
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.4f))
                }
            }
        }
    }
}
