package com.schoolsystem.app.navigation

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.ViewSidebar
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.schoolsystem.app.core.audit.AuditLogger
import com.schoolsystem.app.core.config.SchoolProfile
import com.schoolsystem.app.core.config.SchoolProfileStore
import com.schoolsystem.app.core.i18n.I18n
import com.schoolsystem.app.core.i18n.Language
import com.schoolsystem.app.designsystem.components.AppLogo
import com.schoolsystem.app.designsystem.components.ExportActionDialogHost
import com.schoolsystem.app.designsystem.components.NotificationManager
import com.schoolsystem.app.designsystem.components.StatusBadge
import com.schoolsystem.app.designsystem.components.StatusType
import com.schoolsystem.app.designsystem.components.ToastNotificationHost
import com.schoolsystem.app.designsystem.theme.SchoolSystemTheme
import com.schoolsystem.app.designsystem.theme.isSystemInDarkTheme
import com.schoolsystem.app.di.AppContainer
import com.schoolsystem.app.domain.Student
import com.schoolsystem.app.domain.User
import com.schoolsystem.app.features.activities.ui.ActivitiesScreen
import com.schoolsystem.app.features.attendance.ui.AttendanceScreen
import com.schoolsystem.app.features.auth.ui.ChangePasswordScreen
import com.schoolsystem.app.features.auth.ui.LoginScreen
import com.schoolsystem.app.features.auth.ui.SchoolSetupScreen
import com.schoolsystem.app.features.behavior.ui.DropoutBehaviorScreen
import com.schoolsystem.app.features.dashboard.ui.DashboardScreen
import com.schoolsystem.app.features.exams.ui.ExamsScreen
import com.schoolsystem.app.features.fees.ui.FeesScreen
import com.schoolsystem.app.features.grades.ui.GradesScreen
import com.schoolsystem.app.features.medical.ui.MedicalScreen
import com.schoolsystem.app.features.notifications.ui.ParentNotificationsScreen
import com.schoolsystem.app.features.operations.ui.OperationsScreen
import com.schoolsystem.app.features.questionbank.ui.QuestionBankScreen
import com.schoolsystem.app.features.reports.ui.ReportsBackupScreen
import com.schoolsystem.app.features.schedule.ui.LessonsScheduleScreen
import com.schoolsystem.app.features.staff.ui.StaffScreen
import com.schoolsystem.app.features.students.data.StudentRepository
import com.schoolsystem.app.features.students.ui.StudentsScreen
import com.schoolsystem.app.features.users.ui.UsersAuditScreen
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class NavPage(
    val key: String,
    val titleKey: String,
    val sectionKey: String,
    val icon: ImageVector,
    val isCore: Boolean = true
) {
    val title: String get() = I18n.t(titleKey)
    val section: String get() = I18n.t(sectionKey)
}

private val navigation = listOf(
    NavPage("dashboard", "dashboard", "main_section", Icons.Outlined.Dashboard, isCore = true),
    NavPage("students", "students", "main_section", Icons.Outlined.People, isCore = true),
    NavPage("attendance", "attendance", "main_section", Icons.Outlined.EventAvailable, isCore = true),
    NavPage("grades", "grades", "main_section", Icons.Outlined.Grade, isCore = true),
    NavPage("questions", "question_bank", "main_section", Icons.Outlined.Quiz, isCore = true),
    NavPage("schedule", "schedule", "main_section", Icons.Outlined.MenuBook, isCore = true),
    NavPage("fees", "fees", "main_section", Icons.Outlined.Payments, isCore = true),
    NavPage("reports", "reports", "main_section", Icons.Outlined.Assessment, isCore = true),
    NavPage("notifications", "notifications", "extra_section", Icons.AutoMirrored.Outlined.Chat, isCore = false),
    NavPage("behavior", "behavior", "extra_section", Icons.Outlined.WarningAmber, isCore = false),
    NavPage("medical", "medical", "extra_section", Icons.Outlined.LocalHospital, isCore = false),
    NavPage("activities", "activities", "extra_section", Icons.Outlined.EmojiEvents, isCore = false),
    NavPage("exams", "exams", "extra_section", Icons.Outlined.EventNote, isCore = false),
    NavPage("staff", "staff", "extra_section", Icons.Outlined.Badge, isCore = false),
    NavPage("operations", "operations", "extra_section", Icons.Outlined.BusinessCenter, isCore = false),
    NavPage("users", "users_audit", "extra_section", Icons.Outlined.AdminPanelSettings, isCore = false),
    NavPage("license", "license", "main_section", Icons.Outlined.VpnKey, isCore = true)
)

private val stages: List<Pair<String, String>> get() = listOf("ALL" to I18n.t("shell_stage_all"), "PRIMARY" to I18n.t("shell_stage_primary"), "SECONDARY" to I18n.t("shell_stage_secondary"))

private fun roleDisplayName(role: String): String = when (role) {
    "ADMIN" -> I18n.t("role_admin")
    "EXAM_COMMITTEE" -> I18n.t("role_exam_committee")
    "TEACHER" -> I18n.t("role_teacher")
    "COUNSELOR" -> I18n.t("role_counselor")
    else -> role
}

@Composable
fun AppShell(
    container: AppContainer = remember { AppContainer() }
) {
    val activeLang = I18n.currentLanguage
    var user by remember { mutableStateOf<User?>(null) }
    var loginError by remember { mutableStateOf<String?>(null) }
    var isLoggingIn by remember { mutableStateOf(false) }
    var selectedPage by remember { mutableStateOf("dashboard") }
    var isDarkMode by remember { mutableStateOf(isSystemInDarkTheme()) }
    var activeStage by remember { mutableStateOf("ALL") }
    var schoolProfile by remember { mutableStateOf(runCatching { SchoolProfileStore.load() }.getOrNull()) }
    var editingSchoolProfile by remember { mutableStateOf(false) }
    var licenseStatus by remember { mutableStateOf(com.schoolsystem.app.core.license.LicenseInfoHolder.status) }
    var showLicenseDialog by remember { mutableStateOf(false) }
    var showLicenseManager by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<com.schoolsystem.app.core.update.UpdateResult?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun checkUpdates() {
        if (isCheckingUpdate) return
        isCheckingUpdate = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                com.schoolsystem.app.core.update.UpdateChecker.checkForUpdates()
            }
            updateResult = result
            isCheckingUpdate = false
        }
    }

    fun login(username: String, password: String) {
        if (isLoggingIn) return
        isLoggingIn = true
        loginError = null
        scope.launch {
            try {
                val authenticated = withContext(Dispatchers.Default) {
                    container.authService.authenticate(username, password)
                }
                if (authenticated == null) {
                    loginError = I18n.t("shell_login_invalid")
                } else {
                    AuditLogger.record(authenticated.username, "LOGIN")
                    user = authenticated
                    NotificationManager.showSuccess(I18n.t("shell_welcome", authenticated.fullName))
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: Exception) {
                loginError = exception.message ?: I18n.t("shell_login_failed")
            } finally {
                isLoggingIn = false
            }
        }
    }

    fun logout(current: User) {
        try {
            AuditLogger.record(current.username, "LOGOUT")
        } catch (exception: Exception) {
            loginError = exception.message
        }
        user = null
        selectedPage = "dashboard"
        activeStage = "ALL"
    }

    if (showLanguageDialog) {
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text(I18n.t("select_language"), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Language.entries.forEach { lang ->
                        val selected = lang == I18n.currentLanguage
                        Surface(
                            onClick = {
                                I18n.setLanguage(lang)
                                showLanguageDialog = false
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(lang.displayName, fontWeight = FontWeight.Bold)
                                if (selected) {
                                    Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguageDialog = false }) {
                    Text(I18n.t("cancel"))
                }
            }
        )
    }

    SchoolSystemTheme(isDarkMode = isDarkMode) {
        CompositionLocalProvider(LocalLayoutDirection provides I18n.layoutDirection) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                Column(Modifier.fillMaxSize()) {
                    val currentLicense = licenseStatus
                    if (currentLicense is com.schoolsystem.app.core.license.LicenseStatus.Trial) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.HourglassEmpty,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = I18n.tPlural("trial_period_banner", currentLicense.daysRemaining),
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                Button(
                                    onClick = { showLicenseDialog = true },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Outlined.VpnKey, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(I18n.t("activate_full_version"))
                                }
                            }
                        }
                    } else if (currentLicense is com.schoolsystem.app.core.license.LicenseStatus.Rejected) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = currentLicense.reason,
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                Button(
                                    onClick = {
                                        if (user?.role == "ADMIN") {
                                            showLicenseManager = true
                                        } else {
                                            showLicenseDialog = true
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Outlined.VpnKey, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(I18n.t("shell_enter_key"))
                                }
                            }
                        }
                    }

                    Box(Modifier.fillMaxSize().weight(1f)) {
                        val currentUser = user
                        if (currentUser == null) {
                            LoginScreen(
                                error = loginError,
                                onLogin = ::login,
                                onRegister = { username, password, fullName, role ->
                                    runCatching {
                                        container.authService.register(username, password, fullName, role)
                                    }
                                },
                                onResetPassword = { username, newPassword ->
                                    runCatching {
                                        container.authService.resetPassword(username, newPassword)
                                    }
                                },
                                isLoading = isLoggingIn
                            )
                        } else if (currentUser.mustChangePassword) {
                            ChangePasswordScreen(
                                authService = container.authService,
                                username = currentUser.username,
                                onDone = {
                                    user = null
                                    NotificationManager.showSuccess(I18n.t("shell_password_changed"))
                                },
                                onCancel = { logout(currentUser) }
                            )
                        } else if (schoolProfile == null || editingSchoolProfile) {
                            SchoolSetupScreen(
                                initialProfile = schoolProfile,
                                canCancel = schoolProfile != null,
                                onSaved = { saved ->
                                    runCatching {
                                        SchoolProfileStore.save(saved)
                                    }.onSuccess {
                                        schoolProfile = saved
                                        activeStage = saved.stage.dbStage
                                        editingSchoolProfile = false
                                        NotificationManager.showSuccess(I18n.t("shell_school_saved", saved.name, saved.stage.label))
                                    }.onFailure {
                                        NotificationManager.showError(it.message ?: I18n.t("shell_school_save_failed"))
                                    }
                                },
                                onCancel = { editingSchoolProfile = false }
                            )
                        } else {
                            val activeProfile = schoolProfile!!
                            val schoolService = remember(currentUser) { container.createSchoolService(currentUser) }
                            val pages = remember(currentUser) {
                                navigation.filter {
                                    (it.key == "users" && currentUser.role == "ADMIN") ||
                                        (it.key == "license") ||
                                        schoolService.canAccessPage(it.key)
                                }
                            }
                            val currentPage = if (pages.any { it.key == selectedPage }) selectedPage else "dashboard"
                            val currentNav = pages.firstOrNull { it.key == currentPage }
                            var confirmLogout by remember { mutableStateOf(false) }

                            BoxWithConstraints(Modifier.fillMaxSize()) {
                                val narrow = maxWidth < 1040.dp
                                var expanded by remember(narrow) { mutableStateOf(!narrow) }

                                Row(Modifier.fillMaxSize()) {
                                    Sidebar(
                                        pages = pages,
                                        selected = currentPage,
                                        expanded = expanded,
                                        user = currentUser,
                                        schoolProfile = activeProfile,
                                        onSelect = {
                                            if (it == "license") {
                                                showLicenseManager = true
                                            } else {
                                                selectedPage = it
                                            }
                                        },
                                        onEditSchool = { editingSchoolProfile = true },
                                        onLogout = { confirmLogout = true }
                                    )
                                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Column(Modifier.weight(1f).fillMaxHeight()) {
                                        TopBar(
                                            title = currentNav?.title ?: I18n.t("dashboard"),
                                            section = currentNav?.section ?: I18n.t("overview"),
                                            user = currentUser,
                                            isDarkMode = isDarkMode,
                                            expanded = expanded,
                                            onToggleMenu = { expanded = !expanded },
                                            onToggleTheme = { isDarkMode = !isDarkMode },
                                            onToggleLanguage = { showLanguageDialog = true },
                                            onCheckUpdates = { checkUpdates() },
                                            isCheckingUpdate = isCheckingUpdate
                                        )
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Box(Modifier.weight(1f).fillMaxWidth()) {
                                            Crossfade(targetState = currentPage) { page ->
                                                when (page) {
                                                    "students" -> StudentsScreen(schoolService, globalStage = activeProfile.stage.dbStage, schoolProfile = activeProfile)
                                                    "attendance" -> AttendanceScreen(schoolService)
                                                    "notifications" -> ParentNotificationsScreen()
                                                    "behavior" -> DropoutBehaviorScreen(schoolService)
                                                    "schedule" -> LessonsScheduleScreen(currentUser, schoolProfile = activeProfile)
                                                    "staff" -> StaffScreen()
                                                    "fees" -> FeesScreen(currentUser)
                                                    "medical" -> MedicalScreen()
                                                    "activities" -> ActivitiesScreen()
                                                    "exams" -> LessonsScheduleScreen(currentUser, schoolProfile = activeProfile, initialTab = 1)
                                                    "questions" -> QuestionBankScreen(schoolService, schoolProfile = activeProfile)
                                                    "grades" -> GradesScreen(schoolService)
                                                    "reports" -> ReportsBackupScreen(schoolService, schoolProfile = activeProfile)
                                                    "operations" -> {
                                                        var opStudents by remember { mutableStateOf<List<Student>>(emptyList()) }
                                                        LaunchedEffect(activeProfile) {
                                                            opStudents = withContext(Dispatchers.IO) {
                                                                runCatching {
                                                                    StudentRepository()
                                                                        .all(stage = activeProfile.stage.dbStage, statusFilter = "ACTIVE", limit = 500)
                                                                        .filter { SchoolProfileStore.matchesStudent(activeProfile.stage, it.stage, it.grade) }
                                                                }.getOrDefault(emptyList())
                                                            }
                                                        }
                                                        OperationsScreen(currentUser, opStudents)
                                                    }
                                                    "users" -> UsersAuditScreen(schoolService)
                                                    else -> DashboardScreen(onNavigate = { selectedPage = it })
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (confirmLogout) {
                                AlertDialog(
                                    onDismissRequest = { confirmLogout = false },
                                    title = { Text(I18n.t("logout"), fontWeight = FontWeight.Bold) },
                                    text = { Text(I18n.t("logout_confirm_msg")) },
                                    confirmButton = {
                                        Button(
                                            onClick = { confirmLogout = false; logout(currentUser) },
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                        ) {
                                            Text(I18n.t("logout"))
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { confirmLogout = false }) { Text(I18n.t("cancel")) }
                                    }
                                )
                            }

                            val currentUpdate = updateResult
                            if (currentUpdate != null) {
                                AlertDialog(
                                    onDismissRequest = { updateResult = null },
                                    title = { Text(I18n.t("check_updates"), fontWeight = FontWeight.Bold) },
                                    text = { Text(currentUpdate.message) },
                                    confirmButton = {
                                        if (currentUpdate.hasUpdate && currentUpdate.releaseUrl.isNotBlank()) {
                                            Button(onClick = {
                                                com.schoolsystem.app.core.update.UpdateChecker.openDownloadPage(currentUpdate.releaseUrl)
                                                updateResult = null
                                            }) {
                                                Text(I18n.t("download_update"))
                                            }
                                        } else {
                                            Button(onClick = { updateResult = null }) {
                                                Text(I18n.t("ok"))
                                            }
                                        }
                                    },
                                    dismissButton = {
                                        if (currentUpdate.hasUpdate) {
                                            TextButton(onClick = { updateResult = null }) {
                                                Text(I18n.t("later"))
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomStart) {
                    ToastNotificationHost(
                        modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp)
                    )
                }

                ExportActionDialogHost()

                if (showLicenseManager) {
                    com.schoolsystem.app.core.license.LicenseManagementDialog(
                        manager = com.schoolsystem.app.core.license.LicenseInfoHolder.manager,
                        status = licenseStatus,
                        username = user?.username ?: "admin",
                        onStatusChanged = { updated ->
                            licenseStatus = updated
                            com.schoolsystem.app.core.license.LicenseInfoHolder.status = updated
                        },
                        onDismiss = { showLicenseManager = false }
                    )
                }

                if (showLicenseDialog) {
                    val manager = com.schoolsystem.app.core.license.LicenseInfoHolder.manager
                    if (manager != null) {
                        androidx.compose.ui.window.Dialog(
                            onDismissRequest = { showLicenseDialog = false }
                        ) {
                            Box(modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
                                com.schoolsystem.app.core.license.LicenseActivationCard(
                                    manager = manager,
                                    initialReason = I18n.t("shell_upgrade_full"),
                                    isDarkMode = isDarkMode,
                                    onActivated = { active ->
                                        licenseStatus = active
                                        showLicenseDialog = false
                                        NotificationManager.showSuccess(I18n.t("shell_full_activated"))
                                    },
                                    onCancel = { showLicenseDialog = false }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Sidebar(
    pages: List<NavPage>,
    selected: String,
    expanded: Boolean,
    user: User,
    schoolProfile: SchoolProfile,
    onSelect: (String) -> Unit,
    onEditSchool: () -> Unit,
    onLogout: () -> Unit
) {
    val width by animateDpAsState(if (expanded) 268.dp else 78.dp)
    val colors = MaterialTheme.colorScheme
    val corePages = remember(pages) { pages.filter { it.isCore } }
    val extraPages = remember(pages) { pages.filter { !it.isCore } }
    var showExtra by remember(selected, extraPages) {
        mutableStateOf(extraPages.any { it.key == selected })
    }

    Surface(
        modifier = Modifier.width(width).fillMaxHeight(),
        color = colors.surface
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
            Surface(
                onClick = onEditSchool,
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    contentAlignment = if (expanded) Alignment.CenterStart else Alignment.Center
                ) {
                    if (expanded) {
                        AppLogo(compact = true, subtitle = I18n.t("country_stage_format", schoolProfile.country, schoolProfile.stage.label))
                    } else {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.School,
                                contentDescription = I18n.t("shell_app_name"),
                                tint = colors.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                corePages.forEach { page ->
                    NavItem(page.title, page.icon, expanded, page.key == selected) {
                        onSelect(page.key)
                    }
                }

                if (extraPages.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))
                    Spacer(Modifier.height(6.dp))
                    NavItem(
                        title = if (showExtra) I18n.t("hide_extra_sections") else I18n.t("extra_sections_count", extraPages.size),
                        icon = if (showExtra) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        expanded = expanded,
                        selected = false
                    ) {
                        showExtra = !showExtra
                    }
                    if (showExtra) {
                        extraPages.forEach { page ->
                            NavItem(page.title, page.icon, expanded, page.key == selected) {
                                onSelect(page.key)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(Modifier.padding(vertical = 10.dp), color = colors.outlineVariant.copy(alpha = 0.7f))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceContainerLow,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = user.fullName.take(1).ifBlank { I18n.t("shell_avatar_fallback") },
                            color = colors.onPrimaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (expanded) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = user.fullName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = roleDisplayName(user.role),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            NavItem(I18n.t("logout"), Icons.Outlined.Logout, expanded, false, colors.error, onLogout)
        }
    }
}

@Composable
private fun NavItem(
    title: String,
    icon: ImageVector,
    expanded: Boolean,
    selected: Boolean,
    tint: Color = Color.Unspecified,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val content = when {
        selected -> colors.primary
        tint != Color.Unspecified -> tint
        else -> colors.onSurfaceVariant
    }
    val containerColor = if (selected) colors.primaryContainer.copy(alpha = 0.65f) else Color.Transparent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(containerColor)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = if (expanded) 12.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (expanded) Arrangement.spacedBy(10.dp) else Arrangement.Center
    ) {
        if (selected && expanded) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.primary)
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = if (expanded) null else title,
            tint = content,
            modifier = Modifier.size(20.dp)
        )
        if (expanded) {
            Text(
                text = title,
                color = if (selected) colors.onSurface else content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun TopBar(
    title: String,
    section: String,
    user: User,
    isDarkMode: Boolean,
    expanded: Boolean,
    onToggleMenu: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit,
    onCheckUpdates: () -> Unit,
    isCheckingUpdate: Boolean = false
) {
    val colors = MaterialTheme.colorScheme

    Surface(color = colors.surface) {
        Row(
            modifier = Modifier.fillMaxWidth().height(68.dp).padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = onToggleMenu,
                shape = RoundedCornerShape(10.dp),
                color = colors.surfaceContainerLow,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (expanded) Icons.AutoMirrored.Outlined.ViewSidebar else Icons.Outlined.MenuOpen,
                        contentDescription = I18n.t("toggle_sidebar"),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onToggleLanguage) {
                Icon(
                    imageVector = Icons.Outlined.Translate,
                    contentDescription = I18n.t("change_language"),
                    tint = colors.onSurface
                )
            }

            IconButton(onClick = onCheckUpdates, enabled = !isCheckingUpdate) {
                if (isCheckingUpdate) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = Icons.Outlined.CloudDownload,
                        contentDescription = I18n.t("check_updates"),
                        tint = colors.onSurface
                    )
                }
            }

            IconButton(onClick = onToggleTheme) {
                Icon(
                    if (isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = if (isDarkMode) I18n.t("light_mode") else I18n.t("dark_mode"),
                    tint = colors.onSurface
                )
            }
        }
    }
}
