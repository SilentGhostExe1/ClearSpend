package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import com.example.BuildConfig
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.UserPreferences
import com.example.ui.components.CleanCard
import com.example.ui.components.CurrencyPickerSheet
import com.example.ui.components.CurrencySelectorField
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalSemanticColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    preferences: UserPreferences,
    userDisplayName: String,
    userEmail: String,
    onSetLanguage: (String) -> Unit,
    onSetCurrency: (String) -> Unit,
    onSetThemeMode: (String) -> Unit,
    onSetMonthlyIncome: (Double) -> Unit,
    onResetDemo: () -> Unit,
    onClearTransactions: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val semantics = LocalSemanticColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var incomeText by remember(preferences.monthlyIncome) {
        val inc = preferences.monthlyIncome
        mutableStateOf(if (inc % 1.0 == 0.0) inc.toLong().toString() else inc.toString())
    }
    var showCurrencyPicker by remember { mutableStateOf(false) }
    var openHelpPage by remember { mutableStateOf<HelpPage?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Connected Google Account Card + Sign Out
            CleanCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = strings.settingsAccountTitle,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userDisplayName.ifBlank { strings.settingsSignedInFallback },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (userEmail.isNotBlank()) {
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onSignOut()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp).testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(strings.settingsSignOut)
                    }
                }
            }

            // Language
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.settingsLanguage, style = MaterialTheme.typography.titleSmall)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = preferences.language == "fr",
                        onClick = { onSetLanguage("fr") },
                        shape = SegmentedButtonDefaults.itemShape(0, 3),
                        modifier = Modifier.testTag("settings_lang_fr")
                    ) { Text("Français", maxLines = 1) }
                    SegmentedButton(
                        selected = preferences.language == "en",
                        onClick = { onSetLanguage("en") },
                        shape = SegmentedButtonDefaults.itemShape(1, 3),
                        modifier = Modifier.testTag("settings_lang_en")
                    ) { Text("English", maxLines = 1) }
                    SegmentedButton(
                        selected = preferences.language == "es",
                        onClick = { onSetLanguage("es") },
                        shape = SegmentedButtonDefaults.itemShape(2, 3),
                        modifier = Modifier.testTag("settings_lang_es")
                    ) { Text("Español", maxLines = 1) }
                }
            }

            // Currency
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.settingsCurrency, style = MaterialTheme.typography.titleSmall)
                CurrencySelectorField(
                    selectedCode = preferences.currency,
                    language = preferences.language,
                    onClick = { showCurrencyPicker = true }
                )
            }

            // Theme
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.settingsTheme, style = MaterialTheme.typography.titleSmall)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        "system" to strings.themeSystem,
                        "light" to strings.themeLight,
                        "dark" to strings.themeDark
                    ).forEachIndexed { idx, (mode, label) ->
                        SegmentedButton(
                            selected = preferences.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(idx, 3)
                        ) { Text(label) }
                    }
                }
            }

            // Monthly Income
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = incomeText,
                    onValueChange = { v -> incomeText = v.filter { it.isDigit() || it == '.' || it == ',' } },
                    label = { Text(strings.settingsIncome) },
                    suffix = { Text(preferences.currency) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        incomeText.replace(',', '.').toDoubleOrNull()?.let { onSetMonthlyIncome(it) }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.padding(top = 6.dp).height(52.dp)
                ) { Text(strings.saveAction) }
            }

            // Help Center (3 dedicated Help pages)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.settingsHelpSectionTitle, style = MaterialTheme.typography.titleSmall)
                CleanCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        HelpLinkRow(
                            icon = Icons.Rounded.RocketLaunch,
                            title = strings.helpPage1Title,
                            subtitle = strings.helpPage1Subtitle,
                            testTag = "help_row_quickstart",
                            onClick = { openHelpPage = HelpPage.QUICK_START }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = semantics.cardBorder.copy(alpha = 0.7f)
                        )
                        HelpLinkRow(
                            icon = Icons.Rounded.AutoAwesome,
                            title = strings.helpPage2Title,
                            subtitle = strings.helpPage2Subtitle,
                            testTag = "help_row_tips",
                            onClick = { openHelpPage = HelpPage.BUDGET_AI_TIPS }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = semantics.cardBorder.copy(alpha = 0.7f)
                        )
                        HelpLinkRow(
                            icon = Icons.Rounded.HelpOutline,
                            title = strings.helpPage3Title,
                            subtitle = strings.helpPage3Subtitle,
                            testTag = "help_row_faq",
                            onClick = { openHelpPage = HelpPage.FAQ_PRIVACY }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = semantics.cardBorder.copy(alpha = 0.7f)
                        )
                        val contactTitle = when (preferences.language) {
                            "en" -> "Contact & Support"
                            "es" -> "Contacto y soporte"
                            else -> "Contact & Support"
                        }
                        HelpLinkRow(
                            icon = Icons.Rounded.Email,
                            title = contactTitle,
                            subtitle = "support.clearspend@gmail.com",
                            testTag = "settings_contact_support",
                            onClick = {
                                runCatching {
                                    val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                        data = Uri.parse("mailto:support.clearspend@gmail.com")
                                        putExtra(Intent.EXTRA_SUBJECT, "ClearSpend v${BuildConfig.VERSION_NAME}")
                                    }
                                    context.startActivity(mailIntent)
                                }
                            }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = semantics.cardBorder.copy(alpha = 0.7f)
                        )
                        val webTitle = when (preferences.language) {
                            "en" -> "Website & Full Guide"
                            "es" -> "Sitio web y guía completa"
                            else -> "Site web & Guide complet"
                        }
                        HelpLinkRow(
                            icon = Icons.Rounded.Public,
                            title = webTitle,
                            subtitle = "silentghostexe1.github.io/ClearSpend",
                            testTag = "settings_website_link",
                            onClick = {
                                runCatching {
                                    val webIntent = Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://silentghostexe1.github.io/ClearSpend/guide.html")
                                    )
                                    context.startActivity(webIntent)
                                }
                            }
                        )
                    }
                }
            }

            // Storage & AI Status
            CleanCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(strings.settingsStatusTitle, style = MaterialTheme.typography.titleSmall)
                    Text(
                        strings.settingsLocalStorageDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        strings.settingsAiStatusDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedButton(
                onClick = { showResetConfirm = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_reset_button")
            ) { Text(strings.settingsResetDemo) }

            TextButton(
                onClick = { showClearConfirm = true },
                modifier = Modifier.fillMaxWidth().testTag("settings_clear_button")
            ) {
                Text(strings.settingsClearTransactions, color = MaterialTheme.colorScheme.error)
            }

            HorizontalDivider(color = semantics.cardBorder.copy(alpha = 0.7f))

            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = strings.copyrightNotice,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.testTag("copyright_notice")
                )
                val versionPrefix = if (preferences.language == "es") "Versión" else "Version"
                Text(
                    text = "$versionPrefix ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("app_version_label")
                )
            }
        }
    }

    if (showCurrencyPicker) {
        CurrencyPickerSheet(
            selectedCode = preferences.currency,
            language = preferences.language,
            onSelect = onSetCurrency,
            onDismiss = { showCurrencyPicker = false }
        )
    }

    openHelpPage?.let { page ->
        HelpPageSheet(
            page = page,
            language = preferences.language,
            currency = preferences.currency,
            onBack = { openHelpPage = null }
        )
    }

    if (showClearConfirm) {
        val (title, body, confirm) = when (preferences.language) {
            "en" -> Triple(
                "Clear all transactions?",
                "This permanently removes all your logged income and expenses. Your categories and settings stay intact.",
                "Clear"
            )
            "es" -> Triple(
                "¿Borrar todos los movimientos?",
                "Esto eliminará permanentemente todos tus gastos e ingresos registrados. Tus categorías y ajustes se mantendrán.",
                "Borrar"
            )
            else -> Triple(
                "Effacer toutes les opérations ?",
                "Cela supprime définitivement toutes vos dépenses et revenus enregistrés. Vos catégories et réglages restent intacts.",
                "Effacer"
            )
        }
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(title) },
            text = { Text(body) },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearTransactions()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("confirm_clear_transactions")
                ) { Text(confirm) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text(strings.cancelAction) }
            }
        )
    }

    if (showResetConfirm) {
        val (title, body, confirm) = when (preferences.language) {
            "en" -> Triple(
                "Restore starter data?",
                "This resets your categories, goals, and transactions back to the starter baseline.",
                "Restore"
            )
            "es" -> Triple(
                "¿Restaurar datos iniciales?",
                "Esto restablece tus categorías, metas y movimientos al estado inicial.",
                "Restaurar"
            )
            else -> Triple(
                "Réinitialiser les données ?",
                "Cela remet vos catégories, objectifs et opérations à l'état de départ.",
                "Réinitialiser"
            )
        }
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(title) },
            text = { Text(body) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetDemo()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("confirm_reset_data")
                ) { Text(confirm) }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text(strings.cancelAction) }
            }
        )
    }
}

@Composable
private fun HelpLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
