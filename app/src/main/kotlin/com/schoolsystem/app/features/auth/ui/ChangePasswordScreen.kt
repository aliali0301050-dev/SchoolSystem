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
            SectionCard("تغيير كلمة المرور", subtitle = "يجب تغييرها قبل استخدام النظام (8 أحرف على الأقل)") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PasswordEntry("كلمة المرور الحالية", current, { current = it })
                    PasswordEntry("كلمة المرور الجديدة", next, { next = it })
                    PasswordEntry("تأكيد كلمة المرور الجديدة", confirm, { confirm = it })
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(
                        enabled = !busy && current.isNotEmpty() && next.isNotEmpty() && confirm.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            if (next != confirm) {
                                error = "كلمتا المرور غير متطابقتين"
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
                                        NotificationManager.showSuccess("تم التغيير، سجّل الدخول بكلمة المرور الجديدة")
                                        onDone()
                                    } else {
                                        error = "كلمة المرور الحالية غير صحيحة"
                                    }
                                } catch (cancellation: CancellationException) {
                                    throw cancellation
                                } catch (exception: Exception) {
                                    error = exception.message ?: "تعذر تغيير كلمة المرور"
                                } finally {
                                    busy = false
                                }
                            }
                        }
                    ) { Text(if (busy) "جارٍ الحفظ…" else "حفظ") }
                    TextButton(onClick = onCancel, enabled = !busy) { Text("إلغاء وتسجيل الخروج") }
                }
            }
        }
    }
}
