package com.schoolsystem.app.core.update

import java.net.HttpURLConnection
import java.net.URL
import java.awt.Desktop
import java.net.URI

data class UpdateResult(
    val hasUpdate: Boolean,
    val currentVersion: String,
    val latestVersion: String,
    val releaseUrl: String,
    val message: String
)

object UpdateChecker {
    private const val CURRENT_VERSION = "1.0.0"
    var githubOwner: String = "aliali0301050-dev"
    var githubRepo: String = "SchoolSystem"

    fun checkForUpdates(): UpdateResult {
        return try {
            val apiUrl = "https://api.github.com/repos/$githubOwner/$githubRepo/releases/latest"
            val connection = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "SchoolSystem-App")
                connectTimeout = 5000
                readTimeout = 5000
            }

            if (connection.responseCode == 200) {
                val responseText = connection.inputStream.bufferedReader().use { it.readText() }
                val tagName = extractJsonValue(responseText, "tag_name").removePrefix("v").trim()
                val htmlUrl = extractJsonValue(responseText, "html_url")

                if (isNewerVersion(tagName, CURRENT_VERSION)) {
                    UpdateResult(
                        hasUpdate = true,
                        currentVersion = CURRENT_VERSION,
                        latestVersion = tagName,
                        releaseUrl = htmlUrl.ifBlank { "https://github.com/$githubOwner/$githubRepo/releases" },
                        message = "يتوفر إصدار جديد ($tagName) على GitHub!"
                    )
                } else {
                    UpdateResult(
                        hasUpdate = false,
                        currentVersion = CURRENT_VERSION,
                        latestVersion = tagName,
                        releaseUrl = htmlUrl,
                        message = "أنت تستخدم أحدث إصدار من التطبيق ($CURRENT_VERSION)."
                    )
                }
            } else {
                UpdateResult(
                    hasUpdate = false,
                    currentVersion = CURRENT_VERSION,
                    latestVersion = CURRENT_VERSION,
                    releaseUrl = "https://github.com/$githubOwner/$githubRepo",
                    message = "لم يتم العثور على إصدارات سابقة أو المستودع خاص (كود الاستجابة: ${connection.responseCode})"
                )
            }
        } catch (e: Exception) {
            UpdateResult(
                hasUpdate = false,
                currentVersion = CURRENT_VERSION,
                latestVersion = CURRENT_VERSION,
                releaseUrl = "",
                message = "تعذر الاتصال بسيرفر GitHub للتحقق من التحديثات: ${e.message}"
            )
        }
    }

    fun openDownloadPage(url: String) {
        if (url.isNotBlank() && Desktop.isDesktopSupported()) {
            runCatching {
                Desktop.getDesktop().browse(URI(url))
            }
        }
    }

    private fun extractJsonValue(json: String, key: String): String {
        val pattern = "\"$key\"\\s*:\\s*\"([^\"]+)\"".toRegex()
        return pattern.find(json)?.groupValues?.get(1).orEmpty()
    }

    private fun isNewerVersion(latest: String, current: String): Boolean {
        val latestParts = latest.split(".").mapNotNull { it.toIntOrNull() }
        val currentParts = current.split(".").mapNotNull { it.toIntOrNull() }
        val maxLength = maxOf(latestParts.size, currentParts.size)

        for (i in 0 until maxLength) {
            val v1 = latestParts.getOrElse(i) { 0 }
            val v2 = currentParts.getOrElse(i) { 0 }
            if (v1 > v2) return true
            if (v1 < v2) return false
        }
        return false
    }
}
