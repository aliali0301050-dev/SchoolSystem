package com.schoolsystem.app.features.users.ui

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
import com.schoolsystem.app.domain.AuditEntry
import com.schoolsystem.app.domain.User
import com.schoolsystem.app.core.security.SchoolService
import com.schoolsystem.app.designsystem.components.ActionButton
import com.schoolsystem.app.designsystem.components.DataLine
import com.schoolsystem.app.designsystem.components.DataTableHeader
import com.schoolsystem.app.designsystem.components.FormRow
import com.schoolsystem.app.designsystem.components.PageHeader
import com.schoolsystem.app.designsystem.components.PasswordEntry
import com.schoolsystem.app.designsystem.components.SectionCard
import com.schoolsystem.app.designsystem.components.TextEntry
import com.schoolsystem.app.designsystem.components.NotificationManager

@Composable
fun UsersAuditScreen(service: SchoolService) {
    var users by remember { mutableStateOf<List<User>>(service.users()) }
    var entries by remember { mutableStateOf<List<AuditEntry>>(service.auditEntries()) }
    var newUsername by remember { mutableStateOf("") }
    var newFullName by remember { mutableStateOf("") }
    var newUserPassword by remember { mutableStateOf("") }
    var newUserRole by remember { mutableStateOf("TEACHER") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader("إدارة المستخدمين وسجل التدقيق", "التحكم بصلاحيات الوصول ومتابعة السجل الأمني المشفّر")

        SectionCard("إضافة مستخدم جديد للنظام", subtitle = "إضافة حسابات طاقم التدريس واللجنة والمسؤولين") {
            FormRow {
                TextEntry("اسم المستخدم (Username)", newUsername, { newUsername = it }, Modifier.weight(1f))
                TextEntry("الاسم الكامل", newFullName, { newFullName = it }, Modifier.weight(1f))
            }
            FormRow {
                PasswordEntry("كلمة المرور (8 أحرف على الأقل)", newUserPassword, { newUserPassword = it }, Modifier.weight(1f))
                TextEntry("الدور (ADMIN / EXAM_COMMITTEE / TEACHER / COUNSELOR)", newUserRole, { newUserRole = it }, Modifier.weight(1f))
            }
            ActionButton("إنشاء الحساب 👤") {
                try {
                    service.createUser(newUsername, newUserPassword, newFullName, newUserRole.trim())
                    users = service.users()
                    entries = service.auditEntries()
                    newUsername = ""; newFullName = ""; newUserPassword = ""
                    newUserRole = "TEACHER"
                    NotificationManager.showSuccess("تم إنشاء الحساب بنجاح")
                } catch (exception: Exception) {
                    NotificationManager.showError(exception.message ?: "تعذر إنشاء الحساب")
                }
            }
        }

        SectionCard("قائمة الحسابات المسجلة (${users.size})", subtitle = "المستخدمون الحاليون وأدوارهم بالمنظومة") {
            DataTableHeader(listOf("اسم المستخدم", "الاسم الكامل", "الدور الوظيفي"))
            users.forEachIndexed { index, user ->
                DataLine(listOf(user.username, user.fullName, user.role), isEven = index % 2 == 1)
            }
        }

        SectionCard("سجل التدقيق الأمني 🔐 (${entries.size})", subtitle = "سجل غير قابل للتعديل يوثق جميع التغييرات المنجزة بالنظام") {
            DataTableHeader(listOf("الوقت", "المستخدم", "العملية", "التفاصيل المسجلة"))
            entries.forEachIndexed { index, entry ->
                DataLine(listOf(entry.createdAt, entry.username, entry.action, entry.details), isEven = index % 2 == 1)
            }
        }
    }
}
