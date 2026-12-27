package com.example.ui.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Commute
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.remote.FsBudgetCategory
import com.example.data.remote.FsTransaction
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BlueAccent
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MineralGray
import com.example.ui.theme.RoseAccent
import com.example.ui.theme.TealAccent
import com.example.ui.theme.VioletAccent
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Currency
import java.util.Locale

data class CategoryProgress(
    val budget: FsBudgetCategory,
    val spent: Double,
    val ratio: Float
) {
    val remaining: Double get() = budget.monthlyLimit - spent
    val isWarning: Boolean get() = budget.monthlyLimit > 0 && ratio in 0.8f..0.9999f
    val isOver: Boolean get() = budget.monthlyLimit > 0 && spent > budget.monthlyLimit
}

data class DashboardSummary(
    val totalIncome: Double,
    val totalExpenses: Double, // excludes savings transfers
    val totalSavings: Double,
    val safeToSpend: Double,
    val safePerDay: Double,
    val daysRemaining: Int,
    val paceRatio: Float,
    val monthlyRecurringTotal: Double,
    val categoryProgress: List<CategoryProgress>,
    val recurringItems: List<FsTransaction>
)

object Formatters {
    private fun numberLocale(language: String): Locale = when (language) {
        "fr" -> Locale.FRANCE
        "es" -> Locale.forLanguageTag("es-ES")
        else -> Locale.US
    }

    private fun dateLocale(language: String): Locale = when (language) {
        "fr" -> Locale.FRENCH
        "es" -> Locale.forLanguageTag("es")
        else -> Locale.ENGLISH
    }

    fun formatMoney(amount: Double, currencyCode: String, language: String, showDecimals: Boolean = true): String {
        val locale = numberLocale(language)
        return try {
            val currency = Currency.getInstance(currencyCode)
            val fmt = NumberFormat.getCurrencyInstance(locale)
            fmt.currency = currency
            val defaultDigits = currency.defaultFractionDigits.coerceAtLeast(0)
            if (defaultDigits == 0 || (!showDecimals && amount % 1.0 == 0.0)) {
                fmt.maximumFractionDigits = 0
                fmt.minimumFractionDigits = 0
            } else {
                fmt.maximumFractionDigits = defaultDigits
                fmt.minimumFractionDigits = defaultDigits
            }
            fmt.format(amount)
        } catch (_: Exception) {
            String.format(locale, "%.2f %s", amount, currencyCode)
        }
    }

    fun formatCompactMoney(amount: Double, currencyCode: String, language: String): String {
        return formatMoney(amount, currencyCode, language, showDecimals = false)
    }

    fun todayIso(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
    }

    fun currentMonthLabel(language: String): String {
        val locale = dateLocale(language)
        return SimpleDateFormat("MMMM yyyy", locale).format(Calendar.getInstance().time)
            .replaceFirstChar { it.uppercase(locale) }
    }

    fun formatDateShort(iso: String, language: String): String {
        return try {
            val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso) ?: return iso
            val locale = dateLocale(language)
            SimpleDateFormat("d MMM", locale).format(parsed)
        } catch (_: Exception) {
            iso
        }
    }

    fun daysRemainingInMonth(): Int {
        val cal = Calendar.getInstance()
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val today = cal.get(Calendar.DAY_OF_MONTH)
        return (maxDay - today + 1).coerceAtLeast(1)
    }
}

object CategoryVisuals {
    fun iconFor(key: String): ImageVector = when (key) {
        "home" -> Icons.Rounded.Home
        "restaurant" -> Icons.Rounded.Restaurant
        "commute" -> Icons.Rounded.Commute
        "autorenew" -> Icons.Rounded.Autorenew
        "sports" -> Icons.Rounded.SportsEsports
        "favorite" -> Icons.Rounded.Favorite
        "savings" -> Icons.Rounded.Savings
        "trending_up" -> Icons.Rounded.TrendingUp
        else -> Icons.Rounded.Category
    }

    fun colorFor(key: String): Color = when (key) {
        "emerald" -> EmeraldPrimary
        "teal" -> TealAccent
        "blue" -> BlueAccent
        "violet" -> VioletAccent
        "amber" -> AmberWarning
        "rose" -> RoseAccent
        "slate" -> MineralGray
        else -> EmeraldPrimary
    }

    fun displayName(budget: FsBudgetCategory, language: String): String = when (language) {
        "fr" -> budget.nameFr
        "es" -> budget.nameEs.ifBlank { budget.nameEn }
        else -> budget.nameEn
    }
}
