package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiRepository
import com.example.data.ai.ParsedTransactionDraft
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.FirestoreFinanceRepository
import com.example.data.remote.FsBudgetCategory
import com.example.data.remote.FsChatMessage
import com.example.data.remote.FsInsight
import com.example.data.remote.FsSavingsGoal
import com.example.data.remote.FsTransaction
import com.example.data.remote.FsUserProfile
import com.example.ui.model.CategoryProgress
import com.example.ui.model.DashboardSummary
import com.example.ui.model.Formatters
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "ClairBudgetViewModel"

enum class AppTab { HOME, BUDGET, INSIGHTS, TRANSACTIONS }

data class ClairBudgetUiState(
    val isReady: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val userEmail: String = "",
    val userDisplayName: String = "",
    val currentTab: AppTab = AppTab.HOME,
    val transactions: List<FsTransaction> = emptyList(),
    val budgets: List<FsBudgetCategory> = emptyList(),
    val goals: List<FsSavingsGoal> = emptyList(),
    val insights: List<FsInsight> = emptyList(),
    val chatMessages: List<FsChatMessage> = emptyList(),
    val summary: DashboardSummary = DashboardSummary(
        totalIncome = 0.0,
        totalExpenses = 0.0,
        totalSavings = 0.0,
        safeToSpend = 0.0,
        safePerDay = 0.0,
        daysRemaining = Formatters.daysRemainingInMonth(),
        paceRatio = 0f,
        monthlyRecurringTotal = 0.0,
        categoryProgress = emptyList(),
        recurringItems = emptyList()
    ),
    val isAnalyzingInsights: Boolean = false,
    val isCoachReplying: Boolean = false,
    val coachStreamingReply: String? = null,
    val isParsingInput: Boolean = false,
    val isLiveGeminiEnabled: Boolean = true,
    val aiError: String? = null,
    val syncError: String? = null
)

class ClairBudgetViewModel(
    private val userId: String,
    private val userEmail: String,
    private val userDisplayName: String,
    private val financeRepository: FirestoreFinanceRepository,
    private val prefsRepository: UserPreferencesRepository,
    private val aiRepository: AiRepository
) : ViewModel() {

    private val _currentTab = MutableStateFlow(AppTab.HOME)
    private val _isAnalyzingInsights = MutableStateFlow(false)
    private val _isCoachReplying = MutableStateFlow(false)
    private val _coachStreamingReply = MutableStateFlow<String?>(null)
    private val _isParsingInput = MutableStateFlow(false)
    private val _isReady = MutableStateFlow(false)
    private val _aiError = MutableStateFlow<String?>(null)
    private val _syncError = MutableStateFlow<String?>(null)

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    private val _parsedDraft = MutableStateFlow<ParsedTransactionDraft?>(null)
    val parsedDraft: StateFlow<ParsedTransactionDraft?> = _parsedDraft.asStateFlow()

    private val _profile = MutableStateFlow<FsUserProfile?>(null)
    private val _transactions = MutableStateFlow<List<FsTransaction>>(emptyList())
    private val _budgets = MutableStateFlow<List<FsBudgetCategory>>(emptyList())
    private val _goals = MutableStateFlow<List<FsSavingsGoal>>(emptyList())
    private val _insights = MutableStateFlow<List<FsInsight>>(emptyList())
    private val _chatMessages = MutableStateFlow<List<FsChatMessage>>(emptyList())

    init {
        startObservers()
        viewModelScope.launch {
            val localPrefs = prefsRepository.preferencesFlow.first()
            val seedRes = financeRepository.ensureSeededForNewUser(
                displayName = userDisplayName,
                defaultLanguage = localPrefs.language,
                defaultCurrency = localPrefs.currency,
                defaultIncome = localPrefs.monthlyIncome,
                defaultThemeMode = localPrefs.themeMode,
                defaultOnboardingDone = localPrefs.onboardingDone
            )
            seedRes.onFailure { e ->
                _syncError.value = e.localizedMessage ?: "Cloud sync initialization error"
            }
            _isReady.value = true

            // Trigger initial Gemini proactive insights only if none exist yet and user finished onboarding
            if (seedRes.isSuccess) {
                val existingInsights = _insights.value
                val onboardingDone = (_profile.value?.onboardingDone ?: localPrefs.onboardingDone)
                if (existingInsights.isEmpty() && onboardingDone && _transactions.value.isNotEmpty()) {
                    refreshInsightsInternal()
                }
            }
        }
    }

    private fun startObservers() {
        viewModelScope.launch {
            financeRepository.observeProfile()
                .catch { error -> handleStreamError(error, "profile") }
                .collect { profile ->
                    _profile.value = profile
                    if (profile != null) {
                        prefsRepository.completeOnboardingIfDone(
                            language = profile.preferredLanguage,
                            currency = profile.currency,
                            monthlyIncome = profile.monthlyIncome,
                            themeMode = profile.themeMode,
                            onboardingDone = profile.onboardingDone
                        )
                    }
                }
        }
        viewModelScope.launch {
            financeRepository.observeTransactions()
                .catch { error -> handleStreamError(error, "transactions") }
                .collect { _transactions.value = it }
        }
        viewModelScope.launch {
            financeRepository.observeBudgets()
                .catch { error -> handleStreamError(error, "budgets") }
                .collect { _budgets.value = it }
        }
        viewModelScope.launch {
            financeRepository.observeGoals()
                .catch { error -> handleStreamError(error, "goals") }
                .collect { _goals.value = it }
        }
        viewModelScope.launch {
            financeRepository.observeInsights()
                .catch { error -> handleStreamError(error, "insights") }
                .collect { _insights.value = it }
        }
        viewModelScope.launch {
            financeRepository.observeChatMessages()
                .catch { error -> handleStreamError(error, "chatMessages") }
                .collect { _chatMessages.value = it }
        }
    }

    private fun handleStreamError(error: Throwable, streamName: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.e(TAG, "Stream error on $streamName for user $userId", rootError)
        _syncError.value = rootError.message ?: "Failed to sync $streamName"
    }

    private val dataFlow = combine(
        prefsRepository.preferencesFlow,
        _profile,
        _transactions,
        _budgets,
        _goals
    ) { localPrefs, profile, txs, budgets, goals ->
        val effectivePrefs = if (profile != null) {
            UserPreferences(
                language = profile.preferredLanguage,
                currency = profile.currency,
                monthlyIncome = profile.monthlyIncome,
                themeMode = profile.themeMode,
                onboardingDone = profile.onboardingDone
            )
        } else localPrefs
        DataBundle(effectivePrefs, txs, budgets, goals)
    }

    private val aiStatusFlow = combine(
        _isAnalyzingInsights,
        _isCoachReplying,
        _coachStreamingReply,
        _isParsingInput,
        _aiError
    ) { analyzing, replying, streaming, parsing, aiErr ->
        AiStatusBundle(analyzing, replying, streaming, parsing, aiErr)
    }

    private val metaFlow = combine(
        _isReady,
        _currentTab,
        _syncError,
        _insights,
        _chatMessages
    ) { ready, tab, syncErr, insights, chat ->
        MetaBundle(ready, tab, syncErr, insights, chat)
    }

    val uiState: StateFlow<ClairBudgetUiState> = combine(
        dataFlow,
        aiStatusFlow,
        metaFlow
    ) { data, ai, meta ->
        val summary = computeSummary(data.txs, data.budgets, data.prefs.monthlyIncome)
        ClairBudgetUiState(
            isReady = meta.ready,
            preferences = data.prefs,
            userEmail = userEmail,
            userDisplayName = userDisplayName,
            currentTab = meta.tab,
            transactions = data.txs,
            budgets = data.budgets,
            goals = data.goals,
            insights = meta.insights,
            chatMessages = meta.chat,
            summary = summary,
            isAnalyzingInsights = ai.analyzing,
            isCoachReplying = ai.replying,
            coachStreamingReply = ai.streaming,
            isParsingInput = ai.parsing,
            isLiveGeminiEnabled = aiRepository.isLiveGeminiEnabled,
            aiError = ai.aiError,
            syncError = meta.syncError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ClairBudgetUiState(
            userEmail = userEmail,
            userDisplayName = userDisplayName,
            isLiveGeminiEnabled = aiRepository.isLiveGeminiEnabled
        )
    )

    private fun computeSummary(
        txs: List<FsTransaction>,
        budgets: List<FsBudgetCategory>,
        targetIncome: Double
    ): DashboardSummary {
        val loggedIncome = txs.filter { it.type == "income" }.sumOf { it.amount }
        val totalIncome = if (loggedIncome > 0.0) loggedIncome else targetIncome
        val totalSavings = txs.filter { it.type == "expense" && it.categoryId == "savings" }.sumOf { it.amount }
        val totalExpenses = txs.filter { it.type == "expense" && it.categoryId != "savings" }.sumOf { it.amount }
        val safeToSpend = totalIncome - totalExpenses - totalSavings
        val daysRemaining = Formatters.daysRemainingInMonth()
        val safePerDay = if (safeToSpend > 0) safeToSpend / daysRemaining else 0.0
        val paceRatio = if (totalIncome > 0) ((totalExpenses + totalSavings) / totalIncome).toFloat().coerceIn(0f, 1.5f) else 0f

        val spentByCategory = txs.filter { it.type == "expense" }
            .groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        val progress = budgets
            .filter { it.id != "income" }
            .map { budget ->
                val spent = spentByCategory[budget.id] ?: 0.0
                val ratio = if (budget.monthlyLimit > 0.0) (spent / budget.monthlyLimit).toFloat() else 0f
                CategoryProgress(budget = budget, spent = spent, ratio = ratio)
            }

        val recurring = txs.filter { it.type == "expense" && it.recurring && it.categoryId != "savings" }
        val recurringTotal = recurring.sumOf { it.amount }

        return DashboardSummary(
            totalIncome = totalIncome,
            totalExpenses = totalExpenses,
            totalSavings = totalSavings,
            safeToSpend = safeToSpend,
            safePerDay = safePerDay,
            daysRemaining = daysRemaining,
            paceRatio = paceRatio,
            monthlyRecurringTotal = recurringTotal,
            categoryProgress = progress,
            recurringItems = recurring
        )
    }

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun dismissAiError() {
        _aiError.value = null
    }

    fun setLanguage(lang: String) {
        viewModelScope.launch {
            prefsRepository.setLanguage(lang)
            financeRepository.updateProfileFields(preferredLanguage = lang)
                .onFailure { _syncError.value = it.localizedMessage }
        }
    }

    fun setCurrency(currency: String) {
        viewModelScope.launch {
            prefsRepository.setCurrency(currency)
            financeRepository.updateProfileFields(currency = currency)
                .onFailure { _syncError.value = it.localizedMessage }
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            prefsRepository.setThemeMode(mode)
            financeRepository.updateProfileFields(themeMode = mode)
                .onFailure { _syncError.value = it.localizedMessage }
        }
    }

    fun setMonthlyIncome(income: Double) {
        viewModelScope.launch {
            prefsRepository.setMonthlyIncome(income)
            financeRepository.updateProfileFields(monthlyIncome = income)
                .onFailure { _syncError.value = it.localizedMessage }
        }
    }

    fun completeOnboarding(language: String, currency: String, monthlyIncome: Double) {
        viewModelScope.launch {
            prefsRepository.completeOnboarding(language, currency, monthlyIncome)
            financeRepository.updateProfileFields(
                preferredLanguage = language,
                currency = currency,
                monthlyIncome = monthlyIncome,
                onboardingDone = true
            ).onFailure { _syncError.value = it.localizedMessage }
            refreshInsightsInternal()
        }
    }

    fun saveTransaction(tx: FsTransaction, confirmationMsg: String) {
        viewModelScope.launch {
            financeRepository.saveTransaction(tx)
                .onSuccess {
                    _snackbarEvents.tryEmit(confirmationMsg)
                    _syncError.value = null
                }
                .onFailure { e ->
                    _syncError.value = e.localizedMessage
                    _snackbarEvents.tryEmit(e.localizedMessage ?: "Error saving entry")
                }
        }
    }

    fun deleteTransaction(id: String, confirmationMsg: String) {
        viewModelScope.launch {
            financeRepository.deleteTransaction(id)
                .onSuccess {
                    _snackbarEvents.tryEmit(confirmationMsg)
                    _syncError.value = null
                }
                .onFailure { e ->
                    _syncError.value = e.localizedMessage
                    _snackbarEvents.tryEmit(e.localizedMessage ?: "Error deleting entry")
                }
        }
    }

    fun upsertBudget(budget: FsBudgetCategory) {
        viewModelScope.launch {
            financeRepository.upsertBudget(budget)
                .onFailure { e ->
                    _syncError.value = e.localizedMessage
                    _snackbarEvents.tryEmit(e.localizedMessage ?: "Error updating budget")
                }
        }
    }

    fun saveGoal(goal: FsSavingsGoal) {
        viewModelScope.launch {
            financeRepository.saveGoal(goal)
                .onFailure { e ->
                    _syncError.value = e.localizedMessage
                    _snackbarEvents.tryEmit(e.localizedMessage ?: "Error saving goal")
                }
        }
    }

    fun contributeToGoal(goal: FsSavingsGoal, amount: Double) {
        viewModelScope.launch {
            val updated = goal.copy(currentAmount = (goal.currentAmount + amount).coerceAtLeast(0.0))
            financeRepository.saveGoal(updated)
                .onFailure { e ->
                    _syncError.value = e.localizedMessage
                    _snackbarEvents.tryEmit(e.localizedMessage ?: "Error updating goal")
                }
        }
    }

    fun deleteGoal(id: String) {
        viewModelScope.launch {
            financeRepository.deleteGoal(id)
                .onFailure { e -> _syncError.value = e.localizedMessage }
        }
    }

    fun refreshInsights() {
        viewModelScope.launch { refreshInsightsInternal() }
    }

    private suspend fun refreshInsightsInternal() {
        _isAnalyzingInsights.value = true
        _aiError.value = null
        try {
            val prefs = uiState.value.preferences
            val summary = computeSummary(_transactions.value, _budgets.value, prefs.monthlyIncome)
            val generated = aiRepository.generateProactiveInsights(summary, prefs.currency, prefs.language)
            financeRepository.replaceInsights(generated)
                .onFailure { e -> _syncError.value = e.localizedMessage }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini insights timed out", e)
            _aiError.value = "Analysis timed out. Please try again."
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini insights failed", e)
            _aiError.value = e.localizedMessage ?: "Failed to generate insights."
        } finally {
            _isAnalyzingInsights.value = false
        }
    }

    fun sendCoachMessage(question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _aiError.value = null
            financeRepository.addChatMessage(role = "user", content = trimmed, sample = false)
                .onFailure { e -> _syncError.value = e.localizedMessage }
            _isCoachReplying.value = true
            _coachStreamingReply.value = null
            try {
                val state = uiState.value
                val reply = aiRepository.answerCoachQuestion(
                    question = trimmed,
                    summary = state.summary,
                    currency = state.preferences.currency,
                    language = state.preferences.language,
                    onPartialUpdate = { partial -> _coachStreamingReply.value = partial }
                )
                financeRepository.addChatMessage(role = "assistant", content = reply, sample = false)
                    .onFailure { e -> _syncError.value = e.localizedMessage }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini coach timed out", e)
                _aiError.value = "Coach reply timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini coach failed", e)
                _aiError.value = e.localizedMessage ?: "Failed to reach Gemini coach."
            } finally {
                _coachStreamingReply.value = null
                _isCoachReplying.value = false
            }
        }
    }

    fun clearCoachChat() {
        viewModelScope.launch {
            financeRepository.clearChat()
                .onFailure { e -> _syncError.value = e.localizedMessage }
        }
    }

    fun parseSmartText(
        rawText: String,
        language: String,
        onResult: (ParsedTransactionDraft?, String?) -> Unit
    ) {
        viewModelScope.launch {
            _isParsingInput.value = true
            try {
                val result = aiRepository.parseNaturalLanguageTransaction(rawText, language)
                _parsedDraft.value = result
                onResult(result, null)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Smart text parsing timed out", e)
                onResult(null, "Parsing timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Smart text parsing failed", e)
                onResult(null, e.localizedMessage ?: "Parsing failed.")
            } finally {
                _isParsingInput.value = false
            }
        }
    }

    fun extractReceiptDraft(
        context: Context,
        imageUri: Uri,
        language: String,
        onResult: (ParsedTransactionDraft?, String?) -> Unit
    ) {
        viewModelScope.launch {
            _isParsingInput.value = true
            try {
                val result = aiRepository.extractReceipt(context, imageUri, language)
                _parsedDraft.value = result
                onResult(result, null)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Receipt OCR timed out", e)
                onResult(null, "Receipt analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Receipt OCR failed", e)
                onResult(null, e.localizedMessage ?: "Receipt analysis failed.")
            } finally {
                _isParsingInput.value = false
            }
        }
    }

    fun clearParsedDraft() {
        _parsedDraft.value = null
    }

    fun resetSampleData(doneMsg: String) {
        viewModelScope.launch {
            financeRepository.resetSampleData()
                .onSuccess {
                    _snackbarEvents.tryEmit(doneMsg)
                    refreshInsightsInternal()
                }
                .onFailure { e ->
                    _syncError.value = e.localizedMessage
                    _snackbarEvents.tryEmit(e.localizedMessage ?: "Reset failed")
                }
        }
    }

    fun clearAllTransactions(doneMsg: String) {
        viewModelScope.launch {
            financeRepository.clearAllTransactions()
                .onSuccess {
                    _snackbarEvents.tryEmit(doneMsg)
                }
                .onFailure { e ->
                    _syncError.value = e.localizedMessage
                    _snackbarEvents.tryEmit(e.localizedMessage ?: "Clear failed")
                }
        }
    }

    private data class DataBundle(
        val prefs: UserPreferences,
        val txs: List<FsTransaction>,
        val budgets: List<FsBudgetCategory>,
        val goals: List<FsSavingsGoal>
    )

    private data class AiStatusBundle(
        val analyzing: Boolean,
        val replying: Boolean,
        val streaming: String?,
        val parsing: Boolean,
        val aiError: String?
    )

    private data class MetaBundle(
        val ready: Boolean,
        val tab: AppTab,
        val syncError: String?,
        val insights: List<FsInsight>,
        val chat: List<FsChatMessage>
    )

    class Factory(
        private val userId: String,
        private val userEmail: String,
        private val userDisplayName: String,
        private val financeRepository: FirestoreFinanceRepository,
        private val prefsRepository: UserPreferencesRepository,
        private val aiRepository: AiRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ClairBudgetViewModel(
                userId = userId,
                userEmail = userEmail,
                userDisplayName = userDisplayName,
                financeRepository = financeRepository,
                prefsRepository = prefsRepository,
                aiRepository = aiRepository
            ) as T
        }
    }
}
