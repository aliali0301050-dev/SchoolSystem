package com.schoolsystem.app.domain

import com.schoolsystem.app.core.i18n.I18n

object GradeMigration {
    private val legacyMap: Map<String, String> get() = mapOf(
        I18n.t("grade_primary_1") to "PRIMARY_1",
        I18n.t("grade_primary_2") to "PRIMARY_2",
        I18n.t("grade_primary_3") to "PRIMARY_3",
        I18n.t("grade_primary_4") to "PRIMARY_4",
        I18n.t("grade_primary_5") to "PRIMARY_5",
        I18n.t("grade_primary_6") to "PRIMARY_6",
        I18n.t("grade_middle_1") to "MIDDLE_1",
        I18n.t("grade_middle_2") to "MIDDLE_2",
        I18n.t("grade_middle_3") to "MIDDLE_3",
        I18n.t("grade_sci_4") to "SCI_4",
        I18n.t("grade_lit_4") to "LIT_4",
        I18n.t("grade_sci_5") to "SCI_5",
        I18n.t("grade_lit_5") to "LIT_5",
        I18n.t("grade_sci_6") to "SCI_6",
        I18n.t("grade_lit_6") to "LIT_6"
    )

    fun normalize(stored: String): String = legacyMap[stored.trim()] ?: stored
}
