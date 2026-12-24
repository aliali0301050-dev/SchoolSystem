package com.schoolsystem.app

/*
 * =====================================================================
 * ⚠️ تحذير أمني: نقطة إقلاع النظام والتحقق من الترخيص ⚠️
 * =====================================================================
 * يحظر تماماً تعديل أو تجاوز فحص الترخيص (`checkOrActivateLicense`).
 * =====================================================================
 */

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import com.schoolsystem.app.core.database.BackupService
import com.schoolsystem.app.core.database.DatabaseIntegrityException
import com.schoolsystem.app.core.database.DatabaseManager
import com.schoolsystem.app.core.i18n.I18n
import com.schoolsystem.app.core.license.DeviceFingerprint
import com.schoolsystem.app.core.license.LicenseManager
import com.schoolsystem.app.core.license.LicenseStateStore
import com.schoolsystem.app.core.license.LicenseStatus
import com.schoolsystem.app.core.license.LicenseInfoHolder
import com.schoolsystem.app.core.license.LicenseActivationHelper
import com.schoolsystem.app.di.AppContainer
import com.schoolsystem.app.features.auth.domain.AuthService
import com.schoolsystem.app.navigation.AppShell
import java.io.File
import javax.swing.JOptionPane

private const val PUBLIC_KEY_B64 = "MCowBQYDK2VwAyEA9URWjEr7IObSFoeEzwIaL/PcePnxYXF4ukTHMDekVe4="

fun main() {
    try {
        I18n.initialize()
        if (!checkOrActivateLicense()) return

        val container = AppContainer()
        if (!initializeApplication(container.authService)) return

        application {
            val appIcon = remember {
                Thread.currentThread().contextClassLoader
                    .getResourceAsStream("images/app-icon.png")
                    ?.use { BitmapPainter(loadImageBitmap(it)) }
            }
            Window(
                onCloseRequest = ::exitApplication,
                title = I18n.t("app_title"),
                icon = appIcon,
                state = WindowState(size = DpSize(1280.dp, 820.dp)),
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides I18n.layoutDirection) {
                    AppShell(container = container)
                }
            }
        }
    } catch (e: Throwable) {
        logStartupException(e)
        showStartupError("حدث خطأ غير متوقع أثناء إقلاع البرنامج:\n${e.localizedMessage ?: e.message}")
    }
}

private fun logStartupException(e: Throwable) {
    try {
        val logsDir = com.schoolsystem.app.core.config.AppConfig.logsDirectory.toFile()
        logsDir.mkdirs()
        val logFile = File(logsDir, "startup_error.log")
        logFile.writeText("=== Crash Report ${java.time.LocalDateTime.now()} ===\n" + e.stackTraceToString())
    } catch (_: Exception) {}
}

private fun checkOrActivateLicense(): Boolean {
    val appDataDir = File(System.getProperty("user.home"), ".schoolsystem")
    appDataDir.mkdirs()
    val fp = DeviceFingerprint.forThisMachine()
    val store = LicenseStateStore(File(appDataDir, "license.dat"), fp)
    val manager = LicenseManager(PUBLIC_KEY_B64, store, fp)

    LicenseInfoHolder.manager = manager

    val status = manager.validateStored()
    LicenseInfoHolder.status = status

    if ((status is LicenseStatus.Active) || (status is LicenseStatus.Trial)) {
        return true
    }

    val reason = (status as? LicenseStatus.Rejected)?.reason ?: "النسخة غير مفعلة"
    return LicenseActivationHelper.show(manager, reason)
}

private fun initializeApplication(authService: AuthService): Boolean {
    try {
        DatabaseManager.initialize()
        authService.ensureInitialAdmin()
        return true
    } catch (exception: DatabaseIntegrityException) {
        val backup = try {
            BackupService.latestBackup()
        } catch (backupException: Exception) {
            showStartupError("تعذر فحص النسخ الاحتياطية: ${backupException.message}")
            return false
        } ?: run {
            showStartupError("${exception.message}\nلا توجد نسخة احتياطية لاستعادتها.")
            return false
        }

        val choice = JOptionPane.showConfirmDialog(
            null,
            "${exception.message}\nهل تريد استعادة أحدث نسخة احتياطية؟\n${backup.fileName}",
            "استعادة قاعدة البيانات",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        )
        if (choice != JOptionPane.YES_OPTION) return false
        return try {
            BackupService.restore(backup)
            DatabaseManager.initialize()
            authService.ensureInitialAdmin()
            true
        } catch (restoreException: Exception) {
            showStartupError("تعذرت استعادة قاعدة البيانات: ${restoreException.message}")
            false
        }
    } catch (exception: Exception) {
        showStartupError(exception.message ?: "تعذر تهيئة قاعدة البيانات")
        return false
    }
}

private fun showStartupError(message: String) {
    JOptionPane.showMessageDialog(null, message, "SchoolSystem", JOptionPane.ERROR_MESSAGE)
}
