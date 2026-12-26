package com.schoolsystem.app.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.schoolsystem.app.core.i18n.I18n
import java.awt.Desktop
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import javax.swing.JFileChooser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ExportedFile(
    val path: Path,
    val title: String = I18n.t("export_ready_title")
)

object ExportActionManager {
    private val _pendingExport = MutableStateFlow<ExportedFile?>(null)
    val pendingExport: StateFlow<ExportedFile?> = _pendingExport.asStateFlow()

    fun notifyExported(path: Path, title: String = I18n.t("export_ready_title")) {
        _pendingExport.value = ExportedFile(path = path, title = title)
    }

    fun dismiss() {
        _pendingExport.value = null
    }

    fun printFile(path: Path) {
        if (!Files.exists(path)) {
            NotificationManager.showError(I18n.t("export_file_not_found", path))
            return
        }
        runCatching {
            if (!Desktop.isDesktopSupported()) {
                error(I18n.t("export_print_unsupported"))
            }
            val desktop = Desktop.getDesktop()
            if (desktop.isSupported(Desktop.Action.PRINT)) {
                desktop.print(path.toFile())
                NotificationManager.showSuccess(I18n.t("export_sent_to_printer"))
            } else {
                desktop.open(path.toFile())
                NotificationManager.showInfo(I18n.t("export_press_ctrl_p"))
            }
        }.onFailure { err ->
            val opened = runCatching {
                if (Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().open(path.toFile())
                    true
                } else false
            }.getOrDefault(false)
            if (opened) {
                NotificationManager.showWarning(I18n.t("export_print_fallback", "${err.message}"))
            } else {
                NotificationManager.showError(I18n.t("export_print_failed", "${err.message}"))
            }
        }
    }

    fun openFile(path: Path) {
        if (!Files.exists(path)) {
            NotificationManager.showError(I18n.t("export_file_not_found", path))
            return
        }
        runCatching {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(path.toFile())
            } else {
                error(I18n.t("export_open_unsupported"))
            }
        }.onFailure {
            NotificationManager.showError(I18n.t("export_open_file_failed", "${it.message}"))
        }
    }

    fun openContainingFolder(path: Path) {
        val dir = path.toAbsolutePath().parent ?: return
        runCatching {
            Files.createDirectories(dir)
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(dir.toFile())
            }
        }.onFailure {
            NotificationManager.showError(I18n.t("export_open_folder_failed", "${it.message}"))
        }
    }

    fun saveAs(sourcePath: Path, alsoPrint: Boolean = false): Path? {
        if (!Files.exists(sourcePath)) {
            NotificationManager.showError(I18n.t("export_file_not_found", sourcePath))
            return null
        }
        val chooser = JFileChooser().apply {
            dialogTitle = if (alsoPrint) com.schoolsystem.app.core.i18n.I18n.t("save_copy_and_print") else com.schoolsystem.app.core.i18n.I18n.t("save_copy_of_file")
            selectedFile = File(sourcePath.fileName.toString())
        }
        if (chooser.showSaveDialog(null) != JFileChooser.APPROVE_OPTION) return null
        val target = chooser.selectedFile.toPath()
        return runCatching {
            target.toAbsolutePath().parent?.let { Files.createDirectories(it) }
            Files.copy(sourcePath, target, StandardCopyOption.REPLACE_EXISTING)
            NotificationManager.showSuccess(I18n.t("export_saved_at", target))
            if (alsoPrint) {
                printFile(target)
            }
            target
        }.onFailure {
            NotificationManager.showError(I18n.t("export_save_failed", "${it.message}"))
        }.getOrNull()
    }
}

@Composable
fun ExportActionDialogHost() {
    val exported by ExportActionManager.pendingExport.collectAsState()
    val current = exported ?: return
    val colors = MaterialTheme.colorScheme

    Dialog(onDismissRequest = { ExportActionManager.dismiss() }) {
        Card(
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.85f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = colors.secondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = current.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface
                        )
                        Text(
                            text = com.schoolsystem.app.core.i18n.I18n.t("export_action_dialog_desc"),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceContainerLow,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = current.path.fileName.toString(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface
                        )
                        Text(
                            text = current.path.toAbsolutePath().toString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ActionButton(
                        label = com.schoolsystem.app.core.i18n.I18n.t("print_direct"),
                        icon = Icons.Outlined.Print,
                        modifier = Modifier.weight(1f)
                    ) {
                        ExportActionManager.printFile(current.path)
                    }
                    ActionButton(
                        label = com.schoolsystem.app.core.i18n.I18n.t("save_and_print"),
                        isSecondary = true,
                        icon = Icons.Outlined.Save,
                        modifier = Modifier.weight(1f)
                    ) {
                        ExportActionManager.saveAs(current.path, alsoPrint = true)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ActionButton(
                        label = com.schoolsystem.app.core.i18n.I18n.t("save_elsewhere"),
                        isSecondary = true,
                        icon = Icons.Outlined.Save,
                        modifier = Modifier.weight(1f)
                    ) {
                        ExportActionManager.saveAs(current.path, alsoPrint = false)
                    }
                    ActionButton(
                        label = com.schoolsystem.app.core.i18n.I18n.t("open_file"),
                        isSecondary = true,
                        icon = Icons.AutoMirrored.Outlined.OpenInNew,
                        modifier = Modifier.weight(1f)
                    ) {
                        ExportActionManager.openFile(current.path)
                    }
                }

                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { ExportActionManager.openContainingFolder(current.path) }) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(com.schoolsystem.app.core.i18n.I18n.t("open_export_folder"))
                    }
                    TextButton(onClick = { ExportActionManager.dismiss() }) {
                        Text(com.schoolsystem.app.core.i18n.I18n.t("close"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
