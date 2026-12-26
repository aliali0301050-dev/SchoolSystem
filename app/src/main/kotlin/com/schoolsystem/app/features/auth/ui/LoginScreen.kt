package com.schoolsystem.app.features.auth.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LoginScreen(
    error: String?,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String, String) -> Result<Boolean>,
    onResetPassword: (String, String) -> Result<Boolean>,
    isLoading: Boolean = false
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var showRegisterDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showLangDropdown by remember { mutableStateOf(false) }

    val colors = MaterialTheme.colorScheme
    val activeLang = com.schoolsystem.app.core.i18n.I18n.currentLanguage

    fun submit() {
        if (!isLoading && username.isNotBlank() && password.isNotBlank()) {
            onLogin(username.trim(), password)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        colors.primaryContainer.copy(alpha = 0.28f),
                        colors.background,
                        colors.secondaryContainer.copy(alpha = 0.20f)
                    )
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxWidth()
                .height(560.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.8f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Brand Panel
                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF1E3A8A), Color(0xFF1D4ED8), Color(0xFF047857))
                            )
                        )
                        .verticalScroll(rememberScrollState())
                        .padding(26.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Column {
                            Text(
                                text = com.schoolsystem.app.core.i18n.I18n.t("brand_title"),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = com.schoolsystem.app.core.i18n.I18n.t("brand_subtitle"),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(
                            text = com.schoolsystem.app.core.i18n.I18n.t("brand_hero"),
                            style = MaterialTheme.typography.headlineSmall.copy(lineHeight = 36.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        FeatureHighlight(
                            icon = Icons.Outlined.Assessment,
                            title = com.schoolsystem.app.core.i18n.I18n.t("feature_reports_title"),
                            subtitle = com.schoolsystem.app.core.i18n.I18n.t("feature_reports_sub")
                        )
                        FeatureHighlight(
                            icon = Icons.Outlined.Security,
                            title = com.schoolsystem.app.core.i18n.I18n.t("feature_security_title"),
                            subtitle = com.schoolsystem.app.core.i18n.I18n.t("feature_security_sub")
                        )
                        FeatureHighlight(
                            icon = Icons.Outlined.VerifiedUser,
                            title = com.schoolsystem.app.core.i18n.I18n.t("feature_risk_title"),
                            subtitle = com.schoolsystem.app.core.i18n.I18n.t("feature_risk_sub")
                        )
                    }

                    Text(
                        text = com.schoolsystem.app.core.i18n.I18n.t("footer_safe_system"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }

                // Login Form Panel
                Column(
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = com.schoolsystem.app.core.i18n.I18n.t("login"),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = com.schoolsystem.app.core.i18n.I18n.t("login_prompt"),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Box {
                            OutlinedButton(
                                onClick = { showLangDropdown = true },
                                shape = RoundedCornerShape(20.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Language,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(activeLang.shortCode, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Outlined.ArrowDropDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showLangDropdown,
                                onDismissRequest = { showLangDropdown = false },
                                offset = DpOffset(0.dp, 6.dp)
                            ) {
                                com.schoolsystem.app.core.i18n.Language.entries.forEach { lang ->
                                    DropdownMenuItem(
                                        text = { Text(lang.displayName, fontWeight = FontWeight.Normal) },
                                        trailingIcon = {
                                            if (lang == activeLang) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = colors.primary
                                                )
                                            }
                                        },
                                        onClick = {
                                            com.schoolsystem.app.core.i18n.I18n.setLanguage(lang)
                                            showLangDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text(com.schoolsystem.app.core.i18n.I18n.t("username")) },
                        leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                        singleLine = true,
                        enabled = !isLoading,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.outlineVariant,
                            unfocusedContainerColor = colors.surfaceContainerLow
                        )
                    )

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(com.schoolsystem.app.core.i18n.I18n.t("password")) },
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = null
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        enabled = !isLoading,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.outlineVariant,
                            unfocusedContainerColor = colors.surfaceContainerLow
                        )
                    )

                    if (!error.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.errorContainer)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = error,
                                color = colors.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    Button(
                        onClick = { submit() },
                        enabled = !isLoading && username.isNotBlank() && password.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = colors.onPrimary,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Icon(Icons.AutoMirrored.Outlined.Login, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isLoading) com.schoolsystem.app.core.i18n.I18n.t("logging_in") else com.schoolsystem.app.core.i18n.I18n.t("login"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { showRegisterDialog = true }) {
                            Text(com.schoolsystem.app.core.i18n.I18n.t("new_account_question"))
                        }
                        TextButton(onClick = { showResetDialog = true }) {
                            Text(com.schoolsystem.app.core.i18n.I18n.t("reset_password"))
                        }
                    }
                }
            }
        }
    }

    if (showRegisterDialog) {
        RegisterDialog(
            onDismiss = { showRegisterDialog = false },
            onRegister = onRegister,
            onAutoLogin = onLogin
        )
    }

    if (showResetDialog) {
        ResetPasswordDialog(
            onDismiss = { showResetDialog = false },
            onReset = onResetPassword
        )
    }
}

@Composable
private fun RegisterDialog(
    onDismiss: () -> Unit,
    onRegister: (String, String, String, String) -> Result<Boolean>,
    onAutoLogin: (String, String) -> Unit
) {
    var regUsername by remember { mutableStateOf("") }
    var regFullName by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regRole by remember { mutableStateOf("TEACHER") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var successMsg by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val roles = listOf(
        "TEACHER" to com.schoolsystem.app.core.i18n.I18n.t("role_teacher"),
        "COUNSELOR" to com.schoolsystem.app.core.i18n.I18n.t("role_counselor"),
        "EXAM_COMMITTEE" to com.schoolsystem.app.core.i18n.I18n.t("role_exam_committee"),
        "STAFF" to com.schoolsystem.app.core.i18n.I18n.t("role_staff"),
        "ADMIN" to com.schoolsystem.app.core.i18n.I18n.t("role_admin")
    )

    var expandedRole by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(com.schoolsystem.app.core.i18n.I18n.t("create_new_account"), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = regUsername,
                    onValueChange = { regUsername = it },
                    label = { Text(com.schoolsystem.app.core.i18n.I18n.t("username")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = regFullName,
                    onValueChange = { regFullName = it },
                    label = { Text(com.schoolsystem.app.core.i18n.I18n.t("full_name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = regPassword,
                    onValueChange = { regPassword = it },
                    label = { Text(com.schoolsystem.app.core.i18n.I18n.t("password_min_8")) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Role Selector
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = roles.firstOrNull { it.first == regRole }?.second ?: regRole,
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        label = { Text(com.schoolsystem.app.core.i18n.I18n.t("job_role")) },
                        trailingIcon = {
                            Icon(Icons.Outlined.ArrowDropDown, contentDescription = com.schoolsystem.app.core.i18n.I18n.t("job_role"))
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledBorderColor = MaterialTheme.colorScheme.outline,
                            disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { expandedRole = true }
                    )
                    DropdownMenu(
                        expanded = expandedRole,
                        onDismissRequest = { expandedRole = false },
                        modifier = Modifier.widthIn(min = 280.dp, max = 340.dp)
                    ) {
                        roles.forEach { (code, label) ->
                            DropdownMenuItem(
                                text = { Text(label, fontWeight = if (code == regRole) FontWeight.Bold else FontWeight.Normal) },
                                trailingIcon = {
                                    if (code == regRole) {
                                        Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                    }
                                },
                                onClick = {
                                    regRole = code
                                    expandedRole = false
                                }
                            )
                        }
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    Text(text = errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                if (!successMsg.isNullOrBlank()) {
                    Text(text = successMsg!!, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (regUsername.isBlank() || regFullName.isBlank() || regPassword.length < 8) {
                        errorMsg = com.schoolsystem.app.core.i18n.I18n.t("error_fill_all_fields_pw_8")
                        return@Button
                    }
                    isSubmitting = true
                    errorMsg = null
                    onRegister(regUsername, regPassword, regFullName, regRole)
                        .onSuccess {
                            successMsg = com.schoolsystem.app.core.i18n.I18n.t("account_created_success")
                            isSubmitting = false
                            onDismiss()
                            onAutoLogin(regUsername, regPassword)
                        }
                        .onFailure {
                            errorMsg = it.message ?: com.schoolsystem.app.core.i18n.I18n.t("error_create_account")
                            isSubmitting = false
                        }
                },
                enabled = !isSubmitting
            ) {
                if (isSubmitting) CircularProgressIndicator(modifier = Modifier.size(18.dp))
                else Text(com.schoolsystem.app.core.i18n.I18n.t("create_account_btn"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(com.schoolsystem.app.core.i18n.I18n.t("close"))
            }
        }
    )
}

@Composable
private fun ResetPasswordDialog(
    onDismiss: () -> Unit,
    onReset: (String, String) -> Result<Boolean>
) {
    var username by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var successMsg by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(com.schoolsystem.app.core.i18n.I18n.t("reset_password"), fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = com.schoolsystem.app.core.i18n.I18n.t("reset_password_prompt"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text(com.schoolsystem.app.core.i18n.I18n.t("username")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text(com.schoolsystem.app.core.i18n.I18n.t("new_password_min_8")) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!errorMsg.isNullOrBlank()) {
                    Text(text = errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                if (!successMsg.isNullOrBlank()) {
                    Text(text = successMsg!!, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (username.isBlank() || newPassword.length < 8) {
                        errorMsg = com.schoolsystem.app.core.i18n.I18n.t("error_fill_all_fields_pw_8")
                        return@Button
                    }
                    isSubmitting = true
                    errorMsg = null
                    onReset(username, newPassword)
                        .onSuccess {
                            successMsg = com.schoolsystem.app.core.i18n.I18n.t("success_account_updated")
                            isSubmitting = false
                        }
                        .onFailure {
                            errorMsg = it.message ?: com.schoolsystem.app.core.i18n.I18n.t("error_reset_password")
                            isSubmitting = false
                        }
                },
                enabled = !isSubmitting
            ) {
                if (isSubmitting) CircularProgressIndicator(modifier = Modifier.size(18.dp))
                else Text(com.schoolsystem.app.core.i18n.I18n.t("update_password_btn"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(com.schoolsystem.app.core.i18n.I18n.t("close"))
            }
        }
    )
}

@Composable
private fun FeatureHighlight(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Color.White.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.80f)
            )
        }
    }
}
