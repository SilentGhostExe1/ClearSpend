package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.remote.FsInsight
import com.example.ui.components.AiSampleNoticeBanner
import com.example.ui.components.AiSparkleBadge
import com.example.ui.components.CleanCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.model.Formatters
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.ClairBudgetUiState

@Composable
fun InsightsScreen(
    state: ClairBudgetUiState,
    onRefreshInsights: () -> Unit,
    onSendCoachMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onOpenBudget: () -> Unit
) {
    val strings = LocalAppStrings.current
    val semantics = LocalSemanticColors.current
    val currency = state.preferences.currency
    val language = state.preferences.language
    var coachInput by remember { mutableStateOf("") }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_insights_1798383957967)
    } else null

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.insightsTitle,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = strings.insightsSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledIconButton(
                        onClick = onRefreshInsights,
                        enabled = !state.isAnalyzingInsights,
                        modifier = Modifier.testTag("refresh_insights_button")
                    ) {
                        if (state.isAnalyzingInsights) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(imageVector = Icons.Rounded.Refresh, contentDescription = strings.refreshAnalysis)
                        }
                    }
                }
            }

            // Show transparent AI error card with retry if live Gemini call failed
            state.aiError?.let { err ->
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = semantics.dangerContainer,
                        border = BorderStroke(1.dp, semantics.danger.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().testTag("ai_error_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = semantics.onDangerContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.aiErrorTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = semantics.onDangerContainer
                                )
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantics.onDangerContainer
                                )
                            }
                            TextButton(onClick = onRefreshInsights) {
                                Text(strings.retryAction, color = semantics.onDangerContainer)
                            }
                        }
                    }
                }
            }

            if (!state.isLiveGeminiEnabled) {
                item {
                    AiSampleNoticeBanner()
                }
            }

            if (state.insights.isEmpty()) {
                item {
                    CleanCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AsyncImage(
                                model = R.drawable.img_empty_insights_1798383957967,
                                contentDescription = strings.emptyInsightsTitle,
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .aspectRatio(4f / 3f)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Text(strings.emptyInsightsTitle, style = MaterialTheme.typography.titleMedium)
                            Text(
                                strings.emptyInsightsHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(state.insights, key = { "insight_${it.id}" }) { insight ->
                    InsightCard(
                        insight = insight,
                        currency = currency,
                        language = language,
                        isLive = state.isLiveGeminiEnabled,
                        onAction = onOpenBudget
                    )
                }
            }

            // AI Coach Thread
            item {
                Spacer(Modifier.height(6.dp))
                CleanCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = strings.coachTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = strings.coachSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (state.chatMessages.isNotEmpty()) {
                                IconButton(
                                    onClick = onClearChat,
                                    modifier = Modifier.testTag("clear_coach_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = strings.coachClear,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Suggested prompt chips
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(strings.coachPrompt1, strings.coachPrompt2, strings.coachPrompt3).forEachIndexed { idx, prompt ->
                                AssistChip(
                                    onClick = { onSendCoachMessage(prompt) },
                                    label = { Text(prompt, style = MaterialTheme.typography.labelMedium) },
                                    modifier = Modifier.testTag("coach_prompt_chip_$idx")
                                )
                            }
                        }

                        // Messages
                        state.chatMessages.forEach { msg ->
                            val isUser = msg.role == "user"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.widthIn(max = 300.dp)
                                ) {
                                    Text(
                                        text = msg.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }

                        if (state.isCoachReplying) {
                            val streaming = state.coachStreamingReply
                            if (!streaming.isNullOrBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Start
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.widthIn(max = 300.dp)
                                    ) {
                                        Text(
                                            text = streaming,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text(
                                        text = strings.analyzing,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Input Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val sampleSave = Formatters.formatCompactMoney(
                                150.0,
                                state.preferences.currency,
                                state.preferences.language
                            )
                            val dynamicCoachHint = when (state.preferences.language) {
                                "en" -> "e.g., How can I save $sampleSave?"
                                "es" -> "Ej.: ¿Cómo ahorro $sampleSave?"
                                else -> "Ex : Comment économiser $sampleSave ?"
                            }
                            OutlinedTextField(
                                value = coachInput,
                                onValueChange = { coachInput = it },
                                placeholder = { Text(dynamicCoachHint) },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f).testTag("coach_input")
                            )
                            FilledIconButton(
                                onClick = {
                                    if (coachInput.isNotBlank()) {
                                        onSendCoachMessage(coachInput)
                                        coachInput = ""
                                    }
                                },
                                enabled = coachInput.isNotBlank() && !state.isCoachReplying,
                                modifier = Modifier.size(48.dp).testTag("coach_send_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = strings.coachSend
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightCard(
    insight: FsInsight,
    currency: String,
    language: String,
    isLive: Boolean,
    onAction: () -> Unit
) {
    val strings = LocalAppStrings.current
    val semantics = LocalSemanticColors.current

    val (badgeLabel, badgeBg, badgeFg) = when (insight.severity) {
        "warning" -> Triple(strings.severityWarning, semantics.dangerContainer, semantics.onDangerContainer)
        "positive" -> Triple(strings.severityPositive, semantics.positiveContainer, semantics.onPositiveContainer)
        else -> Triple(strings.severityOpportunity, semantics.warningContainer, semantics.onWarningContainer)
    }

    CleanCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (insight.severity == "warning") semantics.danger.copy(alpha = 0.3f) else semantics.cardBorder
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = CircleShape, color = badgeBg) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeFg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                AiSparkleBadge(label = if (isLive) strings.aiBadgeLive else strings.aiBadgeSample)
            }
            Text(
                text = when (language) {
                    "fr" -> insight.titleFr
                    "es" -> insight.titleEs.ifBlank { insight.titleEn }
                    else -> insight.titleEn
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = when (language) {
                    "fr" -> insight.summaryFr
                    "es" -> insight.summaryEs.ifBlank { insight.summaryEn }
                    else -> insight.summaryEn
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (insight.estimatedSavings > 0.0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                    ) {
                        Text(
                            text = "${strings.estSavingsPrefix} ${Formatters.formatCompactMoney(insight.estimatedSavings, currency, language)}${strings.perMonthShort}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                TextButton(onClick = onAction) {
                    Text(
                        when (language) {
                            "fr" -> insight.actionLabelFr
                            "es" -> insight.actionLabelEs.ifBlank { insight.actionLabelEn }
                            else -> insight.actionLabelEn
                        }
                    )
                }
            }
        }
    }
}
