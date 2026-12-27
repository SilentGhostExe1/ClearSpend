package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.FsTransaction
import com.example.ui.components.AiSparkleBadge
import com.example.ui.components.CategoryProgressBar
import com.example.ui.components.CleanCard
import com.example.ui.components.PaceArcGauge
import com.example.ui.components.TransactionRowItem
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.model.CategoryVisuals
import com.example.ui.model.Formatters
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.ClairBudgetUiState
import java.util.Calendar

@Composable
fun HomeScreen(
    state: ClairBudgetUiState,
    onOpenSettings: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenTransactions: () -> Unit,
    onTransactionClick: (FsTransaction) -> Unit
) {
    val strings = LocalAppStrings.current
    val semantics = LocalSemanticColors.current
    val currency = state.preferences.currency
    val language = state.preferences.language
    val summary = state.summary
    val budgetMap = remember(state.budgets) { state.budgets.associateBy { it.id } }

    val greeting = remember(language) {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> strings.greetingMorning
            in 12..17 -> strings.greetingAfternoon
            else -> strings.greetingEvening
        }
    }

    val topInsight = state.insights.firstOrNull()
    val paceLabel = when {
        summary.paceRatio > 1f -> strings.paceOver
        summary.paceRatio >= 0.8f -> strings.paceCaution
        else -> strings.paceOnTrack
    }
    val paceColor = when {
        summary.paceRatio > 1f -> semantics.danger
        summary.paceRatio >= 0.8f -> semantics.warning
        else -> semantics.positive
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = Formatters.currentMonthLabel(language),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, semantics.cardBorder)
                        ) {
                            Text(
                                text = language.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = strings.settingsTitle,
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // Hero Safe-to-Spend Card
            item {
                val heroGradient = Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    )
                )
                CleanCard(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.fillMaxWidth().background(heroGradient).padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = paceColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = paceLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = paceColor,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = strings.safeToSpendLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = Formatters.formatMoney(summary.safeToSpend, currency, language),
                                    style = MaterialTheme.typography.displayMedium,
                                    color = if (summary.safeToSpend < 0) semantics.danger else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${strings.safePerDay.format(Formatters.formatCompactMoney(summary.safePerDay, currency, language))} · ${strings.daysLeftSuffix.format(summary.daysRemaining)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            PaceArcGauge(progress = summary.paceRatio, size = 90.dp, strokeWidth = 9.dp)
                        }
                    }
                }
            }

            // 3 Quick Stat Tiles
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMiniCard(
                        title = strings.statIncome,
                        amount = Formatters.formatCompactMoney(summary.totalIncome, currency, language),
                        icon = Icons.Rounded.ArrowDownward,
                        tint = semantics.positive,
                        modifier = Modifier.weight(1f)
                    )
                    StatMiniCard(
                        title = strings.statExpenses,
                        amount = Formatters.formatCompactMoney(summary.totalExpenses, currency, language),
                        icon = Icons.Rounded.ArrowUpward,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    StatMiniCard(
                        title = strings.statSavings,
                        amount = Formatters.formatCompactMoney(summary.totalSavings, currency, language),
                        icon = Icons.Rounded.Savings,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Proactive AI Insight Highlight Card
            if (topInsight != null) {
                item {
                    CleanCard(
                        modifier = Modifier.fillMaxWidth().testTag("home_ai_insight_card"),
                        onClick = onOpenInsights,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AiSparkleBadge(label = strings.proactiveCardBadge)
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = strings.seeAllInsights,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = when (language) {
                                    "fr" -> topInsight.titleFr
                                    "es" -> topInsight.titleEs.ifBlank { topInsight.titleEn }
                                    else -> topInsight.titleEn
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when (language) {
                                    "fr" -> topInsight.summaryFr
                                    "es" -> topInsight.summaryEs.ifBlank { topInsight.summaryEn }
                                    else -> topInsight.summaryEn
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Category Breakdown
            item {
                val topCategories = summary.categoryProgress
                    .filter { it.spent > 0 || it.budget.monthlyLimit > 0 }
                    .sortedByDescending { it.spent }
                    .take(4)

                if (topCategories.isNotEmpty()) {
                    CleanCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = strings.categoryBreakdownTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            topCategories.forEach { cp ->
                                val barColor = when {
                                    cp.isOver -> semantics.danger
                                    cp.isWarning -> semantics.warning
                                    else -> CategoryVisuals.colorFor(cp.budget.colorKey)
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = CategoryVisuals.displayName(cp.budget, language),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = strings.spentOf.format(
                                                Formatters.formatCompactMoney(cp.spent, currency, language),
                                                Formatters.formatCompactMoney(cp.budget.monthlyLimit, currency, language)
                                            ),
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    CategoryProgressBar(ratio = cp.ratio, color = barColor)
                                }
                            }
                        }
                    }
                }
            }

            // Recent Transactions
            item {
                CleanCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.recentTransactionsTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            TextButton(
                                onClick = onOpenTransactions,
                                modifier = Modifier.testTag("see_all_transactions_button")
                            ) {
                                Text(strings.seeAll)
                            }
                        }
                        val recent = state.transactions.take(5)
                        if (recent.isEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(strings.noTransactionsTitle, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    strings.noTransactionsHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            recent.forEachIndexed { idx, tx ->
                                TransactionRowItem(
                                    tx = tx,
                                    budget = budgetMap[tx.categoryId],
                                    currency = currency,
                                    language = language,
                                    onClick = { onTransactionClick(tx) }
                                )
                                if (idx < recent.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        color = semantics.cardBorder.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniCard(
    title: String,
    amount: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    CleanCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(tint.copy(alpha = 0.12f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = amount,
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
