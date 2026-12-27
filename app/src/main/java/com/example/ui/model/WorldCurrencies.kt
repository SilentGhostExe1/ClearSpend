package com.example.ui.model

import androidx.compose.runtime.Immutable
import java.util.Currency
import java.util.Locale

@Immutable
data class CurrencyOption(
    val code: String,
    val symbol: String,
    val nameFr: String,
    val nameEn: String,
    val nameEs: String = nameEn,
    val isPopular: Boolean
) {
    fun displayName(language: String): String = when (language) {
        "fr" -> nameFr
        "es" -> nameEs
        else -> nameEn
    }

    fun matches(query: String): Boolean {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return true
        return code.lowercase(Locale.ROOT).contains(q) ||
            symbol.lowercase(Locale.ROOT).contains(q) ||
            nameFr.lowercase(Locale.ROOT).contains(q) ||
            nameEn.lowercase(Locale.ROOT).contains(q) ||
            nameEs.lowercase(Locale.ROOT).contains(q)
    }
}

object WorldCurrencies {
    private val POPULAR_CODES = listOf(
        "EUR", "USD", "CAD", "CHF", "GBP",
        "HTG", "XOF", "XAF", "MAD", "DZD", "TND",
        "JPY", "CNY", "BRL", "MXN", "AUD", "INR"
    )

    // Non-circulating, precious metals, testing, or accounting/funds pseudo-codes to exclude
    private val EXCLUDED_CODES = setOf(
        "XAG", "XAU", "XBA", "XBB", "XBC", "XBD", "XDR", "XPD", "XPT",
        "XSU", "XTS", "XUA", "XXX", "XFO", "XFU", "USN", "USS",
        "BOV", "CHE", "CHW", "CLF", "COU", "MXV", "UYI", "UYW",
        "VED", "SLE", "BYR", "MRO", "STD", "VEF", "ZWL", "HRK", "BGN",
        "AZM", "CYP", "EEK", "GHC", "LTL", "LVL", "MTL", "ROL", "SDD",
        "SIT", "SKK", "SRG", "TRL", "TMM", "VEB", "ZMK", "ZWN", "ZWR",
        "AON", "AOR", "ATS", "BEF", "DEM", "ESP", "FIM", "FRF", "GRD",
        "IEP", "ITL", "LUF", "NLG", "PTE", "CSD", "YUM", "ZWD", "SLL",
        "CUC", "SVC", "MGF", "TPE", "AYM", "BGL", "BRB", "BRN", "BRR",
        "RUR", "TJR", "ZAL"
    )

    // Curated French/English fallback labels for key currencies in case ICU lacks any label
    private val NAME_OVERRIDES_FR = mapOf(
        "EUR" to "Euro",
        "USD" to "Dollar américain",
        "CAD" to "Dollar canadien",
        "CHF" to "Franc suisse",
        "GBP" to "Livre sterling",
        "HTG" to "Gourde haïtienne",
        "XOF" to "Franc CFA (BCEAO - Afrique de l'Ouest)",
        "XAF" to "Franc CFA (BEAC - Afrique centrale)",
        "MAD" to "Dirham marocain",
        "DZD" to "Dinar algérien",
        "TND" to "Dinar tunisien",
        "DOP" to "Peso dominicain",
        "XCD" to "Dollar des Caraïbes orientales",
        "JMD" to "Dollar jamaïcain",
        "JPY" to "Yen japonais",
        "CNY" to "Yuan chinois",
        "BRL" to "Réal brésilien",
        "MXN" to "Peso mexicain",
        "AUD" to "Dollar australien",
        "INR" to "Roupie indienne",
        "CDF" to "Franc congolais",
        "GNF" to "Franc guinéen",
        "MGA" to "Ariary malgache",
        "RWF" to "Franc rwandais",
        "BIF" to "Franc burundais",
        "DJF" to "Franc djiboutien",
        "KMF" to "Franc comorien",
        "MUR" to "Roupie mauricienne",
        "SCR" to "Roupie seychelloise",
        "NGN" to "Naira nigérian",
        "GHS" to "Cedi ghanéen",
        "KES" to "Shilling kényan",
        "ZAR" to "Rand sud-africain",
        "EGP" to "Livre égyptienne",
        "AED" to "Dirham des Émirats arabes unis",
        "SAR" to "Riyal saoudien",
        "QAR" to "Riyal qatari",
        "TRY" to "Livre turque",
        "KRW" to "Won sud-coréen",
        "SGD" to "Dollar de Singapour",
        "HKD" to "Dollar de Hong Kong",
        "NZD" to "Dollar néo-zélandais",
        "SEK" to "Couronne suédoise",
        "NOK" to "Couronne norvégienne",
        "DKK" to "Couronne danoise",
        "PLN" to "Zloty polonais",
        "CZK" to "Couronne tchèque",
        "HUF" to "Forint hongrois",
        "RON" to "Leu roumain"
    )

    private val NAME_OVERRIDES_ES = mapOf(
        "EUR" to "Euro",
        "USD" to "Dólar estadounidense",
        "CAD" to "Dólar canadiense",
        "CHF" to "Franco suizo",
        "GBP" to "Libra esterlina",
        "HTG" to "Gourde haitiano",
        "XOF" to "Franco CFA (África Occidental)",
        "XAF" to "Franco CFA (África Central)",
        "MAD" to "Dírham marroquí",
        "DZD" to "Dinar argelino",
        "TND" to "Dinar tunecino",
        "DOP" to "Peso dominicano",
        "XCD" to "Dólar del Caribe Oriental",
        "JMD" to "Dólar jamaiquino",
        "JPY" to "Yen japonés",
        "CNY" to "Yuan chino",
        "BRL" to "Real brasileño",
        "MXN" to "Peso mexicano",
        "AUD" to "Dólar australiano",
        "INR" to "Rupia india",
        "ARS" to "Peso argentino",
        "CLP" to "Peso chileno",
        "COP" to "Peso colombiano",
        "PEN" to "Sol peruano",
        "UYU" to "Peso uruguayo",
        "CRC" to "Colón costarricense",
        "GTQ" to "Quetzal guatemalteco",
        "HNL" to "Lempira hondureño",
        "NIO" to "Córdoba nicaragüense",
        "PYG" to "Guaraní paraguayo",
        "BOB" to "Boliviano",
        "VES" to "Bolívar venezolano",
        "CUP" to "Peso cubano"
    )

    // Ensure a comprehensive set of 150+ active ISO-4217 codes even on minimal JVM/Android ICU builds
    private val KNOWN_ACTIVE_CODES = setOf(
        "AED", "AFN", "ALL", "AMD", "ANG", "AOA", "ARS", "AUD", "AWG", "AZN",
        "BAM", "BBD", "BDT", "BHD", "BIF", "BMD", "BND", "BOB", "BRL", "BSD",
        "BTN", "BWP", "BYN", "BZD", "CAD", "CDF", "CHF", "CLP", "CNY", "COP",
        "CRC", "CUP", "CVE", "CZK", "DJF", "DKK", "DOP", "DZD", "EGP", "ERN",
        "ETB", "EUR", "FJD", "FKP", "GBP", "GEL", "GHS", "GIP", "GMD", "GNF",
        "GTQ", "GYD", "HKD", "HNL", "HTG", "HUF", "IDR", "ILS", "INR", "IQD",
        "IRR", "ISK", "JMD", "JOD", "JPY", "KES", "KGS", "KHR", "KMF", "KPW",
        "KRW", "KWD", "KYD", "KZT", "LAK", "LBP", "LKR", "LRD", "LSL", "LYD",
        "MAD", "MDL", "MGA", "MKD", "MMK", "MNT", "MOP", "MRU", "MUR", "MVR",
        "MWK", "MXN", "MYR", "MZN", "NAD", "NGN", "NIO", "NOK", "NPR", "NZD",
        "OMR", "PAB", "PEN", "PGK", "PHP", "PKR", "PLN", "PYG", "QAR", "RON",
        "RSD", "RUB", "RWF", "SAR", "SBD", "SCR", "SDG", "SEK", "SGD", "SHP",
        "SOS", "SRD", "SSP", "STN", "SYP", "SZL", "THB", "TJS", "TMT", "TND",
        "TOP", "TRY", "TTD", "TWD", "TZS", "UAH", "UGX", "USD", "UYU", "UZS",
        "VES", "VND", "VUV", "WST", "XAF", "XCD", "XOF", "XPF", "YER", "ZAR",
        "ZMW", "ZWG"
    )

    val all: List<CurrencyOption> by lazy {
        val systemCodes = runCatching {
            Currency.getAvailableCurrencies().map { it.currencyCode }
        }.getOrDefault(emptyList())

        val codes = (KNOWN_ACTIVE_CODES + systemCodes)
            .filter { it.length == 3 && it !in EXCLUDED_CODES && it.all(Char::isUpperCase) }
            .distinct()

        codes.mapNotNull { code ->
            runCatching {
                val currency = Currency.getInstance(code)
                val symbol = runCatching {
                    currency.getSymbol(Locale.FRANCE).takeIf { it.isNotBlank() && it != code }
                        ?: currency.getSymbol(Locale.US).takeIf { it.isNotBlank() }
                        ?: code
                }.getOrDefault(code)

                val esLocale = Locale.forLanguageTag("es")
                val nameFr = NAME_OVERRIDES_FR[code]
                    ?: currency.getDisplayName(Locale.FRENCH)
                        .replaceFirstChar { it.uppercase(Locale.FRENCH) }
                val nameEn = currency.getDisplayName(Locale.ENGLISH)
                    .replaceFirstChar { it.uppercase(Locale.ENGLISH) }
                val nameEs = NAME_OVERRIDES_ES[code]
                    ?: currency.getDisplayName(esLocale)
                        .replaceFirstChar { it.uppercase(esLocale) }

                CurrencyOption(
                    code = code,
                    symbol = symbol,
                    nameFr = nameFr,
                    nameEn = nameEn,
                    nameEs = nameEs,
                    isPopular = code in POPULAR_CODES
                )
            }.getOrNull()
        }.sortedWith(
            compareByDescending<CurrencyOption> { it.isPopular }
                .thenBy { POPULAR_CODES.indexOf(it.code).let { idx -> if (idx == -1) Int.MAX_VALUE else idx } }
                .thenBy { it.code }
        )
    }

    fun findByCode(code: String): CurrencyOption {
        return all.firstOrNull { it.code.equals(code, ignoreCase = true) }
            ?: CurrencyOption(
                code = code.uppercase(Locale.ROOT),
                symbol = code.uppercase(Locale.ROOT),
                nameFr = code.uppercase(Locale.ROOT),
                nameEn = code.uppercase(Locale.ROOT),
                nameEs = code.uppercase(Locale.ROOT),
                isPopular = false
            )
    }
}
