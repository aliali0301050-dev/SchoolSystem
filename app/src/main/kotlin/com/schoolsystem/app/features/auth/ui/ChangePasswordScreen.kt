package com.schoolsystem.app.features.auth.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.schoolsystem.app.features.auth.domain.AuthService
import com.schoolsystem.app.designsystem.components.PasswordEntry
import com.schoolsystem.app.designsystem.components.SectionCard
import com.schoolsystem.app.designsystem.components.NotificationManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ChangePasswordScreen(
    authService: AuthService,
    username: String,
    onDone: () -> Unit,
    onCancel: () -> Unit
) {
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(Modifier.verticalScroll(rememberScrollState()).padding(24.dp).widthIn(max = 460.dp)) {
            SectionCard(com.schoolsystem.app.core.i18n.I18n.t("change_password"), subtitle = com.schoolsystem.app.core.i18n.I18n.t("change_password_hint")) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PasswordEntry(com.schoolsystem.app.core.i18n.I18n.t("current_password"), current, { current = it })
                    PasswordEntry(com.schoolsystem.app.core.i18n.I18n.t("new_password"), next, { next = it })
                    PasswordEntry(com.schoolsystem.app.core.i18n.I18n.t("confirm_new_password"), confirm, { confirm = it })
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(
                        enabled = !busy && current.isNotEmpty() && next.isNotEmpty() && confirm.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            if (next != confirm) {
                                error = com.schoolsystem.app.core.i18n.I18n.t("passwords_dont_match")
                                return@Button
                            }
                            busy = true
                            error = null
                            scope.launch {
                                try {
                                    val changed = withContext(Dispatchers.Default) {
                                        authService.changePassword(username, current, next)
                                    }
                                    if (changed) {
                                        NotificationManager.showSuccess(com.schoolsystem.app.core.i18n.I18n.t("password_changed_success"))
                                        onDone()
                                    } else {
                                        error = com.schoolsystem.app.core.i18n.I18n.t("current_password_incorrect")
                                    }
                                } catch (cancellation: CancellationException) {
                                    throw cancellation
                                } catch (exception: Exception) {
                                    error = exception.message ?: com.schoolsystem.app.core.i18n.I18n.t("error_reset_password")
                                } finally {
                                    busy = false
                                }
                            }
                        }
                    ) { Text(if (busy) com.schoolsystem.app.core.i18n.I18n.t("saving") else com.schoolsystem.app.core.i18n.I18n.t("save")) }
                    TextButton(onClick = onCancel, enabled = !busy) { Text(com.schoolsystem.app.core.i18n.I18n.t("cancel_and_logout")) }
                }
            }
        }
    }
}
