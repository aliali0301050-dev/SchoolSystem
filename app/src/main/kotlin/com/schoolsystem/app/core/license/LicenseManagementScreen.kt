package com.schoolsystem.app.core.license

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.schoolsystem.app.core.audit.AuditLogger
import com.schoolsystem.app.designsystem.components.NotificationManager
import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.net.URI
import java.net.URLEncoder
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun LicenseManagementDialog(
    manager: LicenseManager?,
    status: LicenseStatus?,
    username: String,
    onStatusChanged: (LicenseStatus) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val accentGreen = Color(0xFF10B981)
    val accentAmber = Color(0xFFF59E0B)
    val accentRed = colors.error

    val fingerprint = remember(manager) {
        manager?.deviceFingerprint
            ?: runCatching { DeviceFingerprint.forThisMachine() }.getOrDefault("غير متاح")
    }

    var showKeyInput by remember(status) { mutableStateOf(status !is LicenseStatus.Active) }
    var showInstructions by remember { mutableStateOf(false) }
    var confirmEnd by remember { mutableStateOf(false) }
    var serialKey by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var copied by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    var lastCheckedAt by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(copied) {
        if (copied) {
            delay(2_000)
            copied = false
        }
    }

    fun copyFingerprint() {
        if (fingerprint == "غير متاح") return
        runCatching {
            Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(fingerprint), null)
            copied = true
            NotificationManager.showSuccess("تم نسخ كود الجهاز")
        }
    }

    fun pasteKey() {
        runCatching {
            val cb = Toolkit.getDefaultToolkit().systemClipboard
            if (cb.isDataFlavorAvailable(DataFlavor.stringFlavor)) {
                serialKey = (cb.getData(DataFlavor.stringFlavor) as String).trim()
                errorMessage = null
            }
        }
    }

    fun openWhatsApp() {
        if (fingerprint == "غير متاح") return
        try {
            val msg = URLEncoder.encode(
                "مرحباً، أريد الحصول على ترخيص برنامج SchoolSystem. بصمة جهازي:\n$fingerprint",
                "UTF-8"
            )
            val uri = URI("https://wa.me/9647813113197?text=$msg")
            if (Desktop.isDesktopSupported()) Desktop.getDesktop().browse(uri) else copyFingerprint()
        } catch (_: Exception) {
            copyFingerprint()
        }
    }

    fun refreshLicense() {
        val mgr = manager ?: return
        if (isRefreshing) return
        isRefreshing = true
        scope.launch {
            val refreshed = withContext(Dispatchers.IO) { mgr.validateStored() }
            val checkedTime = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))
            lastCheckedAt = checkedTime
            LicenseInfoHolder.status = refreshed
            onStatusChanged(refreshed)
            when (refreshed) {
                is LicenseStatus.Active -> {
                    errorMessage = null
                    val detail = if (refreshed.daysLeft == null) {
                        "صالحة مدى الحياة"
                    } else {
                        "صالحة حتى ${refreshed.payload.expiry} (${maxOf(0L, refreshed.daysLeft)} يوم متبقي)"
                    }
                    NotificationManager.showSuccess("تم إعادة التحقق من الرخصة: $detail")
                }
                is LicenseStatus.Trial -> {
                    errorMessage = null
                    NotificationManager.showInfo(
                        "تم التحقق من ملف الترخيص: فترة تجريبية (${refreshed.daysRemaining} يوم متبقي)"
                    )
                }
                is LicenseStatus.Rejected -> {
                    errorMessage = refreshed.reason
                    showKeyInput = true
                    NotificationManager.showError("فشل التحقق: ${refreshed.reason}")
                }
            }
            isRefreshing = false
        }
    }

    fun activateKey() {
        val mgr = manager ?: return
        val cleaned = serialKey.trim()
        if (cleaned.isBlank()) {
            errorMessage = "يرجى إدخال رمز الرخصة أولاً"
            return
        }
        when (val result = mgr.activate(cleaned)) {
            is LicenseStatus.Active -> {
                LicenseInfoHolder.status = result
                onStatusChanged(result)
                serialKey = ""
                errorMessage = null
                showKeyInput = false
                runCatching {
                    val exp = if (result.payload.isLifetime) "LIFETIME" else result.payload.expiry
                    AuditLogger.record(username, "LICENSE_ACTIVATE", "id=${result.payload.licenseId}, expiry=$exp")
                }
                NotificationManager.showSuccess("تم تفعيل الرخصة بنجاح")
            }
            is LicenseStatus.Rejected -> {
                errorMessage = result.reason
            }
            is LicenseStatus.Trial -> Unit
        }
    }

    fun deactivate() {
        val mgr = manager ?: return
        val prevId = (status as? LicenseStatus.Active)?.payload?.licenseId ?: "unknown"
        val updated = mgr.deactivate()
        LicenseInfoHolder.status = updated
        onStatusChanged(updated)
        errorMessage = null
        showKeyInput = true
        runCatching {
            AuditLogger.record(username, "LICENSE_DEACTIVATE", "previousId=$prevId")
        }
        val msg = when (updated) {
            is LicenseStatus.Trial -> "تم إنهاء الاشتراك. عاد البرنامج للفترة التجريبية (${updated.daysRemaining} يوم متبقي)."
            is LicenseStatus.Rejected -> "تم إنهاء الاشتراك وإزالة مفتاح الرخصة."
            is LicenseStatus.Active -> "تعذر إنهاء الاشتراك."
        }
        NotificationManager.showWarning(msg)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(min = 500.dp, max = 560.dp)
                .fillMaxWidth(0.92f),
            shape = RoundedCornerShape(14.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.7f)),
            tonalElevation = 6.dp,
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = com.schoolsystem.app.core.i18n.I18n.t("license_management"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = com.schoolsystem.app.core.i18n.I18n.t("close"),
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Body (minimal key-value layout matching reference)
                if (manager == null) {
                    Text(
                        text = "مدير الترخيص غير متاح في هذه الجلسة.",
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        // Row 1: License status
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = com.schoolsystem.app.core.i18n.I18n.t("license_status") + ":",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.width(120.dp)
                            )
                            val (statusText, statusColor) = when (status) {
                                is LicenseStatus.Active -> com.schoolsystem.app.core.i18n.I18n.t("active") to accentGreen
                                is LicenseStatus.Trial -> com.schoolsystem.app.core.i18n.I18n.t("trial") to accentAmber
                                is LicenseStatus.Rejected, null -> com.schoolsystem.app.core.i18n.I18n.t("inactive") to accentRed
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = statusColor
                            )
                        }

                        // Row 2: License code + inline actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = com.schoolsystem.app.core.i18n.I18n.t("license_key") + ":",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.width(120.dp).padding(top = 2.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    when (status) {
                                        is LicenseStatus.Active -> {
                                            SelectionContainer {
                                                Text(
                                                    text = status.payload.licenseId,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontFamily = FontFamily.Monospace,
                                                        textDirection = TextDirection.Ltr
                                                    ),
                                                    fontWeight = FontWeight.Bold,
                                                    color = colors.onSurface
                                                )
                                            }
                                            if (isRefreshing) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(14.dp),
                                                    strokeWidth = 2.dp,
                                                    color = accentGreen
                                                )
                                            } else {
                                                InlineActionLink(com.schoolsystem.app.core.i18n.I18n.t("refresh_license"), accentGreen) { refreshLicense() }
                                            }
                                            InlineActionLink(
                                                if (showKeyInput) com.schoolsystem.app.core.i18n.I18n.t("cancel") else com.schoolsystem.app.core.i18n.I18n.t("change_license"),
                                                accentGreen
                                            ) {
                                                showKeyInput = !showKeyInput
                                                errorMessage = null
                                            }
                                            InlineActionLink(com.schoolsystem.app.core.i18n.I18n.t("end_subscription"), accentRed) { confirmEnd = true }
                                        }
                                        else -> {
                                            Text(
                                                text = com.schoolsystem.app.core.i18n.I18n.t("no_active_license"),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colors.onSurfaceVariant
                                            )
                                            if (isRefreshing) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(14.dp),
                                                    strokeWidth = 2.dp,
                                                    color = accentGreen
                                                )
                                            } else {
                                                InlineActionLink(com.schoolsystem.app.core.i18n.I18n.t("refresh_license"), accentGreen) { refreshLicense() }
                                            }
                                        }
                                    }
                                }

                                val remainingText = when (status) {
                                    is LicenseStatus.Active -> {
                                        val left = status.daysLeft
                                        if (left == null) com.schoolsystem.app.core.i18n.I18n.t("lifetime_license")
                                        else com.schoolsystem.app.core.i18n.I18n.t("days_remaining_val", maxOf(0L, left))
                                    }
                                    is LicenseStatus.Trial -> com.schoolsystem.app.core.i18n.I18n.t("trial_period_parenthesis", status.daysRemaining)
                                    is LicenseStatus.Rejected -> status.reason
                                    null -> ""
                                }
                                if (remainingText.isNotBlank()) {
                                    Text(
                                        text = remainingText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (status is LicenseStatus.Rejected) accentRed else colors.onSurfaceVariant
                                    )
                                }
                                if (lastCheckedAt != null) {
                                    Text(
                                        text = com.schoolsystem.app.core.i18n.I18n.t("last_checked_at", lastCheckedAt!!),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant.copy(alpha = 0.75f)
                                    )
                                }

                                if (showKeyInput) {
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = serialKey,
                                            onValueChange = {
                                                serialKey = it
                                                if (errorMessage != null) errorMessage = null
                                            },
                                            placeholder = {
                                                Text(
                                                    "SCHL-XXXXX-...",
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            },
                                            singleLine = true,
                                            isError = errorMessage != null,
                                            textStyle = TextStyle(
                                                fontFamily = FontFamily.Monospace,
                                                textDirection = TextDirection.Ltr,
                                                color = colors.onSurface
                                            ),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1f),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = accentGreen,
                                                unfocusedBorderColor = colors.outlineVariant
                                            )
                                        )
                                        InlineActionLink(com.schoolsystem.app.core.i18n.I18n.t("paste"), colors.primary) { pasteKey() }
                                        Button(
                                            onClick = ::activateKey,
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = accentGreen,
                                                contentColor = Color.White
                                            ),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                                        ) {
                                            Text(com.schoolsystem.app.core.i18n.I18n.t("activate"), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (!errorMessage.isNullOrBlank()) {
                                        Text(
                                            text = errorMessage!!,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accentRed
                                        )
                                    }
                                }
                            }
                        }

                        // Row 3: Expiry date
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = com.schoolsystem.app.core.i18n.I18n.t("expiry_date") + ":",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.width(120.dp)
                            )
                            val expiryText = when (status) {
                                is LicenseStatus.Active -> if (status.payload.isLifetime) com.schoolsystem.app.core.i18n.I18n.t("lifetime") else status.payload.expiry
                                is LicenseStatus.Trial -> status.firstRunDate.plusDays(14).toString()
                                is LicenseStatus.Rejected, null -> com.schoolsystem.app.core.i18n.I18n.t("unspecified")
                            }
                            Text(
                                text = expiryText,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = if (expiryText.any { it.isDigit() }) FontFamily.Monospace else FontFamily.Default,
                                    textDirection = if (expiryText.any { it.isDigit() }) TextDirection.Ltr else TextDirection.Rtl
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface
                            )
                        }

                        // Row 4: Device Fingerprint + Copy + WhatsApp button
                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.4f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = com.schoolsystem.app.core.i18n.I18n.t("device_fingerprint") + ":",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.width(120.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SelectionContainer(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = fingerprint,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = FontFamily.Monospace,
                                                textDirection = TextDirection.Ltr
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onSurface
                                        )
                                    }
                                    InlineActionLink(if (copied) com.schoolsystem.app.core.i18n.I18n.t("copied") else com.schoolsystem.app.core.i18n.I18n.t("copy"), colors.primary) { copyFingerprint() }
                                }
                                Button(
                                    onClick = ::openWhatsApp,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF16A34A),
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(com.schoolsystem.app.core.i18n.I18n.t("whatsapp_contact"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Collapsible Instructions
                        if (showInstructions) {
                            Text(
                                text = com.schoolsystem.app.core.i18n.I18n.t("license_instructions"),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }

                // Footer
                Box(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .clickable { showInstructions = !showInstructions }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.HelpOutline,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (showInstructions) com.schoolsystem.app.core.i18n.I18n.t("hide_instructions") else com.schoolsystem.app.core.i18n.I18n.t("instructions"),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            textDecoration = TextDecoration.Underline
                        )
                    }

                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.surfaceContainerHigh,
                            contentColor = colors.onSurface
                        ),
                        contentPadding = PaddingValues(horizontal = 34.dp, vertical = 10.dp),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Text(com.schoolsystem.app.core.i18n.I18n.t("close"), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (confirmEnd) {
        AlertDialog(
            onDismissRequest = { confirmEnd = false },
            title = { Text(com.schoolsystem.app.core.i18n.I18n.t("end_subscription_title"), fontWeight = FontWeight.Bold) },
            text = { Text(com.schoolsystem.app.core.i18n.I18n.t("end_subscription_confirm")) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmEnd = false
                        deactivate()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accentRed)
                ) {
                    Text(com.schoolsystem.app.core.i18n.I18n.t("end_subscription"))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmEnd = false }) {
                    Text(com.schoolsystem.app.core.i18n.I18n.t("cancel"))
                }
            }
        )
    }
}

@Composable
private fun InlineActionLink(label: String, color: Color, onClick: () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = color,
        textDecoration = TextDecoration.Underline,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
    )
}
