package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.CleanCard
import com.example.ui.components.CurrencyPickerSheet
import com.example.ui.components.CurrencySelectorField
import com.example.ui.i18n.LocalAppStrings

@Composable
fun OnboardingScreen(
    initialLanguage: String,
    initialCurrency: String,
    initialIncome: Double,
    onLanguageSelected: (String) -> Unit,
    onComplete: (language: String, currency: String, monthlyIncome: Double) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedLang by remember(initialLanguage) { mutableStateOf(initialLanguage) }
    var selectedCurrency by remember(initialCurrency) { mutableStateOf(initialCurrency) }
    var showCurrencyPicker by remember { mutableStateOf(false) }
    var incomeText by remember { mutableStateOf(initialIncome.toInt().toString()) }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_calm_finance_1798383956650)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            AsyncImage(
                model = R.drawable.img_hero_calm_finance_1798383956650,
                contentDescription = strings.appName,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(24.dp))
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.onboardingTagline,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.onboardingTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = strings.onboardingSubtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            CleanCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.onboardingLanguageLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedLang == "fr",
                                onClick = {
                                    selectedLang = "fr"
                                    onLanguageSelected("fr")
                                },
                                label = { Text("Français") },
                                modifier = Modifier.testTag("lang_fr_chip")
                            )
                            FilterChip(
                                selected = selectedLang == "en",
                                onClick = {
                                    selectedLang = "en"
                                    onLanguageSelected("en")
                                },
                                label = { Text("English") },
                                modifier = Modifier.testTag("lang_en_chip")
                            )
                            FilterChip(
                                selected = selectedLang == "es",
                                onClick = {
                                    selectedLang = "es"
                                    onLanguageSelected("es")
                                },
                                label = { Text("Español") },
                                modifier = Modifier.testTag("lang_es_chip")
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = strings.onboardingCurrencyLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        CurrencySelectorField(
                            selectedCode = selectedCurrency,
                            language = selectedLang,
                            onClick = { showCurrencyPicker = true }
                        )
                    }

                    OutlinedTextField(
                        value = incomeText,
                        onValueChange = { value ->
                            incomeText = value.filter { it.isDigit() || it == '.' || it == ',' }
                        },
                        label = { Text(strings.onboardingIncomeLabel) },
                        suffix = { Text(selectedCurrency) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("onboarding_income_input")
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = strings.onboardingLocalNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }

            Button(
                onClick = {
                    val parsed = incomeText.replace(',', '.').toDoubleOrNull() ?: initialIncome
                    onComplete(selectedLang, selectedCurrency, parsed.coerceAtLeast(0.0))
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_start_button")
            ) {
                Text(
                    text = strings.onboardingStartCta,
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(Modifier.padding(start = 8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null
                )
            }
        }
    }

    if (showCurrencyPicker) {
        CurrencyPickerSheet(
            selectedCode = selectedCurrency,
            language = selectedLang,
            onSelect = { selectedCurrency = it },
            onDismiss = { showCurrencyPicker = false }
        )
    }
}
