package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "clairbudget_prefs")

data class UserPreferences(
    val language: String = "fr", // "fr" or "en"
    val currency: String = "EUR", // EUR, USD, CAD, CHF, GBP
    val monthlyIncome: Double = 3200.0,
    val themeMode: String = "light", // "system", "light", "dark"
    val onboardingDone: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val CURRENCY = stringPreferencesKey("currency")
        val MONTHLY_INCOME = doublePreferencesKey("monthly_income")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            language = prefs[Keys.LANGUAGE] ?: "fr",
            currency = prefs[Keys.CURRENCY] ?: "EUR",
            monthlyIncome = prefs[Keys.MONTHLY_INCOME] ?: 3200.0,
            themeMode = prefs[Keys.THEME_MODE] ?: "light",
            onboardingDone = prefs[Keys.ONBOARDING_DONE] ?: false
        )
    }

    suspend fun setLanguage(language: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language }
    }

    suspend fun setCurrency(currency: String) {
        context.dataStore.edit { it[Keys.CURRENCY] = currency }
    }

    suspend fun setMonthlyIncome(amount: Double) {
        context.dataStore.edit { it[Keys.MONTHLY_INCOME] = amount.coerceAtLeast(0.0) }
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun completeOnboarding(language: String, currency: String, monthlyIncome: Double) {
        context.dataStore.edit {
            it[Keys.LANGUAGE] = language
            it[Keys.CURRENCY] = currency
            it[Keys.MONTHLY_INCOME] = monthlyIncome.coerceAtLeast(0.0)
            it[Keys.ONBOARDING_DONE] = true
        }
    }

    suspend fun completeOnboardingIfDone(
        language: String,
        currency: String,
        monthlyIncome: Double,
        themeMode: String,
        onboardingDone: Boolean
    ) {
        context.dataStore.edit {
            it[Keys.LANGUAGE] = language
            it[Keys.CURRENCY] = currency
            it[Keys.MONTHLY_INCOME] = monthlyIncome.coerceAtLeast(0.0)
            it[Keys.THEME_MODE] = themeMode
            it[Keys.ONBOARDING_DONE] = onboardingDone
        }
    }
}
