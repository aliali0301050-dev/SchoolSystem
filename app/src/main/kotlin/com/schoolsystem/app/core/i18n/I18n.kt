package com.schoolsystem.app.core.i18n

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.LayoutDirection
import com.schoolsystem.app.core.config.AppConfig
import java.io.File
import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.Files

enum class Language(val code: String, val displayName: String, val isRtl: Boolean) {
    ARABIC("ar", "العربية", true),
    ENGLISH("en", "English", false),
    PERSIAN("fa", "فارسی", true),
    TURKISH("tr", "Türkçe", false),
    KURDISH("ku", "کوردی", true),
    FRENCH("fr", "Français", false),
    GERMAN("de", "Deutsch", false),
    SPANISH("es", "Español", false);

    companion object {
        fun fromCode(code: String): Language =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ARABIC
    }
}

object I18n {
    private var activeLanguageState by mutableStateOf(Language.ARABIC)
    private val dictionaries = mutableMapOf<String, Map<String, String>>()
    private val settingsFile = AppConfig.dataDirectory.resolve("settings.json").toFile()
    private val externalLocalesDir = AppConfig.dataDirectory.resolve("locales").toFile()

    val currentLanguage: Language get() = activeLanguageState

    val isRtl: Boolean get() = activeLanguageState.isRtl

    val layoutDirection: LayoutDirection
        get() = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    init {
        loadSettingsAndLocales()
    }

    private fun loadSettingsAndLocales() {
        val savedCode = loadSavedLanguageCode()
        val lang = Language.fromCode(savedCode)
        activeLanguageState = lang
        ensureLoaded(Language.ARABIC.code)
        ensureLoaded(lang.code)
    }

    private fun loadSavedLanguageCode(): String {
        return try {
            if (settingsFile.exists()) {
                val json = settingsFile.readText(UTF_8)
                extractJsonValue(json, "language") ?: "ar"
            } else {
                "ar"
            }
        } catch (_: Exception) {
            "ar"
        }
    }

    fun setLanguage(language: Language) {
        activeLanguageState = language
        ensureLoaded(Language.ARABIC.code)
        ensureLoaded(language.code)
        saveSettings(language.code)
    }

    fun t(key: String, vararg args: Any): String {
        val currentDict = getOrLoadDict(activeLanguageState.code)
        var value = currentDict[key]

        // Fallback to Arabic dictionary if key is missing in target language
        if (value.isNullOrBlank() && activeLanguageState != Language.ARABIC) {
            val arDict = getOrLoadDict(Language.ARABIC.code)
            value = arDict[key]
        }

        val raw = value?.takeIf { it.isNotBlank() } ?: key
        if (args.isEmpty()) return raw

        var formatted = raw
        args.forEachIndexed { index, arg ->
            formatted = formatted.replace("{$index}", arg.toString())
        }
        return formatted
    }

    private fun getOrLoadDict(code: String): Map<String, String> {
        return dictionaries[code] ?: run {
            ensureLoaded(code)
            dictionaries[code] ?: emptyMap()
        }
    }

    private fun ensureLoaded(code: String) {
        if (dictionaries.containsKey(code)) return
        val map = mutableMapOf<String, String>()

        // 1. Load bundled dictionary from JAR resources
        try {
            val resourcePath = "/locales/$code.json"
            val stream = I18n::class.java.getResourceAsStream(resourcePath)
            if (stream != null) {
                val json = String(stream.readBytes(), UTF_8)
                map.putAll(parseSimpleJsonMap(json))
            }
        } catch (_: Exception) {}

        // 2. Load external override from data/locales directory (Extensibility without reinstallation)
        try {
            if (externalLocalesDir.exists()) {
                val extFile = File(externalLocalesDir, "$code.json")
                if (extFile.exists()) {
                    val json = extFile.readText(UTF_8)
                    map.putAll(parseSimpleJsonMap(json))
                }
            }
        } catch (_: Exception) {}

        dictionaries[code] = map
    }

    private fun saveSettings(langCode: String) {
        try {
            AppConfig.dataDirectory.toFile().mkdirs()
            val json = "{\n  \"language\": \"$langCode\"\n}"
            settingsFile.writeText(json, UTF_8)
        } catch (_: Exception) {}
    }

    fun initialize() {
        loadSettingsAndLocales()
    }

    private fun parseSimpleJsonMap(json: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        val regex = Regex("\"([^\"]+)\"\\s*:\\s*\"((?:\\\\\"|[^\"])*)\"")
        regex.findAll(json).forEach { match ->
            val key = match.groupValues[1]
            val value = match.groupValues[2]
                .replace("\\\\", "\\")
                .replace("\\\"", "\"")
                .replace("\\n", "\n")
                .replace("\\r", "\r")
                .replace("\\t", "\t")
            result[key] = value
        }
        return result
    }

    private fun extractJsonValue(json: String, key: String): String? {
        val regex = Regex("\"$key\"\\s*:\\s*\"([^\"]+)\"")
        return regex.find(json)?.groupValues?.get(1)
    }
}
