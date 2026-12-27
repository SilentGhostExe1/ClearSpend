package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class FsUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val preferredLanguage: String = "fr",
    val currency: String = "EUR",
    val monthlyIncome: Double = 3200.0,
    val themeMode: String = "light",
    val onboardingDone: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf<String, Any?>(
        "userId" to uid,
        "displayName" to displayName.take(100).ifBlank { null },
        "preferredLanguage" to preferredLanguage.takeIf { it in setOf("fr", "en", "es") }.orEmpty().ifBlank { "fr" },
        "currency" to currency.uppercase(Locale.ROOT).takeIf { Regex("^[A-Z]{3}$").matches(it) }.orEmpty().ifBlank { "EUR" },
        "monthlyIncome" to monthlyIncome.coerceIn(0.0, 100_000_000.0),
        "themeMode" to themeMode.takeIf { it in setOf("system", "light", "dark") }.orEmpty().ifBlank { "light" },
        "onboardingDone" to onboardingDone,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class FsTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val type: String = "expense", // "expense" or "income"
    val categoryId: String = "food",
    val dateIso: String = "",
    val recurring: Boolean = false,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title.trim().take(120),
        "amount" to amount.coerceIn(0.01, 100_000_000.0),
        "type" to if (type == "income") "income" else "expense",
        "categoryId" to categoryId.trim().take(64).ifBlank { "food" },
        "dateIso" to sanitizeDateIso(dateIso),
        "recurring" to recurring,
        "note" to note.trim().take(300),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "title" to title.trim().take(120),
        "amount" to amount.coerceIn(0.01, 100_000_000.0),
        "type" to if (type == "income") "income" else "expense",
        "categoryId" to categoryId.trim().take(64).ifBlank { "food" },
        "dateIso" to sanitizeDateIso(dateIso),
        "recurring" to recurring,
        "note" to note.trim().take(300),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FsBudgetCategory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nameFr: String = "",
    val nameEn: String = "",
    val nameEs: String = "",
    val iconKey: String = "category",
    val colorKey: String = "emerald",
    val monthlyLimit: Double = 0.0,
    val sortOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "nameFr" to nameFr.trim().take(80).ifBlank { nameEn.trim().take(80).ifBlank { "Budget" } },
        "nameEn" to nameEn.trim().take(80).ifBlank { nameFr.trim().take(80).ifBlank { "Budget" } },
        "nameEs" to nameEs.trim().take(80),
        "iconKey" to iconKey.trim().take(40).ifBlank { "category" },
        "colorKey" to colorKey.trim().take(40).ifBlank { "emerald" },
        "monthlyLimit" to monthlyLimit.coerceIn(0.0, 100_000_000.0),
        "sortOrder" to sortOrder.coerceIn(0, 1000),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "nameFr" to nameFr.trim().take(80).ifBlank { nameEn.trim().take(80).ifBlank { "Budget" } },
        "nameEn" to nameEn.trim().take(80).ifBlank { nameFr.trim().take(80).ifBlank { "Budget" } },
        "nameEs" to nameEs.trim().take(80),
        "iconKey" to iconKey.trim().take(40).ifBlank { "category" },
        "colorKey" to colorKey.trim().take(40).ifBlank { "emerald" },
        "monthlyLimit" to monthlyLimit.coerceIn(0.0, 100_000_000.0),
        "sortOrder" to sortOrder.coerceIn(0, 1000),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FsSavingsGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val targetAmount: Double = 0.0,
    val currentAmount: Double = 0.0,
    val targetDateIso: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title.trim().take(120),
        "targetAmount" to targetAmount.coerceIn(0.01, 100_000_000.0),
        "currentAmount" to currentAmount.coerceIn(0.0, 100_000_000.0),
        "targetDateIso" to targetDateIso.trim().take(10),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "title" to title.trim().take(120),
        "targetAmount" to targetAmount.coerceIn(0.01, 100_000_000.0),
        "currentAmount" to currentAmount.coerceIn(0.0, 100_000_000.0),
        "targetDateIso" to targetDateIso.trim().take(10),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FsInsight(
    @DocumentId val id: String = "",
    val userId: String = "",
    val titleFr: String = "",
    val titleEn: String = "",
    val titleEs: String = "",
    val summaryFr: String = "",
    val summaryEn: String = "",
    val summaryEs: String = "",
    val actionLabelFr: String = "",
    val actionLabelEn: String = "",
    val actionLabelEs: String = "",
    val severity: String = "opportunity", // "warning", "opportunity", "positive"
    val estimatedSavings: Double = 0.0,
    val relatedCategoryId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "titleFr" to titleFr.trim().take(160),
        "titleEn" to titleEn.trim().take(160),
        "titleEs" to titleEs.trim().take(160),
        "summaryFr" to summaryFr.trim().take(800),
        "summaryEn" to summaryEn.trim().take(800),
        "summaryEs" to summaryEs.trim().take(800),
        "actionLabelFr" to actionLabelFr.trim().take(60),
        "actionLabelEn" to actionLabelEn.trim().take(60),
        "actionLabelEs" to actionLabelEs.trim().take(60),
        "severity" to if (severity in setOf("warning", "opportunity", "positive")) severity else "opportunity",
        "estimatedSavings" to estimatedSavings.coerceIn(0.0, 100_000_000.0),
        "relatedCategoryId" to relatedCategoryId.trim().take(64),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FsChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user", // "user" or "assistant"
    val content: String = "",
    val sample: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "role" to if (role == "assistant") "assistant" else "user",
        "content" to content.trim().take(4000).ifBlank { " " },
        "sample" to sample,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

private val ISO_DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

private fun sanitizeDateIso(value: String): String {
    val trimmed = value.trim()
    return if (ISO_DATE_REGEX.matches(trimmed)) {
        trimmed
    } else {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
    }
}

object FirestoreSeedData {
    private fun daysAgoIso(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_MONTH, -daysAgo)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    fun defaultBudgets(): List<FsBudgetCategory> = listOf(
        FsBudgetCategory(id = "housing", nameFr = "Logement", nameEn = "Housing", nameEs = "Vivienda", iconKey = "home", colorKey = "slate", monthlyLimit = 1100.0, sortOrder = 0),
        FsBudgetCategory(id = "food", nameFr = "Alimentation", nameEn = "Groceries & Dining", nameEs = "Alimentación", iconKey = "restaurant", colorKey = "emerald", monthlyLimit = 520.0, sortOrder = 1),
        FsBudgetCategory(id = "transport", nameFr = "Transport", nameEn = "Transport", nameEs = "Transporte", iconKey = "commute", colorKey = "blue", monthlyLimit = 180.0, sortOrder = 2),
        FsBudgetCategory(id = "subscriptions", nameFr = "Abonnements", nameEn = "Subscriptions", nameEs = "Suscripciones", iconKey = "autorenew", colorKey = "violet", monthlyLimit = 85.0, sortOrder = 3),
        FsBudgetCategory(id = "leisure", nameFr = "Loisirs", nameEn = "Leisure", nameEs = "Ocio", iconKey = "sports", colorKey = "amber", monthlyLimit = 260.0, sortOrder = 4),
        FsBudgetCategory(id = "health", nameFr = "Santé", nameEn = "Health", nameEs = "Salud", iconKey = "favorite", colorKey = "rose", monthlyLimit = 120.0, sortOrder = 5),
        FsBudgetCategory(id = "savings", nameFr = "Épargne", nameEn = "Savings", nameEs = "Ahorro", iconKey = "savings", colorKey = "teal", monthlyLimit = 600.0, sortOrder = 6),
        FsBudgetCategory(id = "income", nameFr = "Revenus", nameEn = "Income", nameEs = "Ingresos", iconKey = "trending_up", colorKey = "emerald", monthlyLimit = 0.0, sortOrder = 7)
    )

    fun starterTransactions(): List<FsTransaction> {
        val cal = Calendar.getInstance()
        val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        val safeDay = { d: Int -> daysAgoIso(d.coerceAtMost((dayOfMonth - 1).coerceAtLeast(0))) }
        return listOf(
            FsTransaction(title = "Salaire net", amount = 3200.0, type = "income", categoryId = "income", dateIso = safeDay(20), recurring = true, note = "Virement mensuel"),
            FsTransaction(title = "Loyer appartement", amount = 1050.0, type = "expense", categoryId = "housing", dateIso = safeDay(18), recurring = true, note = "Charges incluses"),
            FsTransaction(title = "Monoprix / Courses", amount = 118.40, type = "expense", categoryId = "food", dateIso = safeDay(11), note = "Semaine 2"),
            FsTransaction(title = "Pass Navigo / Transit", amount = 86.40, type = "expense", categoryId = "transport", dateIso = safeDay(14), recurring = true, note = "Mensuel"),
            FsTransaction(title = "Streaming Video HD", amount = 19.99, type = "expense", categoryId = "subscriptions", dateIso = safeDay(9), recurring = true, note = "Abonnement"),
            FsTransaction(title = "Cloud Storage Pro", amount = 9.99, type = "expense", categoryId = "subscriptions", dateIso = safeDay(8), recurring = true, note = "2 To"),
            FsTransaction(title = "Musique Premium", amount = 11.99, type = "expense", categoryId = "subscriptions", dateIso = safeDay(7), recurring = true, note = "Individuel"),
            FsTransaction(title = "Salle de sport", amount = 39.90, type = "expense", categoryId = "subscriptions", dateIso = safeDay(6), recurring = true, note = "Renouvellement"),
            FsTransaction(title = "Boulangerie & Café", amount = 14.80, type = "expense", categoryId = "food", dateIso = safeDay(4), note = "Petit-déjeuner"),
            FsTransaction(title = "Dîner bistrot", amount = 64.50, type = "expense", categoryId = "leisure", dateIso = safeDay(3), note = "Entre amis"),
            FsTransaction(title = "Supermarché Bio", amount = 96.20, type = "expense", categoryId = "food", dateIso = safeDay(2), note = "Produits frais"),
            FsTransaction(title = "Pharmacie", amount = 28.50, type = "expense", categoryId = "health", dateIso = safeDay(2), note = "Prévention"),
            FsTransaction(title = "Virement Livret A", amount = 450.0, type = "expense", categoryId = "savings", dateIso = safeDay(5), recurring = true, note = "Épargne auto"),
            FsTransaction(title = "Mission freelance", amount = 380.0, type = "income", categoryId = "income", dateIso = safeDay(1), note = "Audit design"),
            FsTransaction(title = "Librairie & cinéma", amount = 42.00, type = "expense", categoryId = "leisure", dateIso = safeDay(0), note = "Sortie week-end")
        )
    }

    fun starterGoals(): List<FsSavingsGoal> = listOf(
        FsSavingsGoal(
            title = "Matelas de sécurité / Emergency Fund",
            targetAmount = 6000.0,
            currentAmount = 3850.0,
            targetDateIso = "2027-09-01"
        ),
        FsSavingsGoal(
            title = "Voyage Japon / Japan Trip",
            targetAmount = 2800.0,
            currentAmount = 1240.0,
            targetDateIso = "2027-11-15"
        )
    )
}
