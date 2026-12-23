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
            title = "لوحة المؤشرات التنفيذية",
            subtitle = "قراءة فورية من قاعدة البيانات لمتابعة الطلاب، الحضور، الدرجات، والتحصيل المالي",
            action = {
                ActionButton(
                    label = "تحديث البيانات",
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
                label = "الطلاب النشطون",
                value = "$activeStudents",
                badgeText = if (droppedStudents > 0) "$droppedStudents متسرب" else "منتظم",
                badgeType = if (droppedStudents > 0) StatusType.WARNING else StatusType.SUCCESS,
                accentColor = Color(0xFF2563EB),
                icon = Icons.Outlined.People,
                subtitle = if (atRiskStudents > 0) "$atRiskStudents بحاجة متابعة غياب" else "إجمالي المقيدين حالياً"
            )
            KpiStatCard(
                label = "حضور اليوم",
                value = if (recordedToday > 0) "$attendanceRate%" else "غير مسجل",
                badgeText = when {
                    recordedToday == 0 -> ""
                    absencesToday > 0 -> "$absencesToday غياب"
                    else -> "انضباط تام"
                },
                badgeType = when {
                    recordedToday == 0 -> StatusType.INFO
                    absencesToday > 0 -> StatusType.WARNING
                    else -> StatusType.SUCCESS
                },
                accentColor = Color(0xFF0D9488),
                icon = Icons.Outlined.EventAvailable,
                subtitle = if (recordedToday > 0) "حاضر $presentToday من $recordedToday" else "لم يُسجل حضور لهذا اليوم"
            )
            KpiStatCard(
                label = "الكادر المدرسي",
                value = "${current?.activeStaff ?: 0}",
                badgeText = if ((current?.activeStaff ?: 0) == 0) "غير مضاف" else "نشط",
                badgeType = StatusType.INFO,
                accentColor = Color(0xFF475569),
                icon = Icons.Outlined.Badge,
                subtitle = "المعلمون والإداريون"
            )
            KpiStatCard(
                label = "التحصيل المالي",
                value = if (feeDue > 0.0) "$feePercent%" else "0 د.ع",
                badgeText = if (feeDue > 0.0) "متبقي ${"%,.0f".format(feeBalance)}" else "",
                badgeType = if (feeBalance > 0.0) StatusType.WARNING else StatusType.SUCCESS,
                accentColor = Color(0xFF6D28D9),
                icon = Icons.Outlined.Payments,
                subtitle = if (feeDue > 0.0) "مدفوع ${"%,.0f".format(feePaid)} د.ع" else "لا توجد أقساط مسجلة"
            )
        }



        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(modifier = Modifier.weight(1.25f)) {
                SectionCard(
                    title = "الاختصارات السريعة",
                    subtitle = "انتقال مباشر إلى العمليات اليومية الأكثر استخداماً",
                    icon = Icons.Outlined.FlashOn
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ActionButton("إدارة الطلاب", icon = Icons.Outlined.People) { onNavigate("students") }
                        ActionButton("تسجيل الحضور", icon = Icons.Outlined.EventAvailable) { onNavigate("attendance") }
                        ActionButton("رصد الدرجات", icon = Icons.Outlined.Grade) { onNavigate("grades") }
                        ActionButton("التقارير والنسخ", isSecondary = true, icon = Icons.Outlined.Assessment) { onNavigate("reports") }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                SectionCard(
                    title = "حالة النظام والحفظ",
                    subtitle = "بيانات المدرسة محفوظة ومؤمنة على هذا الجهاز",
                    icon = Icons.Outlined.Shield
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatusBadge("النظام يعمل بنجاح", StatusType.SUCCESS)
                        StatusBadge("حفظ تلقائي مؤمّن", StatusType.INFO)
                        if ((current?.atRiskStudents ?: 0) > 0) {
                            StatusBadge("${current?.atRiskStudents} حالة تسرب محتملة", StatusType.WARNING)
                        }
                    }
                    Text(
                        text = "جميع سجلات الطلاب والدرجات والمالية محفوظة بأمان، مع إمكانية استخراج النسخ الاحتياطي والتقارير في أي وقت.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }
    }
}
