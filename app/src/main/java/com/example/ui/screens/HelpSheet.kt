package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.CleanCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.model.Formatters
import com.example.ui.theme.LocalSemanticColors

enum class HelpPage {
    QUICK_START,
    BUDGET_AI_TIPS,
    FAQ_PRIVACY
}

private data class HelpItem(
    val icon: ImageVector,
    val title: String,
    val body: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpPageSheet(
    page: HelpPage,
    language: String,
    currency: String = "EUR",
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val semantics = LocalSemanticColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val (pageTitle, pageSubtitle, items) = when (page) {
        HelpPage.QUICK_START -> Triple(
            strings.helpPage1Title,
            strings.helpPage1Subtitle,
            quickStartItems(language, currency)
        )
        HelpPage.BUDGET_AI_TIPS -> Triple(
            strings.helpPage2Title,
            strings.helpPage2Subtitle,
            budgetTipsItems(language)
        )
        HelpPage.FAQ_PRIVACY -> Triple(
            strings.helpPage3Title,
            strings.helpPage3Subtitle,
            faqPrivacyItems(language)
        )
    }

    ModalBottomSheet(
        onDismissRequest = onBack,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("help_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.backAction
                    )
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pageTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = pageSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items.forEachIndexed { idx, item ->
                    CleanCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("help_card_${page.name.lowercase()}_$idx")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = item.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = semantics.cardBorder.copy(alpha = 0.7f))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.copyrightNotice,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp)
                    )
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

private fun quickStartItems(language: String, currency: String): List<HelpItem> {
    val sampleCoffee = Formatters.formatMoney(4.50, currency, language)
    return when (language) {
        "fr" -> listOf(
            HelpItem(
                Icons.Rounded.Speed,
                "1. Lire le « Reste à vivre »",
                "Sur l'onglet Accueil, votre solde disponible correspond à vos revenus moins vos dépenses et votre épargne. La jauge circulaire indique le rythme de consommation du mois."
            ),
            HelpItem(
                Icons.Rounded.ReceiptLong,
                "2. Ajouter une opération en 3 modes",
                "Appuyez sur le bouton + pour saisir via le formulaire rapide, une phrase naturelle (ex. « Café $sampleCoffee ») ou en sélectionnant une photo de ticket."
            ),
            HelpItem(
                Icons.Rounded.PieChart,
                "3. Suivre vos plafonds par catégorie",
                "Dans Budget, touchez l'icône crayon pour adapter le plafond mensuel de chaque catégorie. Les barres passent à l'ambre à 80 % puis au corail en cas de dépassement."
            ),
            HelpItem(
                Icons.Rounded.CurrencyExchange,
                "4. Changer de langue et de devise",
                "Ouvrez les Réglages pour basculer instantanément entre Français, English et Español, et choisir parmi 226 devises mondiales avec recherche."
            )
        )
        "es" -> listOf(
            HelpItem(
                Icons.Rounded.Speed,
                "1. Entender tu saldo disponible",
                "En Inicio, el disponible equivale a tus ingresos menos gastos y ahorro. El arco circular muestra el ritmo de consumo del mes."
            ),
            HelpItem(
                Icons.Rounded.ReceiptLong,
                "2. Registrar movimientos de 3 formas",
                "Pulsa el botón + para añadir mediante formulario rápido, una frase natural (ej. « Café $sampleCoffee ») o eligiendo la foto de un recibo."
            ),
            HelpItem(
                Icons.Rounded.PieChart,
                "3. Ajustar límites por categoría",
                "En Presupuesto, toca el lápiz para modificar el límite mensual de cada categoría. La barra cambia a ámbar al 80% y a rojo si se supera."
            ),
            HelpItem(
                Icons.Rounded.CurrencyExchange,
                "4. Cambiar idioma y moneda",
                "Abre Ajustes para alternar al instante entre Français, English y Español, y elegir entre 226 monedas mundiales con buscador."
            )
        )
        else -> listOf(
            HelpItem(
                Icons.Rounded.Speed,
                "1. Read your Safe-to-Spend",
                "On Home, your available buffer equals income minus spending and savings. The circular gauge shows how quickly you are pacing through the month."
            ),
            HelpItem(
                Icons.Rounded.ReceiptLong,
                "2. Log entries in 3 ways",
                "Tap + to add via the quick form, natural language text (e.g., \"Coffee $sampleCoffee\"), or by selecting a receipt photo."
            ),
            HelpItem(
                Icons.Rounded.PieChart,
                "3. Tune category monthly caps",
                "Inside Budget, tap the pencil icon to adjust any category limit. Progress bars turn amber at 80% and coral if exceeded."
            ),
            HelpItem(
                Icons.Rounded.CurrencyExchange,
                "4. Switch language & currency",
                "Open Settings to swap instantly between Français, English, and Español, and pick from 226 searchable world currencies."
            )
        )
    }
}

private fun budgetTipsItems(language: String): List<HelpItem> = when (language) {
    "fr" -> listOf(
        HelpItem(
            Icons.Rounded.PieChart,
            "La règle 50 / 30 / 20",
            "Essayez de répartir vos revenus entre 50 % pour les besoins essentiels (logement, alimentation, transport), 30 % pour les envies et 20 % pour l'épargne."
        ),
        HelpItem(
            Icons.Rounded.Repeat,
            "Traquer les abonnements invisibles",
            "Activez l'interrupteur « récurrent » sur vos factures mensuelles. ClearSpend calcule automatiquement leur impact sur l'année complète dans l'onglet Budget."
        ),
        HelpItem(
            Icons.Rounded.Savings,
            "Alimenter vos objectifs chaque début de mois",
            "Transférer votre épargne dès la réception du salaire transforme votre reste à vivre en un montant que vous pouvez dépenser sans culpabilité."
        ),
        HelpItem(
            Icons.Rounded.AutoAwesome,
            "Comment fonctionnent les analyses IA",
            "Les analyses proactives, la lecture de reçus et le Coach Budget fonctionnent en continu pour vous offrir des recommandations personnalisées en toute sécurité."
        )
    )
    "es" -> listOf(
        HelpItem(
            Icons.Rounded.PieChart,
            "La regla 50 / 30 / 20",
            "Procura repartir tus ingresos en 50% necesidades básicas (vivienda, comida, transporte), 30% ocio y 20% ahorro."
        ),
        HelpItem(
            Icons.Rounded.Repeat,
            "Detectar suscripciones olvidadas",
            "Activa la opción « recurrente » en tus pagos mensuales. ClearSpend calcula automáticamente su coste anual en la pestaña Presupuesto."
        ),
        HelpItem(
            Icons.Rounded.Savings,
            "Aportar a tus metas a principio de mes",
            "Apartar el ahorro al cobrar convierte tu saldo disponible en dinero que puedes usar con total tranquilidad."
        ),
        HelpItem(
            Icons.Rounded.AutoAwesome,
            "Cómo funcionan los análisis de IA",
            "Los análisis proactivos, la lectura de recibos y el Coach funcionan de forma continua para ofrecerte recomendaciones personalizadas con total seguridad."
        )
    )
    else -> listOf(
        HelpItem(
            Icons.Rounded.PieChart,
            "The 50 / 30 / 20 rule",
            "Aim to allocate 50% of income to essentials (housing, food, transport), 30% to discretionary lifestyle, and 20% to savings goals."
        ),
        HelpItem(
            Icons.Rounded.Repeat,
            "Spot silent subscriptions",
            "Toggle \"recurring\" on monthly bills. ClearSpend automatically totals their full annualized cost inside the Budget tab."
        ),
        HelpItem(
            Icons.Rounded.Savings,
            "Pay yourself first",
            "Moving savings aside at the start of the month turns your Safe-to-Spend number into guilt-free spending room."
        ),
        HelpItem(
            Icons.Rounded.AutoAwesome,
            "How AI insights work",
            "Proactive insights, receipt scanning, and the Budget Coach work seamlessly in real time to deliver personalized guidance with built-in protection."
        )
    )
}

private fun faqPrivacyItems(language: String): List<HelpItem> = when (language) {
    "fr" -> listOf(
        HelpItem(
            Icons.Rounded.Lock,
            "Où sont enregistrées mes données ?",
            "Vos opérations, budgets et objectifs sont synchronisés en privé sur votre compte Google. Aucun mot de passe n'est jamais demandé ni enregistré."
        ),
        HelpItem(
            Icons.Rounded.ReceiptLong,
            "Confidentialité de vos photos",
            "Lorsque vous importez un reçu, ClearSpend accède uniquement à l'image que vous sélectionnez."
        ),
        HelpItem(
            Icons.Rounded.CurrencyExchange,
            "Est-ce que changer de devise convertit les montants ?",
            "Non, le sélecteur de devise change le symbole et le format d'affichage (par ex. sans décimales pour JPY, KRW, XOF ou XAF) sans altérer les chiffres que vous avez saisis."
        ),
        HelpItem(
            Icons.Rounded.HelpOutline,
            "Comment repartir de zéro ?",
            "Dans les Réglages, utilisez « Effacer toutes les opérations » pour vider l'historique ou « Réinitialiser les données de départ » pour retrouver une base propre."
        ),
        HelpItem(
            Icons.Rounded.SupportAgent,
            "Besoin d'aide ou une suggestion ?",
            "Écrivez-nous à support.clearspend@gmail.com — nous répondons avec plaisir pour vous accompagner."
        )
    )
    "es" -> listOf(
        HelpItem(
            Icons.Rounded.Lock,
            "¿Dónde se guardan mis datos?",
            "Tus movimientos, presupuestos y metas se sincronizan en privado con tu cuenta de Google. Nunca pedimos ni guardamos contraseñas."
        ),
        HelpItem(
            Icons.Rounded.ReceiptLong,
            "Privacidad de tus fotos",
            "Al importar un recibo, ClearSpend solo accede a la imagen concreta que tú seleccionas."
        ),
        HelpItem(
            Icons.Rounded.CurrencyExchange,
            "¿Cambiar de moneda convierte los importes?",
            "No, el selector cambia el símbolo y el formato (por ej. sin decimales en JPY, KRW, XOF o XAF) sin modificar tus cifras guardadas."
        ),
        HelpItem(
            Icons.Rounded.HelpOutline,
            "¿Cómo empezar desde cero?",
            "En Ajustes, pulsa « Borrar todos los movimientos » para vaciar el historial o « Restaurar datos iniciales » para recuperar una base limpia."
        ),
        HelpItem(
            Icons.Rounded.SupportAgent,
            "¿Necesitas ayuda o tienes una idea?",
            "Escríbenos a support.clearspend@gmail.com — estaremos encantados de ayudarte."
        )
    )
    else -> listOf(
        HelpItem(
            Icons.Rounded.Lock,
            "Where is my data stored?",
            "Your transactions, budgets, and goals sync privately with your Google account. No password is ever requested or stored."
        ),
        HelpItem(
            Icons.Rounded.ReceiptLong,
            "Privacy for your photos",
            "When you import a receipt, ClearSpend only accesses the specific image you choose."
        ),
        HelpItem(
            Icons.Rounded.CurrencyExchange,
            "Does switching currency convert amounts?",
            "No, selecting a currency updates the symbol and decimal format (e.g., 0 decimals for JPY, KRW, XOF, or XAF) without modifying your recorded numbers."
        ),
        HelpItem(
            Icons.Rounded.HelpOutline,
            "How do I start fresh?",
            "In Settings, tap \"Clear all transactions\" to empty your ledger or \"Restore starter data\" to reset to a clean baseline."
        ),
        HelpItem(
            Icons.Rounded.SupportAgent,
            "Need help or feedback?",
            "Reach us anytime at support.clearspend@gmail.com — we are happy to help."
        )
    )
}
