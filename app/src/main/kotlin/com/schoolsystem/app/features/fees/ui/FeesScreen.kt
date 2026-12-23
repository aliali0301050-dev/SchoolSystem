package com.schoolsystem.app.features.fees.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.schoolsystem.app.core.audit.AuditEvent
import com.schoolsystem.app.core.audit.AuditLogger
import com.schoolsystem.app.core.database.DatabaseManager
import com.schoolsystem.app.designsystem.components.ActionButton
import com.schoolsystem.app.designsystem.components.DataLine
import com.schoolsystem.app.designsystem.components.DataTableHeader
import com.schoolsystem.app.designsystem.components.EmptyStateBox
import com.schoolsystem.app.designsystem.components.FormRow
import com.schoolsystem.app.designsystem.components.KpiStatCard
import com.schoolsystem.app.designsystem.components.NotificationManager
import com.schoolsystem.app.designsystem.components.PageHeader
import com.schoolsystem.app.designsystem.components.SectionCard
import com.schoolsystem.app.designsystem.components.StatusBadge
import com.schoolsystem.app.designsystem.components.StatusType
import com.schoolsystem.app.designsystem.components.StudentPicker
import com.schoolsystem.app.designsystem.components.TextEntry
import com.schoolsystem.app.domain.FeeAccount
import com.schoolsystem.app.domain.FeePayment
import com.schoolsystem.app.domain.Student
import com.schoolsystem.app.domain.User
import com.schoolsystem.app.features.fees.data.FeeRepository
import com.schoolsystem.app.features.students.data.StudentRepository
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun FeesScreen(currentUser: User? = null) {
    val repository = remember { FeeRepository() }
    val studentRepository = remember { StudentRepository() }
    val scope = rememberCoroutineScope()

    var search by remember { mutableStateOf("") }
    var students by remember { mutableStateOf<List<Student>>(emptyList()) }
    var accounts by remember { mutableStateOf<List<FeeAccount>>(emptyList()) }
    var payments by remember { mutableStateOf<List<FeePayment>>(emptyList()) }

    var selectedStudentId by remember { mutableStateOf<Long?>(null) }
    var dueAmountText by remember { mutableStateOf("") }
    var payAmountText by remember { mutableStateOf("") }
    var receiptNumber by remember { mutableStateOf("REC-${UUID.randomUUID().toString().take(6).uppercase()}") }
    var paymentNote by remember { mutableStateOf("") }

    fun refresh() {
        scope.launch {
            val data = withContext(Dispatchers.IO) {
                val st = studentRepository.all(statusFilter = "ACTIVE", limit = 500)
                val acc = repository.accounts(search)
                val pay = repository.recentPayments(50)
                Triple(st, acc, pay)
            }
            students = data.first
            accounts = data.second
            payments = data.third
            if (selectedStudentId == null) {
                selectedStudentId = data.first.firstOrNull()?.id
            }
        }
    }

    LaunchedEffect(search) {
        refresh()
    }

    val totalDueSum = accounts.sumOf { it.totalDue }
    val totalPaidSum = accounts.sumOf { it.totalPaid }
    val totalBalanceSum = maxOf(0.0, totalDueSum - totalPaidSum)
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader(
            title = "إدارة الرسوم والأقساط الدراسية",
            subtitle = "تحديد الأقساط المستحقة، تسجيل المدفوعات، ومتابعة الإيصالات المالية"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            KpiStatCard(
                label = "إجمالي المستحقات",
                value = "${"%,.0f".format(totalDueSum)} د.ع",
                badgeText = "${accounts.size} حساب",
                badgeType = StatusType.INFO,
                accentColor = colors.primary,
                icon = Icons.Outlined.AccountBalanceWallet
            )
            KpiStatCard(
                label = "إجمالي المحصّل",
                value = "${"%,.0f".format(totalPaidSum)} د.ع",
                badgeText = if (totalDueSum > 0) "${((totalPaidSum / totalDueSum) * 100).toInt().coerceIn(0, 100)}%" else "0%",
                badgeType = StatusType.SUCCESS,
                accentColor = colors.secondary,
                icon = Icons.Outlined.Payments
            )
            KpiStatCard(
                label = "الرصيد المتبقي",
                value = "${"%,.0f".format(totalBalanceSum)} د.ع",
                badgeText = if (totalBalanceSum > 0) "مستحق التحصيل" else "مكتمل",
                badgeType = if (totalBalanceSum > 0) StatusType.WARNING else StatusType.SUCCESS,
                accentColor = Color(0xFFD97706),
                icon = Icons.Outlined.AttachMoney
            )
        }

        SectionCard(
            title = "تحديث القسط أو تسجيل دفعة مالية",
            subtitle = "اختر الطالب لتحديد قيمة القسط السنوي أو تسجيل وصل قبض جديد",
            icon = Icons.Outlined.Payments
        ) {
            FormRow {
                StudentPicker(students, selectedStudentId) { selectedStudentId = it.id }
                TextEntry(
                    label = "القسط المستحق (د.ع)",
                    value = dueAmountText,
                    onValueChange = { dueAmountText = it },
                    placeholder = "مثال: 500000",
                    modifier = Modifier.weight(1f)
                )
                ActionButton("حفظ القسط", icon = Icons.Outlined.Save) {
                    val sid = selectedStudentId
                    val due = dueAmountText.toDoubleOrNull()
                    if (sid == null || due == null || due < 0.0) {
                        NotificationManager.showError("يرجى اختيار طالب وإدخال مبلغ صحيح")
                        return@ActionButton
                    }
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) {
                                DatabaseManager.transaction { conn ->
                                    repository.setTuitionDue(conn, sid, due)
                                    AuditLogger.append(
                                        conn,
                                        listOf(
                                            AuditEvent(
                                                currentUser?.username ?: "system",
                                                "FEE_DUE_SET",
                                                "studentId=$sid; totalDue=$due"
                                            )
                                        )
                                    )
                                }
                            }
                            dueAmountText = ""
                            refresh()
                            NotificationManager.showSuccess("تم تحديث القسط المستحق بنجاح")
                        } catch (e: Exception) {
                            NotificationManager.showError(e.message ?: "تعذر حفظ القسط")
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))

            FormRow {
                TextEntry(
                    label = "مبلغ الدفعة (د.ع)",
                    value = payAmountText,
                    onValueChange = { payAmountText = it },
                    placeholder = "مثال: 150000",
                    modifier = Modifier.weight(1f)
                )
                TextEntry(
                    label = "رقم الوصل",
                    value = receiptNumber,
                    onValueChange = { receiptNumber = it },
                    modifier = Modifier.weight(1f)
                )
                TextEntry(
                    label = "ملاحظة (اختياري)",
                    value = paymentNote,
                    onValueChange = { paymentNote = it },
                    placeholder = "القسط الأول...",
                    modifier = Modifier.weight(1.2f)
                )
                ActionButton("تسجيل دفعة", icon = Icons.Outlined.ReceiptLong) {
                    val sid = selectedStudentId
                    val amt = payAmountText.toDoubleOrNull()
                    if (sid == null || amt == null || amt <= 0.0 || receiptNumber.isBlank()) {
                        NotificationManager.showError("أدخل مبلغاً موجباً ورقم وصل صحيحاً")
                        return@ActionButton
                    }
                    val rec = receiptNumber.trim()
                    val note = paymentNote.trim()
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) {
                                DatabaseManager.transaction { conn ->
                                    repository.recordPayment(
                                        conn,
                                        sid,
                                        amt,
                                        rec,
                                        note,
                                        currentUser?.username ?: "system"
                                    )
                                    AuditLogger.append(
                                        conn,
                                        listOf(
                                            AuditEvent(
                                                currentUser?.username ?: "system",
                                                "FEE_PAYMENT",
                                                "studentId=$sid; amount=$amt; receipt=$rec"
                                            )
                                        )
                                    )
                                }
                            }
                            payAmountText = ""
                            paymentNote = ""
                            receiptNumber = "REC-${UUID.randomUUID().toString().take(6).uppercase()}"
                            refresh()
                            NotificationManager.showSuccess("تم تسجيل الدفعة المالية بنجاح")
                        } catch (e: Exception) {
                            NotificationManager.showError(e.message ?: "تعذر تسجيل الدفعة (ربما رقم الوصل مكرر)")
                        }
                    }
                }
            }
        }

        SectionCard(
            title = "حسابات الطلاب المالية (${accounts.size})",
            subtitle = "ملخص المستحقات والمدفوعات والأرصدة المتبقية",
            icon = Icons.Outlined.AccountBalanceWallet
        ) {
            TextEntry(
                label = "بحث بالاسم أو الرقم المدرسي",
                value = search,
                onValueChange = { search = it },
                placeholder = "اكتب اسم الطالب أو رقمه...",
                modifier = Modifier.fillMaxWidth()
            )
            DataTableHeader(listOf("اسم الطالب", "إجمالي المستحق", "المدفوع", "المتبقي", "الحالة"))
            if (accounts.isEmpty()) {
                EmptyStateBox("لا توجد حسابات مالية مطابقة", icon = Icons.Outlined.AccountBalanceWallet)
            } else {
                accounts.forEach { acc ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(acc.studentName, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                        Text("${"%,.0f".format(acc.totalDue)} د.ع", modifier = Modifier.weight(1f))
                        Text("${"%,.0f".format(acc.totalPaid)} د.ع", modifier = Modifier.weight(1f))
                        Text("${"%,.0f".format(acc.balance)} د.ع", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.weight(1f)) {
                            val (statusText, statusType) = when {
                                acc.totalDue <= 0.0 && acc.totalPaid <= 0.0 -> "غير محدد" to StatusType.INFO
                                acc.balance <= 0.0 -> "مسدد بالكامل" to StatusType.SUCCESS
                                else -> "متبقي" to StatusType.WARNING
                            }
                            StatusBadge(statusText, statusType)
                        }
                    }
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.4f))
                }
            }
        }

        SectionCard(
            title = "سجل الإيصالات والمدفوعات الأخيرة (${payments.size})",
            subtitle = "أحدث عمليات القبض الموثقة في النظام",
            icon = Icons.Outlined.ReceiptLong
        ) {
            DataTableHeader(listOf("رقم الوصل", "الطالب", "المبلغ", "التاريخ", "بواسطة", "ملاحظة"))
            if (payments.isEmpty()) {
                EmptyStateBox(
                    title = "لا توجد مدفوعات مسجلة بعد",
                    subtitle = "ستظهر إيصالات الدفع هنا فور تسجيل أول دفعة مالية",
                    icon = Icons.Outlined.ReceiptLong
                )
            } else {
                payments.forEachIndexed { idx, p ->
                    DataLine(
                        values = listOf(
                            p.receiptNumber,
                            p.studentName,
                            "${"%,.0f".format(p.amount)} د.ع",
                            p.paymentDate,
                            p.recordedBy.ifBlank { "—" },
                            p.note.ifBlank { "—" }
                        ),
                        isEven = idx % 2 == 1
                    )
                }
            }
        }
    }
}
