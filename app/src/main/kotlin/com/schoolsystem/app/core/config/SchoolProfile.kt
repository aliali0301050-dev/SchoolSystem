package com.schoolsystem.app.core.config

import com.schoolsystem.app.core.database.DatabaseManager
import java.util.Currency

enum class SchoolStage(
    val code: String,
    val labelKey: String,
    val subtitleKey: String,
    val dbStage: String
) {
    PRIMARY(
        code = "PRIMARY",
        labelKey = "stage_primary",
        subtitleKey = "stage_primary_sub",
        dbStage = "PRIMARY"
    ),
    INTERMEDIATE(
        code = "INTERMEDIATE",
        labelKey = "stage_intermediate",
        subtitleKey = "stage_intermediate_sub",
        dbStage = "SECONDARY"
    ),
    SECONDARY(
        code = "SECONDARY",
        labelKey = "stage_secondary",
        subtitleKey = "stage_secondary_sub",
        dbStage = "SECONDARY"
    );

    val label: String get() = com.schoolsystem.app.core.i18n.I18n.t(labelKey)
    val subtitle: String get() = com.schoolsystem.app.core.i18n.I18n.t(subtitleKey)

    companion object {
        fun fromCode(code: String?): SchoolStage? =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) }
    }
}

data class SchoolProfile(
    val name: String,
    val stage: SchoolStage,
    val country: String = "العراق",
    val currencyCode: String = "IQD"
)

object SchoolProfileStore {
    private const val KEY_NAME = "school_name"
    private const val KEY_STAGE = "school_stage"
    private const val KEY_COUNTRY = "country_name"
    private const val KEY_CURRENCY = "currency_code"

    val supportedCurrencies: List<String> = listOf(
        "IQD", "USD", "EUR", "SAR", "AED", "JOD", "KWD", "EGP", "TRY", "GBP", "QAR", "OMR", "BHD"
    )

    fun validateCurrencyCode(code: String?): String {
        val trimmed = code?.trim()?.uppercase().orEmpty()
        if (trimmed.isBlank()) return "IQD"
        return try {
            Currency.getInstance(trimmed).currencyCode
        } catch (_: Exception) {
            "IQD"
        }
    }

    fun load(): SchoolProfile? = DatabaseManager.withConnection { connection ->
        val values = mutableMapOf<String, String>()
        connection.prepareStatement(
            "SELECT setting_key, setting_value FROM app_settings WHERE setting_key IN (?, ?, ?, ?)"
        ).use { stmt ->
            stmt.setString(1, KEY_NAME)
            stmt.setString(2, KEY_STAGE)
            stmt.setString(3, KEY_COUNTRY)
            stmt.setString(4, KEY_CURRENCY)
            stmt.executeQuery().use { rs ->
                while (rs.next()) {
                    values[rs.getString("setting_key")] = rs.getString("setting_value")
                }
            }
        }
        val name = values[KEY_NAME]?.trim().orEmpty()
        val stage = SchoolStage.fromCode(values[KEY_STAGE])
        val country = values[KEY_COUNTRY]?.trim()?.replace("\n", "")?.replace("\r", "")?.take(60)?.ifBlank { "العراق" } ?: "العراق"
        val currencyCode = validateCurrencyCode(values[KEY_CURRENCY])
        if (name.isBlank() || stage == null) null else SchoolProfile(name, stage, country, currencyCode)
    }

    fun save(profile: SchoolProfile) {
        val cleanName = profile.name.trim()
        require(cleanName.isNotBlank()) { "اسم المدرسة مطلوب" }
        val cleanCountry = profile.country.trim().replace("\n", "").replace("\r", "").take(60).ifBlank { "العراق" }
        val cleanCurrency = validateCurrencyCode(profile.currencyCode)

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

                stmt.setString(1, KEY_COUNTRY)
                stmt.setString(2, cleanCountry)
                stmt.executeUpdate()

                stmt.setString(1, KEY_CURRENCY)
                stmt.setString(2, cleanCurrency)
                stmt.executeUpdate()
            }
        }
    }

    fun gradesFor(stage: SchoolStage): List<String> = when (stage) {
        SchoolStage.PRIMARY -> listOf(
            com.schoolsystem.app.core.i18n.I18n.t("grade_primary_1"),
            com.schoolsystem.app.core.i18n.I18n.t("grade_primary_2"),
            com.schoolsystem.app.core.i18n.I18n.t("grade_primary_3"),
            com.schoolsystem.app.core.i18n.I18n.t("grade_primary_4"),
            com.schoolsystem.app.core.i18n.I18n.t("grade_primary_5"),
            com.schoolsystem.app.core.i18n.I18n.t("grade_primary_6")
        )
        SchoolStage.INTERMEDIATE -> listOf(
            com.schoolsystem.app.core.i18n.I18n.t("grade_middle_1"),
            com.schoolsystem.app.core.i18n.I18n.t("grade_middle_2"),
            com.schoolsystem.app.core.i18n.I18n.t("grade_middle_3")
        )
        SchoolStage.SECONDARY -> listOf(
            com.schoolsystem.app.core.i18n.I18n.t("grade_middle_1"),
            com.schoolsystem.app.core.i18n.I18n.t("grade_middle_2"),
            com.schoolsystem.app.core.i18n.I18n.t("grade_middle_3"),
            com.schoolsystem.app.core.i18n.I18n.t("grade_sci_4"),
            com.schoolsystem.app.core.i18n.I18n.t("grade_lit_4"),
            com.schoolsystem.app.core.i18n.I18n.t("grade_sci_5"),
            com.schoolsystem.app.core.i18n.I18n.t("grade_lit_5"),
            com.schoolsystem.app.core.i18n.I18n.t("grade_sci_6"),
            com.schoolsystem.app.core.i18n.I18n.t("grade_lit_6")
        )
    }

    fun matchesStudent(stage: SchoolStage, studentStage: String, studentGrade: String): Boolean {
        if (studentStage != stage.dbStage) return false
        if (stage == SchoolStage.INTERMEDIATE) {
            return studentGrade.contains("متوسط") ||
                studentGrade.trim() in setOf("الأول", "الثاني", "الثالث", "1st Intermediate", "2nd Intermediate", "3rd Intermediate")
        }
        return true
    }
}
