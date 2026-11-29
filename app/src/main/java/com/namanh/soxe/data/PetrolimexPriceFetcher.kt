package com.namanh.soxe.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

data class FuelPriceEntry(
    val name: String,
    val region1: Long,
    val region2: Long
)

object PetrolimexPriceFetcher {
    private const val SOURCE_URL = "https://webgia.com/gia-xang-dau/petrolimex/"

    private val ROW_REGEX = Regex(
        pattern = """<tr>\s*<th[^>]*>(?:<a[^>]*>)?([^<]+)(?:</a>)?</th>\s*<td[^>]*>\s*([\d.,]+)\s*</td>\s*<td[^>]*>\s*([\d.,]+)\s*</td>""",
        options = setOf(RegexOption.IGNORE_CASE)
    )

    suspend fun fetchPetrolimexPrices(): Result<List<FuelPriceEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(SOURCE_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }

            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("HTTP $code")
                }
                val html = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val entries = ROW_REGEX.findAll(html).mapNotNull { match ->
                    val name = match.groupValues[1].trim()
                    val r1 = match.groupValues[2].replace(".", "").replace(",", "").toLongOrNull()
                    val r2 = match.groupValues[3].replace(".", "").replace(",", "").toLongOrNull()
                    if (name.isNotEmpty() && r1 != null && r2 != null && r1 > 1000L) {
                        FuelPriceEntry(name = name, region1 = r1, region2 = r2)
                    } else {
                        null
                    }
                }.toList()

                if (entries.isEmpty()) {
                    error("Không tìm thấy bảng giá Petrolimex")
                }
                entries
            } finally {
                conn.disconnect()
            }
        }
    }

    fun matchPriceForFuelType(
        entries: List<FuelPriceEntry>,
        fuelType: String,
        region: Int
    ): Pair<Long, String>? {
        val norm = fuelType.lowercase().trim()
        val entry = when {
            norm.contains("95-v") || (norm.contains("95") && norm.contains("5") && !norm.contains("95-iii")) ->
                entries.firstOrNull { it.name.contains("95", ignoreCase = true) && (it.name.contains("-V", ignoreCase = true) || it.name.contains("mức 5", ignoreCase = true)) }
            norm.contains("95") || norm.contains("a95") ->
                entries.firstOrNull { it.name.contains("95", ignoreCase = true) && (it.name.contains("III", ignoreCase = true) || it.name.contains("mức 3", ignoreCase = true)) }
                    ?: entries.firstOrNull { it.name.contains("95", ignoreCase = true) }
            norm.contains("e5") || norm.contains("92") ->
                entries.firstOrNull { it.name.contains("E5", ignoreCase = true) || it.name.contains("92", ignoreCase = true) }
            norm.contains("0,001") || norm.contains("0.001") ->
                entries.firstOrNull { it.name.contains("0,001", ignoreCase = true) || it.name.contains("0.001", ignoreCase = true) }
            norm.contains("0,05") || norm.contains("0.05") || norm.contains("diesel") || norm.contains("dầu") ->
                entries.firstOrNull { it.name.contains("0,05", ignoreCase = true) || it.name.contains("0.05", ignoreCase = true) }
                    ?: entries.firstOrNull { it.name.contains("DO", ignoreCase = true) }
            else -> entries.firstOrNull()
        } ?: return null

        val price = if (region == 2) entry.region2 else entry.region1
        return price to entry.name
    }
}
