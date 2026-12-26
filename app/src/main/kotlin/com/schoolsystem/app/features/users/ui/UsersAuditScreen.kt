package com.schoolsystem.app.features.users.ui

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
        PageHeader(com.schoolsystem.app.core.i18n.I18n.t("users_audit_management"), com.schoolsystem.app.core.i18n.I18n.t("users_audit_subtitle"))

        SectionCard(com.schoolsystem.app.core.i18n.I18n.t("add_new_user"), subtitle = com.schoolsystem.app.core.i18n.I18n.t("add_user_sub")) {
            FormRow {
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("username_field"), newUsername, { newUsername = it }, Modifier.weight(1f))
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("full_name"), newFullName, { newFullName = it }, Modifier.weight(1f))
            }
            FormRow {
                PasswordEntry(com.schoolsystem.app.core.i18n.I18n.t("password_min_8"), newUserPassword, { newUserPassword = it }, Modifier.weight(1f))
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("role_field"), newUserRole, { newUserRole = it }, Modifier.weight(1f))
            }
            ActionButton(com.schoolsystem.app.core.i18n.I18n.t("create_account_action")) {
                try {
                    service.createUser(newUsername, newUserPassword, newFullName, newUserRole.trim())
                    users = service.users()
                    entries = service.auditEntries()
                    newUsername = ""; newFullName = ""; newUserPassword = ""
                    newUserRole = "TEACHER"
                    NotificationManager.showSuccess(I18n.t("scr_account_ok"))
                } catch (exception: Exception) {
                    NotificationManager.showError(exception.message ?: I18n.t("scr_account_fail"))
                }
            }
        }

        SectionCard("${com.schoolsystem.app.core.i18n.I18n.t("registered_accounts_list")} (${users.size})", subtitle = com.schoolsystem.app.core.i18n.I18n.t("registered_accounts_sub")) {
            DataTableHeader(listOf(com.schoolsystem.app.core.i18n.I18n.t("username"), com.schoolsystem.app.core.i18n.I18n.t("full_name"), com.schoolsystem.app.core.i18n.I18n.t("job_role")))
            users.forEachIndexed { index, user ->
                DataLine(listOf(user.username, user.fullName, user.role), isEven = index % 2 == 1)
            }
        }

        SectionCard("${com.schoolsystem.app.core.i18n.I18n.t("security_audit_log")} (${entries.size})", subtitle = com.schoolsystem.app.core.i18n.I18n.t("security_audit_sub")) {
            DataTableHeader(listOf(com.schoolsystem.app.core.i18n.I18n.t("time"), com.schoolsystem.app.core.i18n.I18n.t("username"), com.schoolsystem.app.core.i18n.I18n.t("operation"), com.schoolsystem.app.core.i18n.I18n.t("recorded_details")))
            entries.forEachIndexed { index, entry ->
                DataLine(listOf(entry.createdAt, entry.username, entry.action, entry.details), isEven = index % 2 == 1)
            }
        }
    }
}
