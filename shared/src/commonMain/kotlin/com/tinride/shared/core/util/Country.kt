package com.tinride.shared.core.util



data class Country(
    val name: String,
    val countryCode: String,
    val region: String,
    val flag: String,
    val phonePrefix: List<String>
){
    companion object {
        fun detectCountry(raw: String): Country? {
            val number = raw.filter { it.isDigit() || it == '+' }

            // 1. Try matching by country code (+234)
            countries.forEach { country ->
                if (number.startsWith(country.countryCode.replace("+", "")) ||
                    number.startsWith(country.countryCode)) {
                    return country
                }
            }

            // Remove leading zero for local numbers
            val local = if (number.startsWith("0")) number.drop(1) else number

            // 2. Try matching by prefix + length rules
            countries.forEach { country ->
                // Determine valid local length by country
                val expectedLength = when (country.region) {
                    "NG" -> 10..11
                    "NE" -> 8..8
                    "GH" -> 9..9
                    else -> 7..12  // default fallback
                }

                if (local.length in expectedLength &&
                    country.phonePrefix.any { local.startsWith(it) }) {
                    return country
                }
            }

            return null
        }
    }
}

val countries: List<Country> = listOf(
    Country(
        name = "Nigeria", countryCode = "+234", flag = "🇳🇬", region = "NG",
        phonePrefix = listOf(
            "70", "80", "81", "90", "91",
            "701", "703", "706", "708",
            "802", "805", "807", "809",
            "812", "814", "816", "818",
            "901", "903", "906", "913", "916"
        )
    ),
    Country(
        name = "Niger",
        countryCode = "+227",
        flag = "🇳🇪",
        region = "NE",
        phonePrefix = listOf("2", "8", "9")
    ),
    Country(
        name = "Ghana", countryCode = "+233", flag = "🇬🇭", region = "GH", phonePrefix = listOf(
            "20", "23", "24", "26", "27", "28",
            "50", "54", "55", "59"
        )
    ),
)
