package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ai.ParsedTransactionDraft
import com.example.data.remote.FsBudgetCategory
import com.example.data.remote.FsTransaction
import com.example.ui.components.AiSampleNoticeBanner
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.model.CategoryVisuals
import com.example.ui.model.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionSheet(
    existing: FsTransaction?,
    budgets: List<FsBudgetCategory>,
    currency: String,
    language: String,
    isParsing: Boolean,
    isLiveGeminiEnabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (FsTransaction) -> Unit,
    onDelete: (String) -> Unit,
    onParseSmartText: (String, (ParsedTransactionDraft?, String?) -> Unit) -> Unit,
    onExtractReceipt: (Uri, (ParsedTransactionDraft?, String?) -> Unit) -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var activeTab by remember { mutableIntStateOf(0) } // 0=Quick, 1=Smart Text, 2=Receipt
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var amountText by remember(existing) {
        mutableStateOf(existing?.amount?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: "")
    }
    var type by remember(existing) { mutableStateOf(existing?.type ?: "expense") }
    var categoryId by remember(existing) { mutableStateOf(existing?.categoryId ?: "food") }
    var dateIso by remember(existing) { mutableStateOf(existing?.dateIso ?: Formatters.todayIso()) }
    var recurring by remember(existing) { mutableStateOf(existing?.recurring ?: false) }
    var note by remember(existing) { mutableStateOf(existing?.note ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var parsedBanner by remember { mutableStateOf<String?>(null) }

    var smartText by remember { mutableStateOf("") }
    var selectedReceiptUri by remember { mutableStateOf<Uri?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val applyDraft: (ParsedTransactionDraft) -> Unit = { draft ->
        title = draft.title
        amountText = draft.amount.toString()
        type = draft.type
        categoryId = draft.categoryId
        recurring = draft.recurring
        note = draft.note
        errorMsg = null
        parsedBanner = strings.parsedNotice
        activeTab = 0
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedReceiptUri = uri
            errorMsg = null
            onExtractReceipt(uri) { draft, err ->
                if (draft != null) {
                    applyDraft(draft)
                    parsedBanner = strings.receiptReady
                } else {
                    errorMsg = err ?: strings.errorInvalidAmount
                }
            }
        }
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) strings.addSheetTitle else strings.editSheetTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (existing != null) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("delete_transaction_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings.deleteAction,
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (existing == null) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf(strings.tabQuick, strings.tabSmartText, strings.tabReceipt).forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = activeTab == idx,
                            onClick = { activeTab = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                            modifier = Modifier.testTag("add_tab_$idx")
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
                }
            }

            when (activeTab) {
                1 -> {
                    if (!isLiveGeminiEnabled) {
                        AiSampleNoticeBanner(compact = true)
                    }
                    Text(
                        text = strings.smartTextPrompt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val exCoffeeAmt = Formatters.formatMoney(6.80, currency, language)
                    val exBonusAmt = Formatters.formatCompactMoney(450.0, currency, language)
                    val exGroceryAmt = Formatters.formatMoney(64.50, currency, language)
                    val example1 = when (language) {
                        "en" -> "Coffee and pastry $exCoffeeAmt"
                        "es" -> "Café y tostada $exCoffeeAmt"
                        else -> "Café et croissant $exCoffeeAmt"
                    }
                    val example2 = when (language) {
                        "en" -> "Freelance bonus $exBonusAmt"
                        "es" -> "Bonus freelance $exBonusAmt"
                        else -> "Prime projet $exBonusAmt"
                    }
                    val smartHint = when (language) {
                        "en" -> "e.g., Groceries $exGroceryAmt today"
                        "es" -> "Ej.: Supermercado $exGroceryAmt hoy"
                        else -> "Ex : Courses bio $exGroceryAmt aujourd'hui"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistChip(
                            onClick = { smartText = example1 },
                            label = { Text(example1) }
                        )
                        AssistChip(
                            onClick = { smartText = example2 },
                            label = { Text(example2) }
                        )
                    }
                    OutlinedTextField(
                        value = smartText,
                        onValueChange = { smartText = it },
                        placeholder = { Text(smartHint) },
                        minLines = 2,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("smart_text_input")
                    )
                    Button(
                        onClick = {
                            errorMsg = null
                            onParseSmartText(smartText) { draft, err ->
                                if (draft != null) applyDraft(draft)
                                else errorMsg = err ?: strings.errorInvalidAmount
                            }
                        },
                        enabled = smartText.isNotBlank() && !isParsing,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("smart_text_parse_button")
                    ) {
                        if (isParsing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.smartTextAction)
                        }
                    }
                    if (errorMsg != null) {
                        Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }

                2 -> {
                    if (!isLiveGeminiEnabled) {
                        AiSampleNoticeBanner(compact = true)
                    }
                    Text(
                        text = strings.receiptPrompt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (selectedReceiptUri != null) {
                        AsyncImage(
                            model = selectedReceiptUri,
                            contentDescription = strings.tabReceipt,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(16.dp))
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isParsing,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("pick_receipt_button")
                    ) {
                        if (isParsing) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.receiptAnalyzing)
                        } else {
                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.receiptPickButton)
                        }
                    }
                    if (errorMsg != null) {
                        Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }

                else -> {
                    if (parsedBanner != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = parsedBanner!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = type == "expense",
                            onClick = {
                                type = "expense"
                                if (categoryId == "income") categoryId = "food"
                            },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.testTag("type_expense_button")
                        ) { Text(strings.typeExpense) }
                        SegmentedButton(
                            selected = type == "income",
                            onClick = {
                                type = "income"
                                categoryId = "income"
                            },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("type_income_button")
                        ) { Text(strings.typeIncome) }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            errorMsg = null
                        },
                        label = { Text(strings.fieldTitle) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("tx_title_input")
                    )

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { v ->
                            amountText = v.filter { it.isDigit() || it == '.' || it == ',' }
                            errorMsg = null
                        },
                        label = { Text(strings.fieldAmount) },
                        suffix = { Text(currency) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("tx_amount_input")
                    )

                    if (type == "expense") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = strings.fieldCategory,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                budgets.filter { it.id != "income" }.forEach { b ->
                                    FilterChip(
                                        selected = categoryId == b.id,
                                        onClick = { categoryId = b.id },
                                        label = { Text(CategoryVisuals.displayName(b, language)) }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = dateIso,
                        onValueChange = { dateIso = it },
                        label = { Text(strings.fieldDate) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.fieldRecurring,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = recurring,
                            onCheckedChange = { recurring = it },
                            modifier = Modifier.testTag("tx_recurring_switch")
                        )
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(strings.fieldNote) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (errorMsg != null) {
                        Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(50.dp)
                        ) { Text(strings.cancelAction) }
                        Button(
                            onClick = {
                                val amt = amountText.replace(',', '.').toDoubleOrNull()
                                when {
                                    title.isBlank() -> errorMsg = strings.errorEmptyTitle
                                    amt == null || amt <= 0.0 -> errorMsg = strings.errorInvalidAmount
                                    else -> {
                                        onSave(
                                            FsTransaction(
                                                id = existing?.id ?: "",
                                                title = title.trim(),
                                                amount = amt,
                                                type = type,
                                                categoryId = if (type == "income") "income" else categoryId,
                                                dateIso = dateIso.trim().ifBlank { Formatters.todayIso() },
                                                recurring = recurring,
                                                note = note.trim()
                                            )
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(50.dp).testTag("tx_save_button")
                        ) { Text(strings.saveAction) }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && existing != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deleteConfirmTitle) },
            text = { Text(strings.deleteConfirmBody) },
            confirmButton = {
                Button(onClick = {
                    showDeleteConfirm = false
                    onDelete(existing.id)
                }) { Text(strings.deleteAction) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.cancelAction) }
            }
        )
    }
}
