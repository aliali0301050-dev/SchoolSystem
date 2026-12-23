package com.schoolsystem.app.core.database

import com.schoolsystem.app.core.config.AppConfig
import com.schoolsystem.app.core.security.BackupEncryption
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object BackupService {
    fun createBackup(): Path {
        Files.createDirectories(AppConfig.backupDirectory)
        val timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS"))
        val target = AppConfig.backupDirectory.resolve("school-system-$timestamp.db.enc")
        val temporary = AppConfig.backupDirectory.resolve(".$timestamp.pending.db")
        val encryptedTemporary = AppConfig.backupDirectory.resolve(".$timestamp.pending.db.enc")
        try {
            Files.deleteIfExists(temporary)
            Files.deleteIfExists(encryptedTemporary)
            DatabaseManager.withConnection { connection ->
                connection.createStatement().use { statement ->
                    statement.execute("VACUUM INTO '${sqlPath(temporary)}'")
                }
            }
            val integrity = DatabaseManager.integrityCheck(temporary)
            check(integrity == "ok") { "فشل التحقق من النسخة الاحتياطية: $integrity" }
            BackupEncryption.encrypt(temporary, encryptedTemporary)
            atomicMove(encryptedTemporary, target)
            return target
        } finally {
            Files.deleteIfExists(temporary)
            Files.deleteIfExists(encryptedTemporary)
        }
    }

    fun latestBackup(): Path? {
        if (!Files.isDirectory(AppConfig.backupDirectory)) return null
        return Files.list(AppConfig.backupDirectory).use { files ->
            files.filter { path ->
                val name = path.fileName.toString()
                Files.isRegularFile(path) && name.startsWith("school-system-") && name.endsWith(".db.enc")
            }.max(compareBy<Path> { Files.getLastModifiedTime(it).toMillis() }.thenBy { it.fileName.toString() })
                .orElse(null)
        }
    }

    fun restoreLatestBackup(): Path {
        val backup = latestBackup() ?: throw IllegalStateException("لا توجد نسخة احتياطية لاستعادتها")
        return restore(backup)
    }

    fun restore(backup: Path): Path {
        val normalizedBackup = backup.toAbsolutePath().normalize()
        require(normalizedBackup.parent == AppConfig.backupDirectory.toAbsolutePath().normalize()) {
            "يجب اختيار نسخة من مجلد النسخ الاحتياطية"
        }
        require(Files.isRegularFile(normalizedBackup)) { "ملف النسخة الاحتياطية غير موجود" }

        val database = AppConfig.databaseFile.toAbsolutePath().normalize()
        val temporary = database.resolveSibling("${database.fileName}.restore.tmp")
        Files.deleteIfExists(temporary)
        try {
            BackupEncryption.decrypt(normalizedBackup, temporary)
            val integrity = DatabaseManager.integrityCheck(temporary)
            check(integrity == "ok") { "النسخة الاحتياطية غير سليمة: $integrity" }
            Files.deleteIfExists(database.resolveSibling("${database.fileName}-wal"))
            Files.deleteIfExists(database.resolveSibling("${database.fileName}-shm"))
            Files.deleteIfExists(database.resolveSibling("${database.fileName}-journal"))
            atomicMove(temporary, database, replace = true)
            return database
        } finally {
            Files.deleteIfExists(temporary)
        }
    }

    private fun sqlPath(path: Path): String =
        path.toAbsolutePath().toString().replace("'", "''")

    private fun atomicMove(source: Path, target: Path, replace: Boolean = false) {
        val options = if (replace) {
            arrayOf(StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } else {
            arrayOf(StandardCopyOption.ATOMIC_MOVE)
        }
        try {
            Files.move(source, target, *options)
        } catch (exception: AtomicMoveNotSupportedException) {
            throw IllegalStateException("نظام الملفات لا يدعم الاستبدال الذري للملفات", exception)
        }
    }
}
