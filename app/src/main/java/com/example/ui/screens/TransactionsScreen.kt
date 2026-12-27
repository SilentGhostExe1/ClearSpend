package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.remote.FsTransaction
import com.example.ui.components.CleanCard
import com.example.ui.components.TransactionRowItem
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.model.CategoryVisuals
import com.example.ui.model.Formatters
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.viewmodel.ClairBudgetUiState

@Composable
fun TransactionsScreen(
    state: ClairBudgetUiState,
    onTransactionClick: (FsTransaction) -> Unit
) {
    val strings = LocalAppStrings.current
    val semantics = LocalSemanticColors.current
    val currency = state.preferences.currency
    val language = state.preferences.language
    val budgetMap = remember(state.budgets) { state.budgets.associateBy { it.id } }

    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("all") } // all, expense, income
    var categoryFilter by remember { mutableStateOf<String?>(null) }

    val filtered = remember(state.transactions, searchQuery, typeFilter, categoryFilter) {
        state.transactions.filter { tx ->
            val matchesType = typeFilter == "all" || tx.type == typeFilter
            val matchesCat = categoryFilter == null || tx.categoryId == categoryFilter
            val q = searchQuery.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                tx.title.lowercase().contains(q) ||
                tx.note.lowercase().contains(q)
            matchesType && matchesCat && matchesSearch
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = strings.transactionsTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = Formatters.currentMonthLabel(language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.searchPlaceholder) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("transactions_search_input")
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = typeFilter == "all",
                        onClick = { typeFilter = "all" },
                        label = { Text(strings.filterAll) },
                        modifier = Modifier.testTag("filter_all_chip")
                    )
                    FilterChip(
                        selected = typeFilter == "expense",
                        onClick = { typeFilter = "expense" },
                        label = { Text(strings.filterExpense) },
                        modifier = Modifier.testTag("filter_expense_chip")
                    )
                    FilterChip(
                        selected = typeFilter == "income",
                        onClick = { typeFilter = "income" },
                        label = { Text(strings.filterIncome) },
                        modifier = Modifier.testTag("filter_income_chip")
                    )
                    state.budgets.filter { it.id != "income" }.forEach { b ->
                        FilterChip(
                            selected = categoryFilter == b.id,
                            onClick = { categoryFilter = if (categoryFilter == b.id) null else b.id },
                            label = { Text(CategoryVisuals.displayName(b, language)) }
                        )
                    }
                }
            }

            item {
                CleanCard(modifier = Modifier.fillMaxWidth()) {
                    if (filtered.isEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(strings.noTransactionsTitle, style = MaterialTheme.typography.titleMedium)
                            Text(
                                strings.noTransactionsHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            filtered.forEachIndexed { idx, tx ->
                                TransactionRowItem(
                                    tx = tx,
                                    budget = budgetMap[tx.categoryId],
                                    currency = currency,
                                    language = language,
                                    onClick = { onTransactionClick(tx) }
                                )
                                if (idx < filtered.lastIndex) {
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
