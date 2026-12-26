package com.schoolsystem.app.core.i18n

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.LayoutDirection
import com.schoolsystem.app.core.config.AppConfig
import java.io.File
import java.nio.charset.StandardCharsets.UTF_8

enum class Language(val code: String, val shortCode: String, val displayName: String, val displayNameKey: String, val isRtl: Boolean) {
    ARABIC("ar", "AR", "العربية", "lang_arabic", true),
    ENGLISH("en", "EN", "English", "lang_english", false),
    KURDISH("ku", "KU", "کوردی", "lang_kurdish", true);

    val isAvailable: Boolean get() = I18n.hasDictionary(code)

    companion object {
        fun fromCode(code: String): Language {
            val matched = entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
            if (matched == null && !code.equals("ar", ignoreCase = true)) {
                System.err.println("⚠️ Unknown language code '$code', falling back to Arabic (ar).")
            }
            return matched ?: ARABIC
        }
    }
}

object I18n {
    private var activeLanguageState by mutableStateOf(Language.ARABIC)
    private val dictionaries = mutableMapOf<String, Map<String, String>>()
    private val settingsFile: File by lazy {
        AppConfig.dataDirectory.resolve("settings.json").toFile()
    }
    private val externalLocalesDir: File by lazy {
        AppConfig.dataDirectory.resolve("locales").toFile()
    }

    val currentLanguage: Language get() = activeLanguageState
    val isRtl: Boolean get() = activeLanguageState.isRtl

    val layoutDirection: LayoutDirection
        get() = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    init {
        loadSettingsAndLocales()
    }

    private fun loadSettingsAndLocales() {
        syncExternalLocales()
        val savedCode = loadSavedLanguageCode()
        val lang = Language.fromCode(savedCode)
        activeLanguageState = lang
        ensureLoaded(Language.ARABIC.code)
        ensureLoaded(lang.code)
    }

    private fun syncExternalLocales() {
        try {
            externalLocalesDir.mkdirs()
            Language.entries.forEach { lang ->
                val code = lang.code
                val extFile = File(externalLocalesDir, "$code.json")
                val stream = I18n::class.java.getResourceAsStream("/locales/$code.json")
                if (stream != null) {
                    val resourceBytes = stream.readBytes()
                    val resourceJson = String(resourceBytes, UTF_8)
                    val resourceVersion = readSchemaVersion(resourceJson).coerceAtLeast(1)

                    if (!extFile.exists()) {
                        extFile.writeBytes(resourceBytes)
                    } else {
                        val extJson = try { extFile.readText(UTF_8) } catch (_: Exception) { "" }
                        val extVersion = readSchemaVersion(extJson)
                        if (extVersion < resourceVersion) {
                            val backupFile = File(externalLocalesDir, "$code.json.bak-${System.currentTimeMillis()}")
                            try { extFile.copyTo(backupFile, overwrite = true) } catch (_: Exception) {}
                            extFile.writeBytes(resourceBytes)
                        }
                    }
                }
            }
        } catch (_: Exception) {}
    }

    private fun readSchemaVersion(json: String): Int {
        val regex = Regex("\"_schema_version\"\\s*:\\s*\"?(\\d+)\"?")
        val match = regex.find(json) ?: return 0
        return match.groupValues[1].toIntOrNull() ?: 0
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

    fun hasDictionary(code: String): Boolean {
        ensureLoaded(code)
        return dictionaries[code]?.isNotEmpty() == true
    }

    fun t(key: String, vararg args: Any, named: Map<String, Any> = emptyMap()): String {
        val currentDict = getOrLoadDict(activeLanguageState.code)
        var value = currentDict[key]

        if (value.isNullOrBlank() && activeLanguageState != Language.ARABIC) {
            val arDict = getOrLoadDict(Language.ARABIC.code)
            value = arDict[key]
        }

        val raw = value?.takeIf { it.isNotBlank() } ?: key
        if (args.isEmpty() && named.isEmpty()) return raw

        var formatted = raw
        args.forEachIndexed { index, arg ->
            formatted = formatted.replace("{$index}", arg.toString())
        }
        named.forEach { (name, v) ->
            formatted = formatted.replace("{$name}", v.toString())
        }
        return formatted
    }

    fun tPlural(key: String, count: Int, vararg args: Any): String {
        val category = pluralCategory(activeLanguageState.code, count)
        val candidates = listOf("${key}_$category", "${key}_other", key)
        val chosenKey = candidates.firstOrNull { hasKey(it) } ?: key
        return t(chosenKey, *args, named = mapOf("count" to count))
    }

    private fun hasKey(key: String): Boolean =
        getOrLoadDict(activeLanguageState.code).containsKey(key) ||
                getOrLoadDict(Language.ARABIC.code).containsKey(key)

    private fun pluralCategory(code: String, n: Int): String {
        return when (code) {
            "ar" -> when {
                n == 0 -> "zero"
                n == 1 -> "one"
                n == 2 -> "two"
                n in 3..10 -> "few"
                n in 11..99 -> "many"
                else -> "other"
            }
            "ku" -> if (n == 1) "one" else "other"
            else -> if (n == 1) "one" else "other"
        }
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

        try {
            val resourcePath = "/locales/$code.json"
            val stream = I18n::class.java.getResourceAsStream(resourcePath)
            if (stream != null) {
                val json = String(stream.readBytes(), UTF_8)
                map.putAll(parseSimpleJsonMap(json))
            }
        } catch (_: Exception) {}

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
            if (key == "_schema_version") return@forEach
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
