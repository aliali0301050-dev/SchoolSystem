package com.schoolsystem.app.features.dashboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Grade
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.schoolsystem.app.designsystem.components.ActionButton
import com.schoolsystem.app.designsystem.components.KpiStatCard
import com.schoolsystem.app.designsystem.components.PageHeader
import com.schoolsystem.app.designsystem.components.SectionCard
import com.schoolsystem.app.designsystem.components.StatusBadge
import com.schoolsystem.app.designsystem.components.StatusType
import com.schoolsystem.app.features.dashboard.data.DashboardRepository
import com.schoolsystem.app.features.dashboard.data.DashboardSnapshot
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DashboardScreen(onNavigate: (String) -> Unit = {}) {
    val repository = remember { DashboardRepository() }
    val today = remember { LocalDate.now().toString() }
    val scope = rememberCoroutineScope()

    var snapshot by remember { mutableStateOf<DashboardSnapshot?>(null) }
    var loading by remember { mutableStateOf(true) }

    fun refresh() {
        loading = true
        scope.launch {
            val loadedSnapshot = withContext(Dispatchers.IO) {
                runCatching { repository.snapshot(today) }.getOrNull()
            }
            snapshot = loadedSnapshot
            loading = false
        }
    }

    LaunchedEffect(today) {
        refresh()
    }

    val current = snapshot
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        PageHeader(
            title = com.schoolsystem.app.core.i18n.I18n.t("dashboard_title"),
            subtitle = com.schoolsystem.app.core.i18n.I18n.t("dashboard_subtitle"),
            action = {
                ActionButton(
                    label = com.schoolsystem.app.core.i18n.I18n.t("refresh_data"),
                    isSecondary = true,
                    enabled = !loading,
                    icon = Icons.Outlined.Refresh
                ) { refresh() }
            }
        )

        if (loading && current == null) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        val activeStudents = current?.metrics?.activeStudents ?: 0
        val droppedStudents = current?.droppedStudents ?: 0
        val atRiskStudents = current?.atRiskStudents ?: 0
        val recordedToday = current?.metrics?.recordedAttendance ?: 0
        val absencesToday = current?.metrics?.absences ?: 0
        val presentToday = maxOf(0, recordedToday - absencesToday)
        val attendanceRate = if (recordedToday > 0) (presentToday * 100 / recordedToday) else 0
        val feeDue = current?.totalFeeDue ?: 0.0
        val feePaid = current?.totalFeePaid ?: 0.0
        val feeBalance = maxOf(0.0, feeDue - feePaid)
        val feePercent = if (feeDue > 0.0) ((feePaid / feeDue) * 100).toInt().coerceIn(0, 100) else 0

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            KpiStatCard(
                label = com.schoolsystem.app.core.i18n.I18n.t("active_students"),
                value = "$activeStudents",
                badgeText = if (droppedStudents > 0) "$droppedStudents" else com.schoolsystem.app.core.i18n.I18n.t("status"),
                badgeType = if (droppedStudents > 0) StatusType.WARNING else StatusType.SUCCESS,
                accentColor = Color(0xFF2563EB),
                icon = Icons.Outlined.People,
                subtitle = com.schoolsystem.app.core.i18n.I18n.t("total_students")
            )
            KpiStatCard(
                label = com.schoolsystem.app.core.i18n.I18n.t("present_today"),
                value = if (recordedToday > 0) "$attendanceRate%" else "—",
                badgeText = when {
                    recordedToday == 0 -> ""
                    absencesToday > 0 -> "$absencesToday"
                    else -> com.schoolsystem.app.core.i18n.I18n.t("status")
                },
                badgeType = when {
                    recordedToday == 0 -> StatusType.INFO
                    absencesToday > 0 -> StatusType.WARNING
                    else -> StatusType.SUCCESS
                },
                accentColor = Color(0xFF0D9488),
                icon = Icons.Outlined.EventAvailable,
                subtitle = com.schoolsystem.app.core.i18n.I18n.t("attendance")
            )
            KpiStatCard(
                label = com.schoolsystem.app.core.i18n.I18n.t("active_staff"),
                value = "${current?.activeStaff ?: 0}",
                badgeText = com.schoolsystem.app.core.i18n.I18n.t("staff"),
                badgeType = StatusType.INFO,
                accentColor = Color(0xFF475569),
                icon = Icons.Outlined.Badge,
                subtitle = com.schoolsystem.app.core.i18n.I18n.t("staff")
            )
            KpiStatCard(
                label = com.schoolsystem.app.core.i18n.I18n.t("financial_collection"),
                value = if (feeDue > 0.0) "$feePercent%" else "0",
                badgeText = if (feeDue > 0.0) "${"%,.0f".format(feeBalance)}" else "",
                badgeType = if (feeBalance > 0.0) StatusType.WARNING else StatusType.SUCCESS,
                accentColor = Color(0xFF6D28D9),
                icon = Icons.Outlined.Payments,
                subtitle = com.schoolsystem.app.core.i18n.I18n.t("fees")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(modifier = Modifier.weight(1.25f)) {
                SectionCard(
                    title = com.schoolsystem.app.core.i18n.I18n.t("quick_shortcuts"),
                    subtitle = com.schoolsystem.app.core.i18n.I18n.t("quick_shortcuts_sub"),
                    icon = Icons.Outlined.FlashOn
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ActionButton(com.schoolsystem.app.core.i18n.I18n.t("manage_students"), icon = Icons.Outlined.People) { onNavigate("students") }
                        ActionButton(com.schoolsystem.app.core.i18n.I18n.t("record_attendance"), icon = Icons.Outlined.EventAvailable) { onNavigate("attendance") }
                        ActionButton(com.schoolsystem.app.core.i18n.I18n.t("record_grades"), icon = Icons.Outlined.Grade) { onNavigate("grades") }
                        ActionButton(com.schoolsystem.app.core.i18n.I18n.t("reports"), isSecondary = true, icon = Icons.Outlined.Assessment) { onNavigate("reports") }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                SectionCard(
                    title = com.schoolsystem.app.core.i18n.I18n.t("system_status_title"),
                    subtitle = com.schoolsystem.app.core.i18n.I18n.t("system_status_sub"),
                    icon = Icons.Outlined.Shield
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatusBadge(com.schoolsystem.app.core.i18n.I18n.t("system_running_ok"), StatusType.SUCCESS)
                        StatusBadge(com.schoolsystem.app.core.i18n.I18n.t("auto_save_secured"), StatusType.INFO)
                    }
                }
            }
        }
    }
}
