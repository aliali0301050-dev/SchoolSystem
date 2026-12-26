package com.schoolsystem.app.features.reports.ui

import com.schoolsystem.app.core.i18n.I18n
import androidx.compose.foundation.background
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.unit.dp
import com.schoolsystem.app.core.config.AppConfig
import com.schoolsystem.app.core.config.SchoolProfile
import com.schoolsystem.app.core.reports.ExcelExporter
import com.schoolsystem.app.core.reports.PdfReportService
import com.schoolsystem.app.core.reports.ReportHeader
import com.schoolsystem.app.core.security.SchoolService
import com.schoolsystem.app.designsystem.components.ActionButton
import com.schoolsystem.app.designsystem.components.DataLine
import com.schoolsystem.app.designsystem.components.DataTableHeader
import com.schoolsystem.app.designsystem.components.EmptyStateBox
import com.schoolsystem.app.designsystem.components.NotificationManager
import com.schoolsystem.app.designsystem.components.PageHeader
import com.schoolsystem.app.designsystem.components.SectionCard
import com.schoolsystem.app.domain.Student
import java.awt.Desktop
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class FileEntry(
    val name: String,
    val sizeText: String,
    val modifiedText: String
)

@Composable
fun ReportsBackupScreen(service: SchoolService, schoolProfile: SchoolProfile? = null) {
    val schoolName = schoolProfile?.name ?: com.schoolsystem.app.core.i18n.I18n.t("default_school_name")
    var busy by remember { mutableStateOf(false) }
    var backups by remember { mutableStateOf<List<FileEntry>>(emptyList()) }
    var exports by remember { mutableStateOf<List<FileEntry>>(emptyList()) }
    val scope = rememberCoroutineScope()

    fun loadFiles() {
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                listDirectoryFiles(AppConfig.backupDirectory) to listDirectoryFiles(AppConfig.exportDirectory)
            }
            backups = loaded.first
            exports = loaded.second
        }
    }

    LaunchedEffect(Unit) {
        loadFiles()
    }

    fun runAction(actionName: String, showExportDialog: Boolean = true, action: () -> String) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                val pathStr = withContext(Dispatchers.IO) { action() }
                loadFiles()
                NotificationManager.showSuccess(I18n.t("rep2_done", actionName, pathStr))
                if (showExportDialog) {
                    com.schoolsystem.app.designsystem.components.ExportActionManager.notifyExported(
                        path = java.nio.file.Paths.get(pathStr),
                        title = actionName
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                NotificationManager.showError(exception.message ?: I18n.t("rep2_action_fail"))
            } finally {
                busy = false
            }
        }
    }

    fun openFolder(path: Path) {
        runCatching {
            Files.createDirectories(path)
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(path.toFile())
            }
        }.onFailure {
            NotificationManager.showError(I18n.t("rep2_folder_fail", it.message.toString()))
        }
    }

    fun openFile(file: FileEntry) {
        val path = AppConfig.exportDirectory.resolve(file.name)
        runCatching {
            if (Desktop.isDesktopSupported() && Files.exists(path)) {
                Desktop.getDesktop().open(path.toFile())
            }
        }.onFailure {
            NotificationManager.showError(I18n.t("rep2_file_fail", it.message.toString()))
        }
    }

    fun printFile(file: FileEntry) {
        com.schoolsystem.app.designsystem.components.ExportActionManager.printFile(
            AppConfig.exportDirectory.resolve(file.name)
        )
    }

    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        PageHeader(
            title = com.schoolsystem.app.core.i18n.I18n.t("reports_and_backup"),
            subtitle = com.schoolsystem.app.core.i18n.I18n.t("reports_subtitle"),
            action = {
                ActionButton(com.schoolsystem.app.core.i18n.I18n.t("refresh_lists"), isSecondary = true, icon = Icons.Outlined.Refresh) {
                    loadFiles()
                }
            }
        )

        if (busy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        SectionCard(
            title = com.schoolsystem.app.core.i18n.I18n.t("export_student_records"),
            subtitle = com.schoolsystem.app.core.i18n.I18n.t("reports_export_sub", AppConfig.exportDirectory),
            icon = Icons.Outlined.Assessment,
            trailingContent = {
                ActionButton(com.schoolsystem.app.core.i18n.I18n.t("open_folder"), isSecondary = true, icon = Icons.Outlined.FolderOpen) {
                    openFolder(AppConfig.exportDirectory)
                }
            }
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionButton(com.schoolsystem.app.core.i18n.I18n.t("export_excel"), enabled = !busy, icon = Icons.Outlined.TableView) {
                    runAction(I18n.t("rep2_excel")) { exportStudentsExcel(service.studentsForExport(), service) }
                }
                ActionButton(com.schoolsystem.app.core.i18n.I18n.t("export_csv"), enabled = !busy, isSecondary = true, icon = Icons.Outlined.Description) {
                    runAction(I18n.t("rep2_csv")) { exportStudentsCsv(service.studentsForExport(), service) }
                }
                ActionButton(com.schoolsystem.app.core.i18n.I18n.t("export_pdf"), enabled = !busy, isSecondary = true, icon = Icons.Outlined.PictureAsPdf) {
                    runAction(I18n.t("rep2_pdf")) { exportStudentPdf(service.studentsForExport(), service, schoolName) }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceContainerHigh.copy(alpha = 0.7f), androidx.compose.foundation.shape.RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(com.schoolsystem.app.core.i18n.I18n.t("filename"), modifier = Modifier.weight(1.5f), style = MaterialTheme.typography.labelLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(com.schoolsystem.app.core.i18n.I18n.t("size"), modifier = Modifier.weight(0.7f), style = MaterialTheme.typography.labelLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(com.schoolsystem.app.core.i18n.I18n.t("creation_date"), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.onSurfaceVariant)
                Text(com.schoolsystem.app.core.i18n.I18n.t("print_open_actions"), modifier = Modifier.weight(1.3f), style = MaterialTheme.typography.labelLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.onSurfaceVariant)
            }
            if (exports.isEmpty()) {
                EmptyStateBox(
                    title = com.schoolsystem.app.core.i18n.I18n.t("no_exported_reports"),
                    subtitle = com.schoolsystem.app.core.i18n.I18n.t("no_exported_reports_sub"),
                    icon = Icons.Outlined.Assessment
                )
            } else {
                exports.take(10).forEachIndexed { idx, file ->
                    val rowBg = if (idx % 2 == 1) colors.surfaceContainerLow else colors.surface
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(rowBg)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(file.name, modifier = Modifier.weight(1.5f), style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                            Text(file.sizeText, modifier = Modifier.weight(0.7f), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                            Text(file.modifiedText, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                            Row(modifier = Modifier.weight(1.3f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ActionButton(com.schoolsystem.app.core.i18n.I18n.t("open"), isSecondary = true, icon = Icons.Outlined.FolderOpen) {
                                    openFile(file)
                                }
                                ActionButton(com.schoolsystem.app.core.i18n.I18n.t("print"), icon = Icons.Outlined.Print) {
                                    printFile(file)
                                }
                            }
                        }
                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.4f))
                    }
                }
            }
        }

        SectionCard(
            title = com.schoolsystem.app.core.i18n.I18n.t("database_backup"),
            subtitle = com.schoolsystem.app.core.i18n.I18n.t("backup_path_sub", AppConfig.backupDirectory),
            icon = Icons.Outlined.Backup,
            trailingContent = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionButton(com.schoolsystem.app.core.i18n.I18n.t("open_folder"), isSecondary = true, icon = Icons.Outlined.FolderOpen) {
                        openFolder(AppConfig.backupDirectory)
                    }
                    ActionButton(
                        label = com.schoolsystem.app.core.i18n.I18n.t("create_backup"),
                        enabled = !busy && service.canCreateBackup(),
                        icon = Icons.Outlined.Backup
                    ) {
                        runAction(I18n.t("rep2_backup"), showExportDialog = false) { service.createBackup().toString() }
                    }
                }
            }
        ) {
            DataTableHeader(listOf(
                com.schoolsystem.app.core.i18n.I18n.t("backup_file"),
                com.schoolsystem.app.core.i18n.I18n.t("size"),
                com.schoolsystem.app.core.i18n.I18n.t("save_date")
            ))
            if (backups.isEmpty()) {
                EmptyStateBox(
                    title = com.schoolsystem.app.core.i18n.I18n.t("no_backups_yet"),
                    subtitle = com.schoolsystem.app.core.i18n.I18n.t("no_backups_sub"),
                    icon = Icons.Outlined.Backup
                )
            } else {
                backups.take(10).forEachIndexed { idx, file ->
                    DataLine(listOf(file.name, file.sizeText, file.modifiedText), isEven = idx % 2 == 1)
                }
            }
        }
    }
}

private fun listDirectoryFiles(dir: Path): List<FileEntry> {
    if (!Files.exists(dir)) return emptyList()
    val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    return Files.list(dir).use { stream ->
        stream.filter { Files.isRegularFile(it) }
            .map { path ->
                val sizeKb = maxOf(1L, Files.size(path) / 1024L)
                val modified = LocalDateTime.ofInstant(
                    Instant.ofEpochMilli(Files.getLastModifiedTime(path).toMillis()),
                    ZoneId.systemDefault()
                )
                Triple(
                    Files.getLastModifiedTime(path).toMillis(),
                    FileEntry(
                        name = path.fileName.toString(),
                        sizeText = "$sizeKb KB",
                        modifiedText = modified.format(formatter)
                    ),
                    Files.getLastModifiedTime(path).toMillis()
                )
            }
            .sorted(compareByDescending { it.first })
            .map { it.second }
            .toList()
    }
}

private fun exportStudentsExcel(students: List<Student>, service: SchoolService): String {
    val path = AppConfig.exportDirectory.resolve("students-${timestamp()}.xlsx")
    val exported = ExcelExporter.export(
        "الطلاب",
        listOf("الرقم", "اسم الطالب", "الصف", "الشعبة", "هاتف ولي الأمر"),
        students.map { listOf(it.studentNumber, it.fullName, it.grade, it.className, it.guardianPhone) },
        path
    )
    service.recordExport(exported.toString())
    return exported.toString()
}

private fun exportStudentsCsv(students: List<Student>, service: SchoolService): String {
    val path = AppConfig.exportDirectory.resolve("students-${timestamp()}.csv")
    val exported = ExcelExporter.exportCsv(
        listOf("الرقم", "اسم الطالب", "الصف", "الشعبة", "هاتف ولي الأمر"),
        students.map { listOf(it.studentNumber, it.fullName, it.grade, it.className, it.guardianPhone) },
        path
    )
    service.recordExport(exported.toString())
    return exported.toString()
}

private fun exportStudentPdf(students: List<Student>, service: SchoolService, schoolName: String): String {
    val path = AppConfig.exportDirectory.resolve("students-${timestamp()}.pdf")
    val lines = students.map { "الرقم: ${it.studentNumber} | الاسم: ${it.fullName} | الصف: ${it.grade} (${it.className}) | هاتف ولي الأمر: ${it.guardianPhone}" }
    val exported = PdfReportService.export("كشف بيانات الطلاب", lines, path, ReportHeader(schoolName = schoolName))
    service.recordExport(exported.toString())
    return exported.toString()
}

private fun timestamp(): String =
    LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"))
