package com.schoolsystem.app.features.fees.ui

import com.schoolsystem.app.core.i18n.I18n
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.schoolsystem.app.core.config.AppConfig
import com.schoolsystem.app.core.database.DatabaseManager
import com.schoolsystem.app.designsystem.components.ExportActionManager
import com.schoolsystem.app.core.reports.PdfReportService
import com.schoolsystem.app.core.reports.ReceiptData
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
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlinx.coroutines.CancellationException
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
    var showPrintReceiptDialog by remember { mutableStateOf(false) }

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

    fun exportReceiptPdf(receipt: ReceiptData) {
        scope.launch {
            try {
                val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
                val target = AppConfig.exportDirectory.resolve("receipt-$stamp.pdf")
                withContext(Dispatchers.IO) {
                    PdfReportService.exportReceipt(receipt, target)
                }
                NotificationManager.showSuccess("تم تصدير وطباعة الوصل: $target")
                ExportActionManager.notifyExported(path = target, title = "إيصال قبض مالية")
                showPrintReceiptDialog = false
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: Exception) {
                NotificationManager.showError(exception.message ?: "تعذر تصدير الوصل")
            }
        }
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
            title = com.schoolsystem.app.core.i18n.I18n.t("fees_management"),
            subtitle = com.schoolsystem.app.core.i18n.I18n.t("fees_subtitle")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            KpiStatCard(
                label = com.schoolsystem.app.core.i18n.I18n.t("total_dues"),
                value = "${"%,.0f".format(totalDueSum)} ${I18n.t("feesui_currency")}",
                badgeText = com.schoolsystem.app.core.i18n.I18n.t("account_count", accounts.size),
                badgeType = StatusType.INFO,
                accentColor = colors.primary,
                icon = Icons.Outlined.AccountBalanceWallet
            )
            KpiStatCard(
                label = com.schoolsystem.app.core.i18n.I18n.t("total_collected"),
                value = "${"%,.0f".format(totalPaidSum)} ${I18n.t("feesui_currency")}",
                badgeText = if (totalDueSum > 0) "${((totalPaidSum / totalDueSum) * 100).toInt().coerceIn(0, 100)}%" else "0%",
                badgeType = StatusType.SUCCESS,
                accentColor = colors.secondary,
                icon = Icons.Outlined.Payments
            )
            KpiStatCard(
                label = com.schoolsystem.app.core.i18n.I18n.t("remaining_balance"),
                value = "${"%,.0f".format(totalBalanceSum)} ${I18n.t("feesui_currency")}",
                badgeText = if (totalBalanceSum > 0) com.schoolsystem.app.core.i18n.I18n.t("pending_collection") else com.schoolsystem.app.core.i18n.I18n.t("completed"),
                badgeType = if (totalBalanceSum > 0) StatusType.WARNING else StatusType.SUCCESS,
                accentColor = Color(0xFFD97706),
                icon = Icons.Outlined.AttachMoney
            )
        }

        SectionCard(
            title = com.schoolsystem.app.core.i18n.I18n.t("update_tuition_or_payment"),
            subtitle = com.schoolsystem.app.core.i18n.I18n.t("update_tuition_sub"),
            icon = Icons.Outlined.Payments
        ) {
            FormRow {
                StudentPicker(students, selectedStudentId) { selectedStudentId = it.id }
                TextEntry(
                    label = com.schoolsystem.app.core.i18n.I18n.t("tuition_due_iqd"),
                    value = dueAmountText,
                    onValueChange = { dueAmountText = it },
                    placeholder = I18n.t("feesui_example_due"),
                    modifier = Modifier.weight(1f)
                )
                ActionButton(com.schoolsystem.app.core.i18n.I18n.t("save_tuition"), icon = Icons.Outlined.Save) {
                    val sid = selectedStudentId
                    val due = dueAmountText.toDoubleOrNull()
                    if (sid == null || due == null || due < 0.0) {
                        NotificationManager.showError(I18n.t("feesui_select_student_amount"))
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
                            NotificationManager.showSuccess(I18n.t("feesui_due_saved"))
                        } catch (e: Exception) {
                            NotificationManager.showError(e.message ?: I18n.t("feesui_due_failed"))
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))

            FormRow {
                TextEntry(
                    label = com.schoolsystem.app.core.i18n.I18n.t("payment_amount"),
                    value = payAmountText,
                    onValueChange = { payAmountText = it },
                    placeholder = I18n.t("feesui_example_payment"),
                    modifier = Modifier.weight(1f)
                )
                TextEntry(
                    label = com.schoolsystem.app.core.i18n.I18n.t("receipt_number"),
                    value = receiptNumber,
                    onValueChange = { receiptNumber = it },
                    modifier = Modifier.weight(1f)
                )
                TextEntry(
                    label = com.schoolsystem.app.core.i18n.I18n.t("payment_note"),
                    value = paymentNote,
                    onValueChange = { paymentNote = it },
                    placeholder = I18n.t("feesui_note_hint"),
                    modifier = Modifier.weight(1.2f)
                )
                ActionButton(com.schoolsystem.app.core.i18n.I18n.t("record_payment"), icon = Icons.Outlined.ReceiptLong) {
                    val sid = selectedStudentId
                    val amt = payAmountText.toDoubleOrNull()
                    if (sid == null || amt == null || amt <= 0.0 || receiptNumber.isBlank()) {
                        NotificationManager.showError(I18n.t("feesui_invalid_payment"))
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
                            NotificationManager.showSuccess(I18n.t("feesui_payment_saved"))
                        } catch (e: Exception) {
                            NotificationManager.showError(e.message ?: I18n.t("feesui_payment_failed"))
                        }
                    }
                }
            }
        }

        SectionCard(
            title = "${com.schoolsystem.app.core.i18n.I18n.t("student_financial_accounts")} (${accounts.size})",
            subtitle = com.schoolsystem.app.core.i18n.I18n.t("student_financial_sub"),
            icon = Icons.Outlined.AccountBalanceWallet
        ) {
            TextEntry(
                label = com.schoolsystem.app.core.i18n.I18n.t("search_students"),
                value = search,
                onValueChange = { search = it },
                placeholder = I18n.t("feesui_search_hint"),
                modifier = Modifier.fillMaxWidth()
            )
            DataTableHeader(listOf(
                com.schoolsystem.app.core.i18n.I18n.t("student_name_col"),
                com.schoolsystem.app.core.i18n.I18n.t("total_due_col"),
                com.schoolsystem.app.core.i18n.I18n.t("paid_col"),
                com.schoolsystem.app.core.i18n.I18n.t("remaining_col"),
                com.schoolsystem.app.core.i18n.I18n.t("status_col")
            ))
            if (accounts.isEmpty()) {
                EmptyStateBox(com.schoolsystem.app.core.i18n.I18n.t("no_financial_accounts"), icon = Icons.Outlined.AccountBalanceWallet)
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
                        Text("${"%,.0f".format(acc.totalDue)} ${I18n.t("feesui_currency")}", modifier = Modifier.weight(1f))
                        Text("${"%,.0f".format(acc.totalPaid)} ${I18n.t("feesui_currency")}", modifier = Modifier.weight(1f))
                        Text("${"%,.0f".format(acc.balance)} ${I18n.t("feesui_currency")}", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.weight(1f)) {
                            val (statusText, statusType) = when {
                                acc.totalDue <= 0.0 && acc.totalPaid <= 0.0 -> com.schoolsystem.app.core.i18n.I18n.t("unspecified") to StatusType.INFO
                                acc.balance <= 0.0 -> com.schoolsystem.app.core.i18n.I18n.t("fully_paid") to StatusType.SUCCESS
                                else -> com.schoolsystem.app.core.i18n.I18n.t("remaining") to StatusType.WARNING
                            }
                            StatusBadge(statusText, statusType)
                        }
                    }
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.4f))
                }
            }
        }

        SectionCard(
            title = "${com.schoolsystem.app.core.i18n.I18n.t("recent_receipts_registry")} (${payments.size})",
            subtitle = com.schoolsystem.app.core.i18n.I18n.t("recent_receipts_sub"),
            icon = Icons.Outlined.ReceiptLong,
            trailingContent = {
                ActionButton(
                    label = "طباعة / تخصيص وصل",
                    icon = Icons.Outlined.Print,
                    isSecondary = true
                ) {
                    showPrintReceiptDialog = true
                }
            }
        ) {
            DataTableHeader(listOf(
                com.schoolsystem.app.core.i18n.I18n.t("receipt_no_col"),
                com.schoolsystem.app.core.i18n.I18n.t("student_name_col"),
                com.schoolsystem.app.core.i18n.I18n.t("amount_col"),
                com.schoolsystem.app.core.i18n.I18n.t("date_col"),
                com.schoolsystem.app.core.i18n.I18n.t("by_col"),
                com.schoolsystem.app.core.i18n.I18n.t("note_col")
            ))
            if (payments.isEmpty()) {
                EmptyStateBox(
                    title = com.schoolsystem.app.core.i18n.I18n.t("no_payments_recorded"),
                    subtitle = com.schoolsystem.app.core.i18n.I18n.t("no_payments_sub"),
                    icon = Icons.Outlined.ReceiptLong
                )
            } else {
                payments.forEachIndexed { idx, p ->
                    DataLine(
                        values = listOf(
                            p.receiptNumber,
                            p.studentName,
                            "${"%,.0f".format(p.amount)} ${I18n.t("feesui_currency")}",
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

    if (showPrintReceiptDialog) {
        ReceiptPrintDialog(
            payments = payments,
            onDismiss = { showPrintReceiptDialog = false },
            onPrint = { receipt -> exportReceiptPdf(receipt) }
        )
    }
}

@Composable
private fun ReceiptPrintDialog(
    payments: List<FeePayment>,
    onDismiss: () -> Unit,
    onPrint: (ReceiptData) -> Unit
) {
    var customReceiptNo by remember { mutableStateOf("REC-${UUID.randomUUID().toString().take(6).uppercase()}") }
    var customStudentName by remember { mutableStateOf("") }
    var customAmountText by remember { mutableStateOf("") }
    var customNote by remember { mutableStateOf("") }
    var customBy by remember { mutableStateOf("الإدارة") }
    val colors = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("طباعة وتخصيص إيصال قبض", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.widthIn(min = 420.dp)) {
                Text("قم بتعبئة أو تعديل حقول الوصل للطباعة (فارغ أو مخصص):", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                TextEntry("رقم الوصل", customReceiptNo, { customReceiptNo = it }, Modifier.fillMaxWidth())
                TextEntry("اسم الطالب / المستفيد", customStudentName, { customStudentName = it }, Modifier.fillMaxWidth())
                TextEntry("المبلغ (د.ع)", customAmountText, { customAmountText = it }, Modifier.fillMaxWidth())
                TextEntry("البيان / الملاحظة", customNote, { customNote = it }, Modifier.fillMaxWidth())
                TextEntry("الموظف المُستلم", customBy, { customBy = it }, Modifier.fillMaxWidth())

                if (payments.isNotEmpty()) {
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))
                    Text("أو اختر من الإيصالات المسجلة مسبقاً:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        payments.take(15).forEach { p ->
                            AssistChip(
                                onClick = {
                                    customReceiptNo = p.receiptNumber
                                    customStudentName = p.studentName
                                    customAmountText = p.amount.toString()
                                    customNote = p.note
                                    customBy = p.recordedBy
                                },
                                label = { Text("${p.receiptNumber} (${p.studentName})") }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = customAmountText.toDoubleOrNull() ?: 0.0
                    onPrint(
                        ReceiptData(
                            receiptNumber = customReceiptNo.trim().ifBlank { "REC-000000" },
                            studentName = customStudentName.trim().ifBlank { "طالب غير محدد" },
                            amount = amt,
                            date = LocalDate.now().toString(),
                            note = customNote.trim(),
                            recordedBy = customBy.trim()
                        )
                    )
                }
            ) {
                Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("طباعة الوصل PDF")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}
