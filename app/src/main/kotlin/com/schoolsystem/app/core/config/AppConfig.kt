package com.schoolsystem.app.core.config

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

object AppConfig {
    private val projectRoot: Path = System.getProperty("schoolsystem.projectRoot")
        ?.let { Paths.get(it).toAbsolutePath().normalize() }
        ?: findProjectRoot(Paths.get("").toAbsolutePath().normalize())
        ?: userDataRoot()

    val dataDirectory: Path = projectRoot.resolve("data")
    val exportDirectory: Path = projectRoot.resolve("exports")
    val databaseFile: Path = dataDirectory.resolve("school_system.db")
    val backupDirectory: Path = dataDirectory.resolve("backups")

    private fun findProjectRoot(start: Path): Path? {
        var current: Path? = start
        while (current != null) {
            if (Files.isRegularFile(current.resolve("settings.gradle.kts")) &&
                Files.isDirectory(current.resolve("app"))
            ) {
                return current
            }
            current = current.parent
        }
        return null
    }

    private fun userDataRoot(): Path {
        val localAppData = System.getenv("LOCALAPPDATA")
        return if (!localAppData.isNullOrBlank()) {
            Paths.get(localAppData).resolve("SchoolSystem")
        } else {
            Paths.get(System.getProperty("user.home"), ".local", "share", "SchoolSystem")
        }
    }
}
