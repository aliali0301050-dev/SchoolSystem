package com.schoolsystem.app.features.operations.ui

import com.schoolsystem.app.core.i18n.I18n
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.schoolsystem.app.designsystem.components.ActionButton
import com.schoolsystem.app.designsystem.components.DataLine
import com.schoolsystem.app.designsystem.components.DataTableHeader
import com.schoolsystem.app.designsystem.components.FormRow
import com.schoolsystem.app.designsystem.components.NotificationManager
import com.schoolsystem.app.designsystem.components.PageHeader
import com.schoolsystem.app.designsystem.components.SectionCard
import com.schoolsystem.app.designsystem.components.StudentPicker
import com.schoolsystem.app.designsystem.components.TextEntry
import com.schoolsystem.app.domain.StaffMember
import com.schoolsystem.app.domain.Student
import com.schoolsystem.app.domain.User
import com.schoolsystem.app.features.operations.domain.OperationsService
import java.time.LocalDate

@Composable
fun OperationsScreen(user: User, students: List<Student>) {
    val service = remember(user) { OperationsService(user) }
    var tab by remember { mutableStateOf(0) }
    var staffVersion by remember { mutableStateOf(0) }
    val staff = remember(staffVersion) { runCatching { service.staff() }.getOrDefault(emptyList()) }
    val currentLang = com.schoolsystem.app.core.i18n.I18n.currentLanguage
    val labels = remember(currentLang) {
        listOf(
            com.schoolsystem.app.core.i18n.I18n.t("tab_staff"),
            com.schoolsystem.app.core.i18n.I18n.t("tab_finance"),
            com.schoolsystem.app.core.i18n.I18n.t("tab_activities"),
            com.schoolsystem.app.core.i18n.I18n.t("tab_clinic"),
            com.schoolsystem.app.core.i18n.I18n.t("tab_language")
        )
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader(com.schoolsystem.app.core.i18n.I18n.t("operations_management"), com.schoolsystem.app.core.i18n.I18n.t("operations_subtitle"))
        TabRow(selectedTabIndex = tab) {
            labels.forEachIndexed { index, label ->
                Tab(selected = tab == index, onClick = { tab = index }, text = { Text(label) })
            }
        }
        when (tab) {
            0 -> StaffTab(service, staff, { staffVersion++ })
            1 -> FinanceTab(service, students)
            2 -> ActivitiesTab(service)
            3 -> ClinicTab(service, students)
            else -> LanguageTab(service)
        }
    }
}

@Composable
private fun StaffTab(service: OperationsService, staff: List<StaffMember>, refresh: () -> Unit) {
    var number by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var department by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var selectedStaffId by remember { mutableStateOf<Long?>(staff.firstOrNull()?.id) }
    var attendanceDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var attendanceStatus by remember { mutableStateOf("PRESENT") }
    var attendanceNote by remember { mutableStateOf("") }

    SectionCard(com.schoolsystem.app.core.i18n.I18n.t("add_staff_member"), subtitle = I18n.t("ops2_staff_sub")) {
        FormRow {
            TextEntry(com.schoolsystem.app.core.i18n.I18n.t("staff_number"), number, { number = it }, Modifier.weight(1f))
            TextEntry(com.schoolsystem.app.core.i18n.I18n.t("student_full_name"), name, { name = it }, Modifier.weight(2f))
        }
        FormRow {
            TextEntry(com.schoolsystem.app.core.i18n.I18n.t("role_title"), title, { title = it }, Modifier.weight(1f))
            TextEntry(com.schoolsystem.app.core.i18n.I18n.t("department_specialty"), department, { department = it }, Modifier.weight(1f))
        }
        FormRow {
            TextEntry(com.schoolsystem.app.core.i18n.I18n.t("phone"), phone, { phone = it }, Modifier.weight(1f))
            TextEntry(com.schoolsystem.app.core.i18n.I18n.t("email"), email, { email = it }, Modifier.weight(1f))
        }
        ActionButton(com.schoolsystem.app.core.i18n.I18n.t("save_employee")) {
            try {
                require(number.isNotBlank() && name.isNotBlank()) { I18n.t("ops2_number_name") }
                service.saveStaff(StaffMember(0, number, name, title, department, phone, email, true))
                number = ""; name = ""; title = ""; department = ""; phone = ""; email = ""
                refresh()
                NotificationManager.showSuccess(I18n.t("ops2_staff_saved"))
            } catch (exception: Exception) {
                NotificationManager.showError(exception.message ?: I18n.t("ops2_save_fail"))
            }
        }
    }

    SectionCard(com.schoolsystem.app.core.i18n.I18n.t("staff_attendance_payroll"), subtitle = attendanceDate) {
        TextEntry(I18n.t("ops2_date"), attendanceDate, { attendanceDate = it }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        val statuses = listOf("PRESENT","ABSENT","LATE","LEAVE","EXCUSED")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            statuses.forEach { status ->
                FilterChip(selected = attendanceStatus == status, onClick = { attendanceStatus = status }, label = { Text(status) })
            }
        }
        TextEntry(com.schoolsystem.app.core.i18n.I18n.t("note_col"), attendanceNote, { attendanceNote = it }, Modifier.fillMaxWidth())
        staff.forEach { member ->
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Text(member.fullName)
                ActionButton(member.staffNumber) {
                    try {
                        service.recordStaffAttendance(member.id, attendanceDate, attendanceStatus, attendanceNote)
                        NotificationManager.showSuccess(I18n.t("ops2_attended", member.fullName))
                    } catch (exception: Exception) {
                        NotificationManager.showError(exception.message ?: I18n.t("ops2_record_fail"))
                    }
                }
            }
        }
    }

    SectionCard("${com.schoolsystem.app.core.i18n.I18n.t("staff_list")} (${staff.size})") {
        DataTableHeader(listOf(com.schoolsystem.app.core.i18n.I18n.t("student_number"), com.schoolsystem.app.core.i18n.I18n.t("student_full_name"), com.schoolsystem.app.core.i18n.I18n.t("role_title"), com.schoolsystem.app.core.i18n.I18n.t("department_specialty"), com.schoolsystem.app.core.i18n.I18n.t("status")))
        staff.forEachIndexed { index, member ->
            DataLine(listOf(member.staffNumber, member.fullName, member.roleTitle, member.department, if (member.active) com.schoolsystem.app.core.i18n.I18n.t("active") else I18n.t("ops2_inactive")), isEven = index % 2 == 1)
        }
    }
}

@Composable
private fun FinanceTab(service: OperationsService, students: List<Student>) {
    var studentId by remember { mutableStateOf<Long?>(students.firstOrNull()?.id) }
    var due by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var paymentDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var note by remember { mutableStateOf("") }

    SectionCard(com.schoolsystem.app.core.i18n.I18n.t("define_fees_collection"), subtitle = com.schoolsystem.app.core.i18n.I18n.t("define_fees_sub")) {
        FormRow {
            StudentPicker(students, studentId) { studentId = it.id }
        }
        TextEntry(com.schoolsystem.app.core.i18n.I18n.t("fee_total_due"), due, { due = it }, Modifier.fillMaxWidth())
        ActionButton(com.schoolsystem.app.core.i18n.I18n.t("save_tuition")) {
            try {
                val id = studentId ?: throw IllegalArgumentException(I18n.t("ops2_pick_student"))
                service.setFeeAccount(id, due.toDouble())
                NotificationManager.showSuccess(I18n.t("ops2_balance_saved"))
            } catch (exception: Exception) {
                NotificationManager.showError(exception.message ?: I18n.t("ops2_save_fail"))
            }
        }
        Spacer(Modifier.height(12.dp))
        TextEntry(com.schoolsystem.app.core.i18n.I18n.t("collection_amount"), amount, { amount = it }, Modifier.fillMaxWidth())
        TextEntry(com.schoolsystem.app.core.i18n.I18n.t("payment_date"), paymentDate, { paymentDate = it }, Modifier.fillMaxWidth())
        TextEntry(com.schoolsystem.app.core.i18n.I18n.t("note_col"), note, { note = it }, Modifier.fillMaxWidth())
        ActionButton(com.schoolsystem.app.core.i18n.I18n.t("issue_receipt")) {
            try {
                val id = studentId ?: throw IllegalArgumentException(I18n.t("ops2_pick_student"))
                val receipt = service.recordFeePayment(id, amount.toDouble(), paymentDate, note)
                amount = ""; note = ""
                NotificationManager.showSuccess(I18n.t("ops2_receipt_ok", receipt))
            } catch (exception: Exception) {
                NotificationManager.showError(exception.message ?: I18n.t("ops2_receipt_fail"))
            }
        }
    }

    val accounts = remember { runCatching { service.feeAccounts() }.getOrDefault(emptyList()) }
    val payments = remember { runCatching { service.feePayments() }.getOrDefault(emptyList()) }
    SectionCard("${com.schoolsystem.app.core.i18n.I18n.t("fee_accounts_summary")} (${accounts.size})") {
        DataTableHeader(listOf(com.schoolsystem.app.core.i18n.I18n.t("student_name_col"), com.schoolsystem.app.core.i18n.I18n.t("total_due_col"), com.schoolsystem.app.core.i18n.I18n.t("paid_col"), com.schoolsystem.app.core.i18n.I18n.t("remaining_col")))
        accounts.forEachIndexed { index, account ->
            DataLine(listOf(account.studentName, account.totalDue.toString(), account.totalPaid.toString(), account.balance.toString()), isEven = index % 2 == 1)
        }
    }
    SectionCard("${com.schoolsystem.app.core.i18n.I18n.t("receipts_list")} (${payments.size})") {
        DataTableHeader(listOf(com.schoolsystem.app.core.i18n.I18n.t("receipt_no_col"), com.schoolsystem.app.core.i18n.I18n.t("student_name_col"), com.schoolsystem.app.core.i18n.I18n.t("amount_col"), com.schoolsystem.app.core.i18n.I18n.t("date_col")))
        payments.forEachIndexed { index, payment ->
            DataLine(listOf(payment.receiptNumber, payment.studentName, payment.amount.toString(), payment.paymentDate), isEven = index % 2 == 1)
        }
    }
}

@Composable
private fun ActivitiesTab(service: OperationsService) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var location by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var version by remember { mutableStateOf(0) }
    val activities = remember(version) { runCatching { service.activities() }.getOrDefault(emptyList()) }

    SectionCard(com.schoolsystem.app.core.i18n.I18n.t("register_activity")) {
        TextEntry(com.schoolsystem.app.core.i18n.I18n.t("activity_heading"), title, { title = it }, Modifier.fillMaxWidth())
        TextEntry(com.schoolsystem.app.core.i18n.I18n.t("category_label"), category, { category = it }, Modifier.fillMaxWidth())
        TextEntry(com.schoolsystem.app.core.i18n.I18n.t("date"), date, { date = it }, Modifier.fillMaxWidth())
        TextEntry(com.schoolsystem.app.core.i18n.I18n.t("location"), location, { location = it }, Modifier.fillMaxWidth())
        TextEntry(com.schoolsystem.app.core.i18n.I18n.t("description"), description, { description = it }, Modifier.fillMaxWidth())
        ActionButton(com.schoolsystem.app.core.i18n.I18n.t("save_activity")) {
            try {
                require(title.isNotBlank()) { I18n.t("ops2_event_title") }
                service.addActivity(title, category, date, location, description)
                title = ""; category = ""; location = ""; description = ""
                version++
                NotificationManager.showSuccess(I18n.t("ops2_activity_saved"))
            } catch (exception: Exception) {
                NotificationManager.showError(exception.message ?: I18n.t("ops2_save_fail"))
            }
        }
    }

    SectionCard("${com.schoolsystem.app.core.i18n.I18n.t("registered_activities")} (${activities.size})") {
        DataTableHeader(listOf(com.schoolsystem.app.core.i18n.I18n.t("date"), com.schoolsystem.app.core.i18n.I18n.t("title"), com.schoolsystem.app.core.i18n.I18n.t("category"), com.schoolsystem.app.core.i18n.I18n.t("location")))
        activities.forEachIndexed { index, activity ->
            DataLine(listOf(activity.date, activity.title, activity.category, activity.location), isEven = index % 2 == 1)
        }
    }
}

@Composable
private fun ClinicTab(service: OperationsService, students: List<Student>) {
    var studentId by remember { mutableStateOf<Long?>(students.firstOrNull()?.id) }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var type by remember { mutableStateOf("VISIT") }
    var details by remember { mutableStateOf("") }
    var treatment by remember { mutableStateOf("") }
    var version by remember { mutableStateOf(0) }
    val records = remember(studentId, version) {
        studentId?.let { runCatching { service.medicalRecords(it) }.getOrDefault(emptyList()) }.orEmpty()
    }

    SectionCard(com.schoolsystem.app.core.i18n.I18n.t("student_health_record"), subtitle = com.schoolsystem.app.core.i18n.I18n.t("student_health_sub")) {
        StudentPicker(students, studentId) { studentId = it.id }
        TextEntry(com.schoolsystem.app.core.i18n.I18n.t("date"), date, { date = it }, Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("VISIT","MEDICATION","INJURY","ALLERGY","CHRONIC").forEach {
                FilterChip(selected = type == it, onClick = { type = it }, label = { Text(it) })
            }
        }
        TextEntry(com.schoolsystem.app.core.i18n.I18n.t("health_details"), details, { details = it }, Modifier.fillMaxWidth())
        TextEntry(com.schoolsystem.app.core.i18n.I18n.t("treatment_action"), treatment, { treatment = it }, Modifier.fillMaxWidth())
        ActionButton(com.schoolsystem.app.core.i18n.I18n.t("save_health_record")) {
            try {
                val id = studentId ?: throw IllegalArgumentException(I18n.t("ops2_pick_student"))
                service.addMedicalRecord(id, date, type, details, treatment)
                details = ""; treatment = ""; version++
                NotificationManager.showSuccess(I18n.t("ops2_health_saved"))
            } catch (exception: Exception) {
                NotificationManager.showError(exception.message ?: I18n.t("ops2_save_fail"))
            }
        }
    }

    SectionCard("${com.schoolsystem.app.core.i18n.I18n.t("clinic_records")} (${records.size})") {
        DataTableHeader(listOf(com.schoolsystem.app.core.i18n.I18n.t("date"), com.schoolsystem.app.core.i18n.I18n.t("type"), com.schoolsystem.app.core.i18n.I18n.t("details"), com.schoolsystem.app.core.i18n.I18n.t("treatment")))
        records.forEachIndexed { index, record ->
            DataLine(listOf(record.date, record.recordType, record.details, record.treatment), isEven = index % 2 == 1)
        }
    }
}

@Composable
private fun LanguageTab(service: OperationsService) {
    var language by remember { mutableStateOf(runCatching { service.language() }.getOrDefault("ar")) }
    SectionCard(com.schoolsystem.app.core.i18n.I18n.t("system_interface_language"), subtitle = com.schoolsystem.app.core.i18n.I18n.t("system_interface_sub")) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("ar" to "العربية", "en" to "English", "ku" to "کوردی").forEach { (code, label) ->
                FilterChip(selected = language == code, onClick = { language = code }, label = { Text(label) })
            }
        }
        Spacer(Modifier.height(12.dp))
        ActionButton(com.schoolsystem.app.core.i18n.I18n.t("save_language")) {
            try {
                service.setLanguage(language)
                NotificationManager.showSuccess(I18n.t("ops2_lang_saved"))
            } catch (exception: Exception) {
                NotificationManager.showError(exception.message ?: I18n.t("ops2_save_fail"))
            }
        }
    }
}
