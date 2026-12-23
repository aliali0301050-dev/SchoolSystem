package com.schoolsystem.app.features.operations.ui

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
    val labels = listOf("الكادر والدوام", "الرسوم والقبوض", "الأنشطة", "العيادة", "اللغة")

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader("الشؤون المؤسسية والعمليات", "إدارة الكادر والرسوم والأنشطة والسجلات الصحية")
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

    SectionCard("إضافة عضو كادر", subtitle = "معلمون ومشرفون وموظفون إداريون") {
        FormRow {
            TextEntry("الرقم الوظيفي", number, { number = it }, Modifier.weight(1f))
            TextEntry("الاسم الكامل", name, { name = it }, Modifier.weight(2f))
        }
        FormRow {
            TextEntry("المسمى الوظيفي", title, { title = it }, Modifier.weight(1f))
            TextEntry("القسم", department, { department = it }, Modifier.weight(1f))
        }
        FormRow {
            TextEntry("الهاتف", phone, { phone = it }, Modifier.weight(1f))
            TextEntry("البريد الإلكتروني", email, { email = it }, Modifier.weight(1f))
        }
        ActionButton("حفظ عضو الكادر") {
            try {
                require(number.isNotBlank() && name.isNotBlank()) { "الرقم والاسم مطلوبان" }
                service.saveStaff(StaffMember(0, number, name, title, department, phone, email, true))
                number = ""; name = ""; title = ""; department = ""; phone = ""; email = ""
                refresh()
                NotificationManager.showSuccess("تم حفظ عضو الكادر")
            } catch (exception: Exception) {
                NotificationManager.showError(exception.message ?: "تعذر الحفظ")
            }
        }
    }

    SectionCard("حضور وانصراف الكادر", subtitle = attendanceDate) {
        TextEntry("التاريخ YYYY-MM-DD", attendanceDate, { attendanceDate = it }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        val statuses = listOf("PRESENT","ABSENT","LATE","LEAVE","EXCUSED")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            statuses.forEach { status ->
                FilterChip(selected = attendanceStatus == status, onClick = { attendanceStatus = status }, label = { Text(status) })
            }
        }
        TextEntry("ملاحظة", attendanceNote, { attendanceNote = it }, Modifier.fillMaxWidth())
        staff.forEach { member ->
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Text(member.fullName)
                ActionButton(member.staffNumber) {
                    try {
                        service.recordStaffAttendance(member.id, attendanceDate, attendanceStatus, attendanceNote)
                        NotificationManager.showSuccess("تم تسجيل دوام ${member.fullName}")
                    } catch (exception: Exception) {
                        NotificationManager.showError(exception.message ?: "تعذر التسجيل")
                    }
                }
            }
        }
    }

    SectionCard("قائمة الكادر (${staff.size})") {
        DataTableHeader(listOf("الرقم", "الاسم", "المسمى", "القسم", "الحالة"))
        staff.forEachIndexed { index, member ->
            DataLine(listOf(member.staffNumber, member.fullName, member.roleTitle, member.department, if (member.active) "نشط" else "غير نشط"), isEven = index % 2 == 1)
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

    SectionCard("تحديد الرسوم والقبض", subtitle = "إدارة الأقساط وإيصالات رسمية موثقة") {
        FormRow {
            StudentPicker(students, studentId) { studentId = it.id }
        }
        TextEntry("إجمالي الرسوم المستحق", due, { due = it }, Modifier.fillMaxWidth())
        ActionButton("حفظ الحساب") {
            try {
                val id = studentId ?: throw IllegalArgumentException("اختر طالباً")
                service.setFeeAccount(id, due.toDouble())
                NotificationManager.showSuccess("تم حفظ الرصيد")
            } catch (exception: Exception) {
                NotificationManager.showError(exception.message ?: "تعذر الحفظ")
            }
        }
        Spacer(Modifier.height(12.dp))
        TextEntry("مبلغ القبض", amount, { amount = it }, Modifier.fillMaxWidth())
        TextEntry("تاريخ الدفع", paymentDate, { paymentDate = it }, Modifier.fillMaxWidth())
        TextEntry("ملاحظة", note, { note = it }, Modifier.fillMaxWidth())
        ActionButton("إصدار إيصال قبض") {
            try {
                val id = studentId ?: throw IllegalArgumentException("اختر طالباً")
                val receipt = service.recordFeePayment(id, amount.toDouble(), paymentDate, note)
                amount = ""; note = ""
                NotificationManager.showSuccess("تم إصدار الإيصال: $receipt")
            } catch (exception: Exception) {
                NotificationManager.showError(exception.message ?: "تعذر إنشاء الإيصال")
            }
        }
    }

    val accounts = remember { runCatching { service.feeAccounts() }.getOrDefault(emptyList()) }
    val payments = remember { runCatching { service.feePayments() }.getOrDefault(emptyList()) }
    SectionCard("كشف الرسوم والمتبقيات (${accounts.size})") {
        DataTableHeader(listOf("الطالب", "المستحق", "المدفوع", "المتبقي"))
        accounts.forEachIndexed { index, account ->
            DataLine(listOf(account.studentName, account.totalDue.toString(), account.totalPaid.toString(), account.balance.toString()), isEven = index % 2 == 1)
        }
    }
    SectionCard("إيصالات القبض (${payments.size})") {
        DataTableHeader(listOf("رقم الإيصال", "الطالب", "المبلغ", "التاريخ"))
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

    SectionCard("تسجيل نشاط أو فعالية") {
        TextEntry("عنوان الفعالية", title, { title = it }, Modifier.fillMaxWidth())
        TextEntry("الفئة", category, { category = it }, Modifier.fillMaxWidth())
        TextEntry("التاريخ", date, { date = it }, Modifier.fillMaxWidth())
        TextEntry("المكان", location, { location = it }, Modifier.fillMaxWidth())
        TextEntry("الوصف", description, { description = it }, Modifier.fillMaxWidth())
        ActionButton("حفظ النشاط") {
            try {
                require(title.isNotBlank()) { "عنوان الفعالية مطلوب" }
                service.addActivity(title, category, date, location, description)
                title = ""; category = ""; location = ""; description = ""
                version++
                NotificationManager.showSuccess("تم حفظ النشاط")
            } catch (exception: Exception) {
                NotificationManager.showError(exception.message ?: "تعذر الحفظ")
            }
        }
    }

    SectionCard("الأنشطة المسجلة (${activities.size})") {
        DataTableHeader(listOf("التاريخ", "العنوان", "الفئة", "المكان"))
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

    SectionCard("سجل الحالة الصحية للطالب", subtitle = "معلومات سرية ومقيدة بالصلاحيات") {
        StudentPicker(students, studentId) { studentId = it.id }
        TextEntry("التاريخ", date, { date = it }, Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("VISIT","MEDICATION","INJURY","ALLERGY","CHRONIC").forEach {
                FilterChip(selected = type == it, onClick = { type = it }, label = { Text(it) })
            }
        }
        TextEntry("تفاصيل الحالة", details, { details = it }, Modifier.fillMaxWidth())
        TextEntry("العلاج أو الإجراء", treatment, { treatment = it }, Modifier.fillMaxWidth())
        ActionButton("حفظ السجل الصحي") {
            try {
                val id = studentId ?: throw IllegalArgumentException("اختر طالباً")
                service.addMedicalRecord(id, date, type, details, treatment)
                details = ""; treatment = ""; version++
                NotificationManager.showSuccess("تم حفظ السجل الصحي")
            } catch (exception: Exception) {
                NotificationManager.showError(exception.message ?: "تعذر الحفظ")
            }
        }
    }

    SectionCard("سجل العيادة (${records.size})") {
        DataTableHeader(listOf("التاريخ", "النوع", "التفاصيل", "العلاج"))
        records.forEachIndexed { index, record ->
            DataLine(listOf(record.date, record.recordType, record.details, record.treatment), isEven = index % 2 == 1)
        }
    }
}

@Composable
private fun LanguageTab(service: OperationsService) {
    var language by remember { mutableStateOf(runCatching { service.language() }.getOrDefault("ar")) }
    SectionCard("لغة واجهة النظام", subtitle = "العربية والإنجليزية والكردية") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("ar" to "العربية", "en" to "English", "ku" to "کوردی").forEach { (code, label) ->
                FilterChip(selected = language == code, onClick = { language = code }, label = { Text(label) })
            }
        }
        Spacer(Modifier.height(12.dp))
        ActionButton("حفظ اللغة") {
            try {
                service.setLanguage(language)
                NotificationManager.showSuccess("تم حفظ لغة النظام")
            } catch (exception: Exception) {
                NotificationManager.showError(exception.message ?: "تعذر الحفظ")
            }
        }
    }
}
