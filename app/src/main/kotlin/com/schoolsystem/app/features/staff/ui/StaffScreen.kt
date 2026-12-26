package com.schoolsystem.app.features.staff.ui

import com.schoolsystem.app.core.i18n.I18n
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
    var roleTitle by remember { mutableStateOf(com.schoolsystem.app.core.i18n.I18n.t("role_teacher_default")) }
    var department by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var active by remember { mutableStateOf(true) }

    fun clearForm() {
        editingId = null
        staffNumber = ""
        fullName = ""
        roleTitle = com.schoolsystem.app.core.i18n.I18n.t("role_teacher_default")
        department = ""
        phone = ""
        email = ""
        notes = ""
        active = true
    }

    LaunchedEffect(search, version) {
        staffList = withContext(Dispatchers.IO) { repository.allStaff(search) }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionCard(
            title = if (editingId == null) com.schoolsystem.app.core.i18n.I18n.t("add_new_staff") else I18n.t("stf2_edit_title", fullName),
            subtitle = com.schoolsystem.app.core.i18n.I18n.t("add_staff_sub"),
            icon = if (editingId == null) Icons.Outlined.PersonAdd else Icons.Outlined.Edit
        ) {
            FormRow {
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("staff_number"), staffNumber, { staffNumber = it }, Modifier.weight(0.9f))
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("student_full_name"), fullName, { fullName = it }, Modifier.weight(1.3f))
                DropdownSelectEntry(
                    label = com.schoolsystem.app.core.i18n.I18n.t("role_title"),
                    value = roleTitle,
                    options = listOf("معلم", "مدرس", "استاذ", "إداري", "معاون مدير", "مدير المدرسة", "مرشد تربوي", "أمين مكتبة", "محاسب"),
                    onValueChange = { roleTitle = it },
                    modifier = Modifier.weight(1f)
                )
            }
            FormRow {
                DropdownSelectEntry(
                    label = com.schoolsystem.app.core.i18n.I18n.t("department_specialty"),
                    value = department,
                    options = listOf("اللغة العربية", "الرياضيات", "اللغة الإنكليزية", "العلوم", "الاجتماعيات", "الفيزياء", "الكيمياء", "الأحياء", "الحاسوب", "التربية الإسلامية", "الشؤون الإدارية والمالية"),
                    onValueChange = { department = it },
                    modifier = Modifier.weight(1f)
                )
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("phone_number"), phone, { phone = it }, Modifier.weight(1f))
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("email"), email, { email = it }, Modifier.weight(1f))
            }
            TextEntry(com.schoolsystem.app.core.i18n.I18n.t("note"), notes, { notes = it }, Modifier.fillMaxWidth())

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                ActionButton(
                    label = if (editingId == null) com.schoolsystem.app.core.i18n.I18n.t("save_employee") else I18n.t("stf2_save_changes"),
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
                        active = active,
                        notes = notes.trim()
                    )
                    scope.launch {
                        runCatching {
                            withContext(Dispatchers.IO) {
                                DatabaseManager.transaction { conn -> repository.saveStaff(conn, member) }
                            }
                        }.onSuccess {
                            clearForm()
                            version++
                            NotificationManager.showSuccess(I18n.t("stf2_saved"))
                        }.onFailure {
                            NotificationManager.showError(it.message ?: I18n.t("stf2_save_fail"))
                        }
                    }
                }
                if (editingId != null) {
                    ActionButton(com.schoolsystem.app.core.i18n.I18n.t("cancel"), isSecondary = true, icon = Icons.Outlined.Clear) { clearForm() }
                }
            }
        }

        SectionCard(
            title = "${com.schoolsystem.app.core.i18n.I18n.t("staff_list")} (${staffList.size})",
            subtitle = com.schoolsystem.app.core.i18n.I18n.t("saved_records_db"),
            icon = Icons.Outlined.Badge
        ) {
            TextEntry(com.schoolsystem.app.core.i18n.I18n.t("search_staff"), search, { search = it }, Modifier.fillMaxWidth(), placeholder = com.schoolsystem.app.core.i18n.I18n.t("search_staff_placeholder"))
            val colors = MaterialTheme.colorScheme
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(com.schoolsystem.app.core.i18n.I18n.t("student_number"), modifier = Modifier.weight(0.75f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(com.schoolsystem.app.core.i18n.I18n.t("student_full_name"), modifier = Modifier.weight(1.3f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(com.schoolsystem.app.core.i18n.I18n.t("role_title"), modifier = Modifier.weight(1.1f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(com.schoolsystem.app.core.i18n.I18n.t("phone"), modifier = Modifier.weight(0.9f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(com.schoolsystem.app.core.i18n.I18n.t("note"), modifier = Modifier.weight(1.2f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(com.schoolsystem.app.core.i18n.I18n.t("status"), modifier = Modifier.weight(0.65f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(com.schoolsystem.app.core.i18n.I18n.t("edit"), modifier = Modifier.width(48.dp), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
            }
            HorizontalDivider(color = colors.outlineVariant)
            if (staffList.isEmpty()) {
                EmptyStateBox(com.schoolsystem.app.core.i18n.I18n.t("no_activities_recorded"), icon = Icons.Outlined.Badge)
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
                        Text(staff.notes.ifBlank { "—" }, modifier = Modifier.weight(1.2f), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        Row(modifier = Modifier.weight(0.65f)) {
                            StatusBadge(if (staff.active) com.schoolsystem.app.core.i18n.I18n.t("active") else com.schoolsystem.app.core.i18n.I18n.t("suspended"), if (staff.active) StatusType.SUCCESS else StatusType.WARNING)
                        }
                        IconButton(modifier = Modifier.width(48.dp), onClick = {
                            editingId = staff.id
                            staffNumber = staff.staffNumber
                            fullName = staff.fullName
                            roleTitle = staff.roleTitle
                            department = staff.department
                            phone = staff.phone
                            email = staff.email
                            notes = staff.notes
                            active = staff.active
                        }) {
                            Icon(Icons.Outlined.Edit, contentDescription = com.schoolsystem.app.core.i18n.I18n.t("edit"), tint = colors.primary)
                        }
                    }
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.4f))
                }
            }
        }
    }
}
