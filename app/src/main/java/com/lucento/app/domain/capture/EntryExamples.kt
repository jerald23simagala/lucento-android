package com.lucento.app.domain.capture

/**
 * The amounts in Lucento's typed examples, at a size that reads naturally in the person's own currency: "Lunch 250" is
 * lunch in pesos and a banquet in dollars. Only the size changes; these are never exchange rates, and nothing here is
 * recorded unless the person sends the example themselves. Whole numbers only, so an example reads the same whichever
 * decimal separator the phone uses.
 */
data class EntryExamples(
    val coffee: String,
    val lunch: String,
    val groceries: String,
    val dinner: String,
    val bus: String,
    val taxi: String,
    val salary: String,
    val transfer: String,
) {
    companion object {
        private val SMALL = EntryExamples("5", "12", "60", "35", "3", "18", "3000", "200")
        private val MEDIUM = EntryExamples("120", "250", "800", "650", "13", "180", "35000", "5000")
        private val LARGE = EntryExamples("5000", "12000", "60000", "35000", "3000", "18000", "3000000", "200000")

        /** Currencies where lunch costs hundreds. */
        private val HUNDREDS = setOf(
            "PHP", "INR", "THB", "TWD", "JPY", "RUB", "UAH", "TRY", "EGP", "MXN", "UYU", "DOP", "NIO", "HNL", "CZK", "ISK",
            "PKR", "BDT", "LKR", "NPR", "BTN", "MVR", "MUR", "KES", "ETB", "GMD", "DZD", "RSD", "MKD", "ALL", "JMD", "AFN",
            "KGS", "MDL", "HTG", "CVE", "SRD", "LRD", "SCR", "SEK", "NOK", "DKK", "STN", "SLE",
        )

        /** Currencies where lunch costs thousands. */
        private val THOUSANDS = setOf(
            "IDR", "VND", "KRW", "LAK", "KHR", "MMK", "IRR", "IQD", "LBP", "SYP", "UZS", "KZT", "MNT", "COP", "CLP", "PYG",
            "ARS", "CRC", "NGN", "TZS", "UGX", "RWF", "BIF", "MGA", "MWK", "GNF", "XOF", "XAF", "KMF", "DJF", "AOA",
            "CDF", "YER", "HUF", "AMD", "SOS", "SDG", "SSP", "VES",
        )

        /** Everything else, the dollar and the euro among them, is where lunch costs about ten. */
        fun forCurrency(code: String): EntryExamples = when (code) {
            in HUNDREDS -> MEDIUM
            in THOUSANDS -> LARGE
            else -> SMALL
        }
    }
}
