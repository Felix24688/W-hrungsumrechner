package com.example.data.model

enum class CurrencyRegion {
    EUROPE,
    ASIA,
    AMERICAS,
    OTHER
}

data class CurrencyInfo(
    val code: String,
    val nameDe: String,
    val countryDe: String,
    val symbol: String,
    val flagEmoji: String,
    val region: CurrencyRegion,
    val isHighMagnitude: Boolean = false,
    val defaultFavorite: Boolean = false,
    val seedRatePerUsd: Double
)

data class CurrencyItem(
    val info: CurrencyInfo,
    val ratePerUsd: Double,
    val isFavorite: Boolean,
    val favoriteOrder: Int,
    val updatedAtMillis: Long,
    val isLiveSynced: Boolean
)

object CurrencyCatalog {
    val all: List<CurrencyInfo> = listOf(
        // Major & Default Favorites
        CurrencyInfo("EUR", "Euro", "Eurozone / Deutschland", "€", "🇪🇺", CurrencyRegion.EUROPE, false, true, 0.92),
        CurrencyInfo("USD", "US-Dollar", "Vereinigte Staaten", "$", "🇺🇸", CurrencyRegion.AMERICAS, false, true, 1.0),
        CurrencyInfo("CHF", "Schweizer Franken", "Schweiz", "CHF", "🇨🇭", CurrencyRegion.EUROPE, false, true, 0.88),
        CurrencyInfo("GBP", "Britisches Pfund", "Vereinigtes Königreich", "£", "🇬🇧", CurrencyRegion.EUROPE, false, true, 0.79),
        CurrencyInfo("JPY", "Japanischer Yen", "Japan", "¥", "🇯🇵", CurrencyRegion.ASIA, true, true, 154.0),
        CurrencyInfo("THB", "Thailändischer Baht", "Thailand", "฿", "🇹🇭", CurrencyRegion.ASIA, false, true, 34.5),
        CurrencyInfo("VND", "Vietnamesischer Dong", "Vietnam", "₫", "🇻🇳", CurrencyRegion.ASIA, true, true, 25400.0),
        CurrencyInfo("IDR", "Indonesische Rupiah", "Indonesien / Bali", "Rp", "🇮🇩", CurrencyRegion.ASIA, true, true, 15850.0),

        // Europe
        CurrencyInfo("PLN", "Polnischer Zloty", "Polen", "zł", "🇵🇱", CurrencyRegion.EUROPE, false, false, 4.02),
        CurrencyInfo("CZK", "Tschechische Krone", "Tschechien", "Kč", "🇨🇿", CurrencyRegion.EUROPE, false, false, 23.4),
        CurrencyInfo("HUF", "Ungarischer Forint", "Ungarn", "Ft", "🇭🇺", CurrencyRegion.EUROPE, true, false, 378.0),
        CurrencyInfo("SEK", "Schwedische Krone", "Schweden", "kr", "🇸🇪", CurrencyRegion.EUROPE, false, false, 10.75),
        CurrencyInfo("NOK", "Norwegische Krone", "Norwegen", "kr", "🇳🇴", CurrencyRegion.EUROPE, false, false, 11.05),
        CurrencyInfo("DKK", "Dänische Krone", "Dänemark", "kr", "🇩🇰", CurrencyRegion.EUROPE, false, false, 6.87),
        CurrencyInfo("TRY", "Türkische Lira", "Türkei", "₺", "🇹🇷", CurrencyRegion.EUROPE, false, false, 34.4),
        CurrencyInfo("ISK", "Isländische Krone", "Island", "kr", "🇮🇸", CurrencyRegion.EUROPE, true, false, 138.0),
        CurrencyInfo("RON", "Rumänischer Leu", "Rumänien", "lei", "🇷🇴", CurrencyRegion.EUROPE, false, false, 4.58),
        CurrencyInfo("BGN", "Bulgarischer Lew", "Bulgarien", "лв", "🇧🇬", CurrencyRegion.EUROPE, false, false, 1.80),
        CurrencyInfo("RSD", "Serbischer Dinar", "Serbien", "дин.", "🇷🇸", CurrencyRegion.EUROPE, true, false, 108.0),
        CurrencyInfo("ALL", "Albanischer Lek", "Albanien", "L", "🇦🇱", CurrencyRegion.EUROPE, true, false, 92.5),
        CurrencyInfo("BAM", "Konvertible Mark", "Bosnien & Herzegowina", "KM", "🇧🇦", CurrencyRegion.EUROPE, false, false, 1.80),
        CurrencyInfo("UAH", "Ukrainische Hrywnja", "Ukraine", "₴", "🇺🇦", CurrencyRegion.EUROPE, false, false, 41.3),
        CurrencyInfo("GEL", "Georgischer Lari", "Georgien", "₾", "🇬🇪", CurrencyRegion.EUROPE, false, false, 2.72),

        // Asia & Pacific
        CurrencyInfo("KRW", "Südkoreanischer Won", "Südkorea", "₩", "🇰🇷", CurrencyRegion.ASIA, true, false, 1390.0),
        CurrencyInfo("CNY", "Chinesischer Yuan", "China", "¥", "🇨🇳", CurrencyRegion.ASIA, false, false, 7.22),
        CurrencyInfo("HKD", "Hongkong-Dollar", "Hongkong", "HK$", "🇭🇰", CurrencyRegion.ASIA, false, false, 7.78),
        CurrencyInfo("TWD", "Neuer Taiwan-Dollar", "Taiwan", "NT$", "🇹🇼", CurrencyRegion.ASIA, false, false, 32.4),
        CurrencyInfo("SGD", "Singapur-Dollar", "Singapur", "S$", "🇸🇬", CurrencyRegion.ASIA, false, false, 1.34),
        CurrencyInfo("MYR", "Malaysischer Ringgit", "Malaysia", "RM", "🇲🇾", CurrencyRegion.ASIA, false, false, 4.42),
        CurrencyInfo("PHP", "Philippinischer Peso", "Philippinen", "₱", "🇵🇭", CurrencyRegion.ASIA, false, false, 58.6),
        CurrencyInfo("INR", "Indische Rupie", "Indien", "₹", "🇮🇳", CurrencyRegion.ASIA, false, false, 84.4),
        CurrencyInfo("LKR", "Sri-Lanka-Rupie", "Sri Lanka", "Rs", "🇱🇰", CurrencyRegion.ASIA, true, false, 293.0),
        CurrencyInfo("NPR", "Nepalesische Rupie", "Nepal", "Rs", "🇳🇵", CurrencyRegion.ASIA, true, false, 135.0),
        CurrencyInfo("PKR", "Pakistanische Rupie", "Pakistan", "Rs", "🇵🇰", CurrencyRegion.ASIA, true, false, 278.0),
        CurrencyInfo("BDT", "Bangladesch-Taka", "Bangladesch", "৳", "🇧🇩", CurrencyRegion.ASIA, true, false, 119.5),
        CurrencyInfo("KHR", "Kambodschanischer Riel", "Kambodscha", "៛", "🇰🇭", CurrencyRegion.ASIA, true, false, 4050.0),
        CurrencyInfo("LAK", "Laotischer Kip", "Laos", "₭", "🇱🇦", CurrencyRegion.ASIA, true, false, 21900.0),
        CurrencyInfo("MMK", "Myanmar-Kyat", "Myanmar", "Ks", "🇲🇲", CurrencyRegion.ASIA, true, false, 2100.0),
        CurrencyInfo("MNT", "Mongolischer Tögrög", "Mongolei", "₮", "🇲🇳", CurrencyRegion.ASIA, true, false, 3420.0),
        CurrencyInfo("UZS", "Usbekischer Som", "Usbekistan", "soʻm", "🇺🇿", CurrencyRegion.ASIA, true, false, 12800.0),
        CurrencyInfo("KZT", "Kasachischer Tenge", "Kasachstan", "₸", "🇰🇿", CurrencyRegion.ASIA, true, false, 492.0),
        CurrencyInfo("AED", "VAE-Dirham", "Vereinigte Arabische Emirate", "د.إ", "🇦🇪", CurrencyRegion.ASIA, false, false, 3.67),
        CurrencyInfo("SAR", "Saudi-Riyal", "Saudi-Arabien", "﷼", "🇸🇦", CurrencyRegion.ASIA, false, false, 3.75),
        CurrencyInfo("QAR", "Katar-Riyal", "Katar", "﷼", "🇶🇦", CurrencyRegion.ASIA, false, false, 3.64),
        CurrencyInfo("OMR", "Omanischer Rial", "Oman", "ر.ع.", "🇴🇲", CurrencyRegion.ASIA, false, false, 0.385),
        CurrencyInfo("JOD", "Jordanischer Dinar", "Jordanien", "د.ا", "🇯🇴", CurrencyRegion.ASIA, false, false, 0.709),
        CurrencyInfo("ILS", "Israelischer Schekel", "Israel", "₪", "🇮🇱", CurrencyRegion.ASIA, false, false, 3.72),

        // Americas
        CurrencyInfo("CAD", "Kanadischer Dollar", "Kanada", "C$", "🇨🇦", CurrencyRegion.AMERICAS, false, false, 1.39),
        CurrencyInfo("MXN", "Mexikanischer Peso", "Mexiko", "Mex$", "🇲🇽", CurrencyRegion.AMERICAS, false, false, 20.3),
        CurrencyInfo("BRL", "Brasilianischer Real", "Brasilien", "R$", "🇧🇷", CurrencyRegion.AMERICAS, false, false, 5.78),
        CurrencyInfo("COP", "Kolumbianischer Peso", "Kolumbien", "Col$", "🇨🇴", CurrencyRegion.AMERICAS, true, false, 4390.0),
        CurrencyInfo("CLP", "Chilenischer Peso", "Chile", "CLP$", "🇨🇱", CurrencyRegion.AMERICAS, true, false, 975.0),
        CurrencyInfo("ARS", "Argentinischer Peso", "Argentinien", "ARS$", "🇦🇷", CurrencyRegion.AMERICAS, true, false, 1005.0),
        CurrencyInfo("PEN", "Peruanischer Sol", "Peru", "S/", "🇵🇪", CurrencyRegion.AMERICAS, false, false, 3.78),
        CurrencyInfo("PYG", "Paraguayischer Guaraní", "Paraguay", "₲", "🇵🇾", CurrencyRegion.AMERICAS, true, false, 7800.0),
        CurrencyInfo("UYU", "Uruguayischer Peso", "Uruguay", "\$U", "🇺🇾", CurrencyRegion.AMERICAS, false, false, 42.5),
        CurrencyInfo("CRC", "Costa-Rica-Colón", "Costa Rica", "₡", "🇨🇷", CurrencyRegion.AMERICAS, true, false, 512.0),
        CurrencyInfo("DOP", "Dominikanischer Peso", "Dominikanische Republik", "RD$", "🇩🇴", CurrencyRegion.AMERICAS, false, false, 60.2),
        CurrencyInfo("JMD", "Jamaika-Dollar", "Jamaika", "J$", "🇯🇲", CurrencyRegion.AMERICAS, true, false, 158.0),

        // Oceania & Africa
        CurrencyInfo("AUD", "Australischer Dollar", "Australien", "A$", "🇦🇺", CurrencyRegion.OTHER, false, false, 1.53),
        CurrencyInfo("NZD", "Neuseeland-Dollar", "Neuseeland", "NZ$", "🇳🇿", CurrencyRegion.OTHER, false, false, 1.69),
        CurrencyInfo("ZAR", "Südafrikanischer Rand", "Südafrika", "R", "🇿🇦", CurrencyRegion.OTHER, false, false, 18.1),
        CurrencyInfo("EGP", "Ägyptisches Pfund", "Ägypten", "E£", "🇪🇬", CurrencyRegion.OTHER, false, false, 49.3),
        CurrencyInfo("MAD", "Marokkanischer Dirham", "Marokko", "DH", "🇲🇦", CurrencyRegion.OTHER, false, false, 9.95),
        CurrencyInfo("TND", "Tunesischer Dinar", "Tunesien", "DT", "🇹🇳", CurrencyRegion.OTHER, false, false, 3.12),
        CurrencyInfo("KES", "Kenianischer Schilling", "Kenia", "KSh", "🇰🇪", CurrencyRegion.OTHER, true, false, 129.0),
        CurrencyInfo("TZS", "Tansania-Schilling", "Tansania", "TSh", "🇹🇿", CurrencyRegion.OTHER, true, false, 2680.0),
        CurrencyInfo("NGN", "Nigerianische Naira", "Nigeria", "₦", "🇳🇬", CurrencyRegion.OTHER, true, false, 1660.0),
        CurrencyInfo("MUR", "Mauritius-Rupie", "Mauritius", "₨", "🇲🇺", CurrencyRegion.OTHER, false, false, 46.5),
        CurrencyInfo("NAD", "Namibia-Dollar", "Namibia", "N$", "🇳🇦", CurrencyRegion.OTHER, false, false, 18.1),
        CurrencyInfo("FJD", "Fidschi-Dollar", "Fidschi", "FJ$", "🇫🇯", CurrencyRegion.OTHER, false, false, 2.27)
    )

    val byCode: Map<String, CurrencyInfo> = all.associateBy { it.code }
}
