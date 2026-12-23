package com.schoolsystem.app.designsystem.components

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class NotificationType {
    SUCCESS, ERROR, WARNING, INFO
}

data class NotificationMessage(
    val id: Long = System.currentTimeMillis(),
    val message: String,
    val type: NotificationType = NotificationType.INFO
)

object NotificationManager {
    private val _notifications = MutableStateFlow<List<NotificationMessage>>(emptyList())
    val notifications: StateFlow<List<NotificationMessage>> = _notifications.asStateFlow()

    fun showSuccess(message: String) {
        show(message, NotificationType.SUCCESS)
    }

    fun showError(message: String) {
        show(message, NotificationType.ERROR)
    }

    fun showWarning(message: String) {
        show(message, NotificationType.WARNING)
    }

    fun showInfo(message: String) {
        show(message, NotificationType.INFO)
    }

    private fun show(message: String, type: NotificationType) {
        val item = NotificationMessage(message = message, type = type)
        _notifications.update { current -> current + item }
    }

    fun dismiss(id: Long) {
        _notifications.update { current -> current.filterNot { it.id == id } }
    }
}
