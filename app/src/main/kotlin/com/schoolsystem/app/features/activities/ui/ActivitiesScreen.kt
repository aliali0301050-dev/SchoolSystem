package com.schoolsystem.app.features.activities.ui

import com.schoolsystem.app.core.i18n.I18n
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.schoolsystem.app.core.database.DatabaseManager
import com.schoolsystem.app.designsystem.components.*
import com.schoolsystem.app.domain.SchoolActivity
import com.schoolsystem.app.features.activities.data.ActivityRepository
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ActivitiesScreen() {
    val repository = remember { ActivityRepository() }
    val scope = rememberCoroutineScope()
    var version by remember { mutableStateOf(0) }
    var activities by remember { mutableStateOf<List<SchoolActivity>>(emptyList()) }

    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("رياضي") }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var location by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    LaunchedEffect(version) {
        activities = withContext(Dispatchers.IO) { repository.allActivities() }
    }

    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader(com.schoolsystem.app.core.i18n.I18n.t("activities_events"), com.schoolsystem.app.core.i18n.I18n.t("activities_subtitle"))

        SectionCard(com.schoolsystem.app.core.i18n.I18n.t("add_new_activity"), subtitle = com.schoolsystem.app.core.i18n.I18n.t("add_activity_sub"), icon = Icons.Outlined.Add) {
            FormRow {
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("activity_title"), title, { title = it }, Modifier.weight(1.4f))
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("category"), category, { category = it }, Modifier.weight(0.8f))
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("date_yyyymmdd"), date, { date = it }, Modifier.weight(0.9f))
            }
            FormRow {
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("location"), location, { location = it }, Modifier.weight(1f))
                TextEntry(com.schoolsystem.app.core.i18n.I18n.t("description"), description, { description = it }, Modifier.weight(1.6f))
            }
            ActionButton(com.schoolsystem.app.core.i18n.I18n.t("save_activity"), icon = Icons.Outlined.Add, enabled = title.isNotBlank()) {
                scope.launch {
                    runCatching {
                        withContext(Dispatchers.IO) {
                            DatabaseManager.transaction { conn ->
                                repository.addActivity(conn, title.trim(), category.trim().ifBlank { "عام" }, date.trim(), location.trim(), description.trim())
                            }
                        }
                    }.onSuccess {
                        title = ""
                        location = ""
                        description = ""
                        version++
                        NotificationManager.showSuccess(I18n.t("scr_activity_ok"))
                    }.onFailure {
                        NotificationManager.showError(it.message ?: I18n.t("scr_activity_fail"))
                    }
                }
            }
        }

        SectionCard("${com.schoolsystem.app.core.i18n.I18n.t("activities_list")} (${activities.size})", subtitle = com.schoolsystem.app.core.i18n.I18n.t("saved_records_db"), icon = Icons.Outlined.EmojiEvents) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(com.schoolsystem.app.core.i18n.I18n.t("title"), modifier = Modifier.weight(1.2f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(com.schoolsystem.app.core.i18n.I18n.t("category"), modifier = Modifier.weight(0.8f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(com.schoolsystem.app.core.i18n.I18n.t("date"), modifier = Modifier.weight(0.85f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(com.schoolsystem.app.core.i18n.I18n.t("location"), modifier = Modifier.weight(0.9f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(com.schoolsystem.app.core.i18n.I18n.t("description"), modifier = Modifier.weight(1.3f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(com.schoolsystem.app.core.i18n.I18n.t("status"), modifier = Modifier.weight(0.65f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
            }
            HorizontalDivider(color = colors.outlineVariant)
            if (activities.isEmpty()) {
                EmptyStateBox(com.schoolsystem.app.core.i18n.I18n.t("no_activities_recorded"), icon = Icons.Outlined.EmojiEvents)
            } else {
                activities.forEach { act ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(act.title, modifier = Modifier.weight(1.2f), fontWeight = FontWeight.Medium)
                        Text(act.category, modifier = Modifier.weight(0.8f), style = MaterialTheme.typography.bodySmall)
                        Text(act.date, modifier = Modifier.weight(0.85f), style = MaterialTheme.typography.bodySmall)
                        Text(act.location.ifBlank { "—" }, modifier = Modifier.weight(0.9f), style = MaterialTheme.typography.bodySmall)
                        Text(act.description.ifBlank { "—" }, modifier = Modifier.weight(1.3f), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        Row(modifier = Modifier.weight(0.65f)) {
                            StatusBadge(if (act.active) com.schoolsystem.app.core.i18n.I18n.t("active") else com.schoolsystem.app.core.i18n.I18n.t("ended"), if (act.active) StatusType.SUCCESS else StatusType.INFO)
                        }
                    }
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.4f))
                }
            }
        }
    }
}
