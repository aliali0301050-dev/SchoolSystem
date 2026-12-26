package com.schoolsystem.app.features.auth.ui

import com.schoolsystem.app.core.i18n.I18n
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.schoolsystem.app.core.config.SchoolProfile
import com.schoolsystem.app.core.config.SchoolProfileStore
import com.schoolsystem.app.core.config.SchoolStage

@Composable
fun SchoolSetupScreen(
    initialProfile: SchoolProfile? = null,
    canCancel: Boolean = false,
    onSaved: (SchoolProfile) -> Unit,
    onCancel: () -> Unit = {}
) {
    var schoolName by remember(initialProfile) { mutableStateOf(initialProfile?.name ?: "") }
    var selectedStage by remember(initialProfile) { mutableStateOf(initialProfile?.stage ?: SchoolStage.PRIMARY) }
    var country by remember(initialProfile) { mutableStateOf(initialProfile?.country ?: "العراق") }
    var currencyCode by remember(initialProfile) { mutableStateOf(initialProfile?.currencyCode ?: "IQD") }
    var error by remember { mutableStateOf<String?>(null) }
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        colors.primaryContainer.copy(alpha = 0.25f),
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
                .widthIn(max = 620.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.85f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF1E3A8A), Color(0xFF1D4ED8), Color(0xFF047857))
                            )
                        )
                        .padding(horizontal = 28.dp, vertical = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column {
                        Text(
                            text = com.schoolsystem.app.core.i18n.I18n.t("setup_school_profile"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = com.schoolsystem.app.core.i18n.I18n.t("setup_school_hint"),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }

                Column(
                    modifier = Modifier.padding(28.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    OutlinedTextField(
                        value = schoolName,
                        onValueChange = {
                            schoolName = it
                            if (error != null) error = null
                        },
                        label = { Text(com.schoolsystem.app.core.i18n.I18n.t("school_name")) },
                        placeholder = { Text(I18n.t("set2_school_example")) },
                        leadingIcon = { Icon(Icons.Outlined.School, contentDescription = null) },
                        singleLine = true,
                        isError = error != null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.outlineVariant,
                            unfocusedContainerColor = colors.surfaceContainerLow
                        )
                    )

                    OutlinedTextField(
                        value = country,
                        onValueChange = {
                            country = it.replace("\n", "").replace("\r", "").take(60)
                            if (error != null) error = null
                        },
                        label = { Text(com.schoolsystem.app.core.i18n.I18n.t("school_country")) },
                        placeholder = { Text("العراق") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.outlineVariant,
                            unfocusedContainerColor = colors.surfaceContainerLow
                        )
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = com.schoolsystem.app.core.i18n.I18n.t("school_currency"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SchoolProfileStore.supportedCurrencies.forEach { curr ->
                                val selected = currencyCode == curr
                                Surface(
                                    onClick = { currencyCode = curr },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) colors.primaryContainer else colors.surfaceContainerLow,
                                    border = BorderStroke(1.dp, if (selected) colors.primary else colors.outlineVariant)
                                ) {
                                    Text(
                                        text = curr,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) colors.onPrimaryContainer else colors.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = com.schoolsystem.app.core.i18n.I18n.t("choose_school_stage_prompt"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSurface
                        )

                        SchoolStage.entries.forEach { stage ->
                            val selected = selectedStage == stage
                            val stageLabel = when (stage) {
                                SchoolStage.PRIMARY -> com.schoolsystem.app.core.i18n.I18n.t("stage_primary")
                                SchoolStage.INTERMEDIATE -> com.schoolsystem.app.core.i18n.I18n.t("stage_intermediate")
                                SchoolStage.SECONDARY -> com.schoolsystem.app.core.i18n.I18n.t("stage_secondary")
                            }
                            val stageSub = when (stage) {
                                SchoolStage.PRIMARY -> com.schoolsystem.app.core.i18n.I18n.t("stage_primary_sub")
                                SchoolStage.INTERMEDIATE -> com.schoolsystem.app.core.i18n.I18n.t("stage_intermediate_sub")
                                SchoolStage.SECONDARY -> com.schoolsystem.app.core.i18n.I18n.t("stage_secondary_sub")
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) colors.primaryContainer.copy(alpha = 0.45f) else colors.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) colors.primary else colors.outlineVariant.copy(alpha = 0.8f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedStage = stage }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = { selectedStage = stage }
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.MenuBook,
                                        contentDescription = null,
                                        tint = if (selected) colors.primary else colors.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stageLabel,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onSurface
                                        )
                                        Text(
                                            text = stageSub,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurfaceVariant
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            tint = colors.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!error.isNullOrBlank()) {
                        Text(
                            text = error!!,
                            color = colors.error,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                val trimmed = schoolName.trim()
                                val cleanCountry = country.trim().replace("\n", "").replace("\r", "").take(60).ifBlank { "العراق" }
                                val cleanCurrency = SchoolProfileStore.validateCurrencyCode(currencyCode)
                                if (trimmed.isBlank()) {
                                    error = I18n.t("set2_name_required")
                                } else {
                                    onSaved(SchoolProfile(trimmed, selectedStage, cleanCountry, cleanCurrency))
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(com.schoolsystem.app.core.i18n.I18n.t("save_and_enter"), fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Outlined.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        if (canCancel) {
                            OutlinedButton(
                                onClick = onCancel,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(com.schoolsystem.app.core.i18n.I18n.t("cancel"), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
