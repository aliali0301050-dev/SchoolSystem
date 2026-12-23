package com.schoolsystem.app.core.config

import com.schoolsystem.app.core.database.DatabaseManager

enum class SchoolStage(
    val code: String,
    val label: String,
    val subtitle: String,
    val dbStage: String
) {
    PRIMARY(
        code = "PRIMARY",
        label = "الابتدائية",
        subtitle = "الصفوف من الأول الابتدائي إلى السادس الابتدائي",
        dbStage = "PRIMARY"
    ),
    INTERMEDIATE(
        code = "INTERMEDIATE",
        label = "المتوسطة",
        subtitle = "الصفوف الأول متوسط، الثاني متوسط، والثالث متوسط",
        dbStage = "SECONDARY"
    ),
    SECONDARY(
        code = "SECONDARY",
        label = "الثانوية",
        subtitle = "المتوسطة والإعدادية (من الأول متوسط إلى السادس)",
        dbStage = "SECONDARY"
    );

    companion object {
        fun fromCode(code: String?): SchoolStage? =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) }
    }
}

data class SchoolProfile(
    val name: String,
    val stage: SchoolStage
)

object SchoolProfileStore {
    private const val KEY_NAME = "school_name"
    private const val KEY_STAGE = "school_stage"

    fun load(): SchoolProfile? = DatabaseManager.withConnection { connection ->
        val values = mutableMapOf<String, String>()
        connection.prepareStatement(
            "SELECT setting_key, setting_value FROM app_settings WHERE setting_key IN (?, ?)"
        ).use { stmt ->
            stmt.setString(1, KEY_NAME)
            stmt.setString(2, KEY_STAGE)
            stmt.executeQuery().use { rs ->
                while (rs.next()) {
                    values[rs.getString("setting_key")] = rs.getString("setting_value")
                }
            }
        }
        val name = values[KEY_NAME]?.trim().orEmpty()
        val stage = SchoolStage.fromCode(values[KEY_STAGE])
        if (name.isBlank() || stage == null) null else SchoolProfile(name, stage)
    }

    fun save(profile: SchoolProfile) {
        val cleanName = profile.name.trim()
        require(cleanName.isNotBlank()) { "اسم المدرسة مطلوب" }
        DatabaseManager.transaction { connection ->
            connection.prepareStatement(
                "INSERT OR REPLACE INTO app_settings(setting_key, setting_value) VALUES(?, ?)"
            ).use { stmt ->
                stmt.setString(1, KEY_NAME)
                stmt.setString(2, cleanName)
                stmt.executeUpdate()

                stmt.setString(1, KEY_STAGE)
                stmt.setString(2, profile.stage.code)
                stmt.executeUpdate()
            }
        }
    }

    fun gradesFor(stage: SchoolStage): List<String> = when (stage) {
        SchoolStage.PRIMARY -> listOf(
            "الأول الابتدائي", "الثاني الابتدائي", "الثالث الابتدائي",
            "الرابع الابتدائي", "الخامس الابتدائي", "السادس الابتدائي"
        )
        SchoolStage.INTERMEDIATE -> listOf(
            "الأول متوسط", "الثاني متوسط", "الثالث متوسط"
        )
        SchoolStage.SECONDARY -> listOf(
            "الأول متوسط", "الثاني متوسط", "الثالث متوسط",
            "الرابع العلمي", "الرابع الأدبي",
            "الخامس العلمي", "الخامس الأدبي",
            "السادس العلمي", "السادس الأدبي"
        )
    }

    fun matchesStudent(stage: SchoolStage, studentStage: String, studentGrade: String): Boolean {
        if (studentStage != stage.dbStage) return false
        if (stage == SchoolStage.INTERMEDIATE) {
            return studentGrade.contains("متوسط") ||
                studentGrade.trim() in setOf("الأول", "الثاني", "الثالث")
        }
        return true
    }
}
