package com.schoolsystem.app.features.reports.ui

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
    val schoolName = schoolProfile?.name ?: "مدرسة الأمل النموذجية"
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
                NotificationManager.showSuccess("$actionName بنجاح: $pathStr")
                if (showExportDialog) {
                    com.schoolsystem.app.designsystem.components.ExportActionManager.notifyExported(
                        path = java.nio.file.Paths.get(pathStr),
                        title = actionName
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                NotificationManager.showError(exception.message ?: "تعذر تنفيذ العملية")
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
            NotificationManager.showError("تعذر فتح المجلد: ${it.message}")
        }
    }

    fun openFile(file: FileEntry) {
        val path = AppConfig.exportDirectory.resolve(file.name)
        runCatching {
            if (Desktop.isDesktopSupported() && Files.exists(path)) {
                Desktop.getDesktop().open(path.toFile())
            }
        }.onFailure {
            NotificationManager.showError("تعذر فتح الملف: ${it.message}")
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
            title = "التقارير والنسخ الاحتياطي",
            subtitle = "تصدير السجلات الرسمية بصيغ متعددة وإدارة النسخ الاحتياطية لقاعدة البيانات",
            action = {
                ActionButton("تحديث القوائم", isSecondary = true, icon = Icons.Outlined.Refresh) {
                    loadFiles()
                }
            }
        )

        if (busy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        SectionCard(
            title = "تصدير سجلات الطلاب",
            subtitle = "حفظ الكشوفات الرسمية في مجلد التقارير: ${AppConfig.exportDirectory}",
            icon = Icons.Outlined.Assessment,
            trailingContent = {
                ActionButton("فتح المجلد", isSecondary = true, icon = Icons.Outlined.FolderOpen) {
                    openFolder(AppConfig.exportDirectory)
                }
            }
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionButton("تصدير Excel", enabled = !busy, icon = Icons.Outlined.TableView) {
                    runAction("تم تصدير ملف Excel") { exportStudentsExcel(service.studentsForExport(), service) }
                }
                ActionButton("تصدير CSV", enabled = !busy, isSecondary = true, icon = Icons.Outlined.Description) {
                    runAction("تم تصدير ملف CSV") { exportStudentsCsv(service.studentsForExport(), service) }
                }
                ActionButton("تقرير PDF", enabled = !busy, isSecondary = true, icon = Icons.Outlined.PictureAsPdf) {
                    runAction("تم إنشاء تقرير PDF") { exportStudentPdf(service.studentsForExport(), service, schoolName) }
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
                Text("اسم الملف", modifier = Modifier.weight(1.5f), style = MaterialTheme.typography.labelLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.onSurfaceVariant)
                Text("الحجم", modifier = Modifier.weight(0.7f), style = MaterialTheme.typography.labelLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.onSurfaceVariant)
                Text("تاريخ الإنشاء", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.onSurfaceVariant)
                Text("إجراءات الطباعة والفتح", modifier = Modifier.weight(1.3f), style = MaterialTheme.typography.labelLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.onSurfaceVariant)
            }
            if (exports.isEmpty()) {
                EmptyStateBox(
                    title = "لا توجد تقارير مصدّرة بعد",
                    subtitle = "اختر إحدى صيغ التصدير أعلاه لإنشاء أول تقرير",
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
                                ActionButton("فتح", isSecondary = true, icon = Icons.Outlined.FolderOpen) {
                                    openFile(file)
                                }
                                ActionButton("طباعة", icon = Icons.Outlined.Print) {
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
            title = "النسخ الاحتياطي لقاعدة البيانات",
            subtitle = "المسار: ${AppConfig.backupDirectory}",
            icon = Icons.Outlined.Backup,
            trailingContent = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionButton("فتح المجلد", isSecondary = true, icon = Icons.Outlined.FolderOpen) {
                        openFolder(AppConfig.backupDirectory)
                    }
                    ActionButton(
                        label = "إنشاء نسخة احتياطية",
                        enabled = !busy && service.canCreateBackup(),
                        icon = Icons.Outlined.Backup
                    ) {
                        runAction("تم إنشاء النسخة الاحتياطية", showExportDialog = false) { service.createBackup().toString() }
                    }
                }
            }
        ) {
            DataTableHeader(listOf("ملف النسخة الاحتياطية", "الحجم", "تاريخ الحفظ"))
            if (backups.isEmpty()) {
                EmptyStateBox(
                    title = "لا توجد نسخ احتياطية حتى الآن",
                    subtitle = "اضغط على «إنشاء نسخة احتياطية» لحفظ نسخة آمنة عبر VACUUM INTO",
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
