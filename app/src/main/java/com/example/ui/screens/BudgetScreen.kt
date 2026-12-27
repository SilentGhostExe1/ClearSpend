package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.remote.FsBudgetCategory
import com.example.data.remote.FsSavingsGoal
import com.example.ui.components.CategoryBadge
import com.example.ui.components.CategoryProgressBar
import com.example.ui.components.CleanCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.model.CategoryVisuals
import com.example.ui.model.Formatters
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.ClairBudgetUiState

@Composable
fun BudgetScreen(
    state: ClairBudgetUiState,
    onUpsertBudget: (FsBudgetCategory) -> Unit,
    onSaveGoal: (FsSavingsGoal) -> Unit,
    onContributeGoal: (FsSavingsGoal, Double) -> Unit
) {
    val strings = LocalAppStrings.current
    val semantics = LocalSemanticColors.current
    val currency = state.preferences.currency
    val language = state.preferences.language

    var editingBudget by remember { mutableStateOf<FsBudgetCategory?>(null) }
    var showNewGoalDialog by remember { mutableStateOf(false) }
    var contributingGoal by remember { mutableStateOf<FsSavingsGoal?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = strings.budgetTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = strings.budgetSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Monthly Category Limits
            item {
                Text(
                    text = strings.monthlyLimitsTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            item {
                CleanCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        state.summary.categoryProgress.forEachIndexed { idx, cp ->
                            val barColor = when {
                                cp.isOver -> semantics.danger
                                cp.isWarning -> semantics.warning
                                else -> CategoryVisuals.colorFor(cp.budget.colorKey)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CategoryBadge(
                                        iconKey = cp.budget.iconKey,
                                        colorKey = cp.budget.colorKey,
                                        boxSize = 38.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = CategoryVisuals.displayName(cp.budget, language),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (cp.isOver) {
                                                strings.overBy.format(
                                                    Formatters.formatCompactMoney(-cp.remaining, currency, language)
                                                )
                                            } else {
                                                strings.leftLabel.format(
                                                    Formatters.formatCompactMoney(cp.remaining.coerceAtLeast(0.0), currency, language)
                                                )
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (cp.isOver) semantics.danger else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = strings.spentOf.format(
                                            Formatters.formatCompactMoney(cp.spent, currency, language),
                                            Formatters.formatCompactMoney(cp.budget.monthlyLimit, currency, language)
                                        ),
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    IconButton(
                                        onClick = { editingBudget = cp.budget },
                                        modifier = Modifier.testTag("edit_budget_${cp.budget.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = strings.editLimit,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                CategoryProgressBar(ratio = cp.ratio, color = barColor)
                            }
                            if (idx < state.summary.categoryProgress.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = semantics.cardBorder.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }
            }

            // Recurring Subscriptions Summary
            item {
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Repeat,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = strings.recurringTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            ) {
                                Text(
                                    text = strings.recurringPerMonth.format(
                                        Formatters.formatCompactMoney(state.summary.monthlyRecurringTotal, currency, language)
                                    ),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    text = strings.recurringPerYear.format(
                                        Formatters.formatCompactMoney(state.summary.monthlyRecurringTotal * 12, currency, language)
                                    ),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        if (state.summary.recurringItems.isEmpty()) {
                            Text(
                                text = strings.noRecurring,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            state.summary.recurringItems.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = Formatters.formatMoney(item.amount, currency, language),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Savings Goals
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.goalsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(
                        onClick = { showNewGoalDialog = true },
                        modifier = Modifier.testTag("add_goal_button")
                    ) {
                        Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.addGoal)
                    }
                }
            }

            state.goals.forEach { goal ->
                item(key = "goal_${goal.id}") {
                    val ratio = if (goal.targetAmount > 0) (goal.currentAmount / goal.targetAmount).toFloat() else 0f
                    CleanCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Savings,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = goal.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = strings.goalTarget.format(
                                            Formatters.formatCompactMoney(goal.targetAmount, currency, language)
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(
                                    onClick = { contributingGoal = goal },
                                    modifier = Modifier.testTag("contribute_goal_${goal.id}")
                                ) {
                                    Text(strings.contribute)
                                }
                            }
                            CategoryProgressBar(ratio = ratio, color = MaterialTheme.colorScheme.primary, height = 9.dp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = Formatters.formatCompactMoney(goal.currentAmount, currency, language),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${(ratio.coerceAtMost(1f) * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingBudget?.let { budget ->
        var limitText by remember(budget.id) { mutableStateOf(budget.monthlyLimit.toInt().toString()) }
        AlertDialog(
            onDismissRequest = { editingBudget = null },
            title = { Text("${strings.budgetDialogTitle} · ${CategoryVisuals.displayName(budget, language)}") },
            text = {
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { v -> limitText = v.filter { it.isDigit() || it == '.' || it == ',' } },
                    label = { Text(strings.budgetLimitLabel) },
                    suffix = { Text(currency) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("budget_limit_input")
                )
            },
            confirmButton = {
                Button(onClick = {
                    val value = limitText.replace(',', '.').toDoubleOrNull() ?: budget.monthlyLimit
                    onUpsertBudget(budget.copy(monthlyLimit = value.coerceAtLeast(0.0)))
                    editingBudget = null
                }) { Text(strings.saveAction) }
            },
            dismissButton = {
                TextButton(onClick = { editingBudget = null }) { Text(strings.cancelAction) }
            }
        )
    }

    if (showNewGoalDialog) {
        var name by remember { mutableStateOf("") }
        var target by remember { mutableStateOf("1000") }
        var saved by remember { mutableStateOf("0") }
        AlertDialog(
            onDismissRequest = { showNewGoalDialog = false },
            title = { Text(strings.goalDialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.goalNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("goal_name_input")
                    )
                    OutlinedTextField(
                        value = target,
                        onValueChange = { v -> target = v.filter { it.isDigit() || it == '.' || it == ',' } },
                        label = { Text(strings.goalTargetAmountLabel) },
                        suffix = { Text(currency) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("goal_target_input")
                    )
                    OutlinedTextField(
                        value = saved,
                        onValueChange = { v -> saved = v.filter { it.isDigit() || it == '.' || it == ',' } },
                        label = { Text(strings.goalSavedAmountLabel) },
                        suffix = { Text(currency) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth().testTag("goal_saved_input")
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val t = target.replace(',', '.').toDoubleOrNull() ?: 0.0
                    val s = saved.replace(',', '.').toDoubleOrNull() ?: 0.0
                    if (name.isNotBlank() && t > 0) {
                        onSaveGoal(FsSavingsGoal(title = name.trim(), targetAmount = t, currentAmount = s))
                        showNewGoalDialog = false
                    }
                }) { Text(strings.saveAction) }
            },
            dismissButton = {
                TextButton(onClick = { showNewGoalDialog = false }) { Text(strings.cancelAction) }
            }
        )
    }

    contributingGoal?.let { goal ->
        var amountText by remember(goal.id) { mutableStateOf("100") }
        AlertDialog(
            onDismissRequest = { contributingGoal = null },
            title = { Text(strings.contributeTitle) },
            text = {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { v -> amountText = v.filter { it.isDigit() || it == '.' || it == ',' } },
                    label = { Text(strings.contributeAmountLabel) },
                    suffix = { Text(currency) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("goal_contribute_input")
                )
            },
            confirmButton = {
                Button(onClick = {
                    val amt = amountText.replace(',', '.').toDoubleOrNull() ?: 0.0
                    if (amt > 0) {
                        onContributeGoal(goal, amt)
                    }
                    contributingGoal = null
                }) { Text(strings.saveAction) }
            },
            dismissButton = {
                TextButton(onClick = { contributingGoal = null }) { Text(strings.cancelAction) }
            }
        )
    }
}
