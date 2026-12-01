package com.namanh.soxe.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val viLocale = Locale("vi", "VN")

const val MAX_MONEY_DIGITS = 9 // Tối đa 999.999.999 đ
const val MAX_PRICE_DIGITS = 6 // Tối đa 999.999 đ/L
const val MAX_ODO_DIGITS = 7   // Tối đa 9.999.999 km

private val LITERS_REGEX = Regex("""^\d{0,3}(\.\d{0,2})?$""")

fun digitsOnly(input: String, maxLen: Int): String =
    input.filter(Char::isDigit).take(maxLen)

fun sanitizeLiters(input: String): String? {
    val normalized = input.replace(',', '.')
    return if (LITERS_REGEX.matches(normalized)) normalized else null
}

class ThousandsSeparatorTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        val sb = StringBuilder(raw.length + raw.length / 3)
        for (i in raw.indices) {
            if (i > 0 && (raw.length - i) % 3 == 0) {
                sb.append('.')
            }
            sb.append(raw[i])
        }
        val formatted = sb.toString()
        val len = raw.length
        val totalDots = (len - 1) / 3

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val o = offset.coerceIn(0, len)
                val dotsBefore = if (o == len) {
                    totalDots
                } else {
                    totalDots - (len - o - 1) / 3
                }
                return (o + dotsBefore).coerceIn(0, formatted.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val t = offset.coerceIn(0, formatted.length)
                var digits = 0
                for (i in 0 until t) {
                    if (formatted[i] != '.') digits++
                }
                return digits.coerceIn(0, len)
            }
        }
        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}

fun formatVnd(amount: Long): String {
    val nf = NumberFormat.getNumberInstance(viLocale)
    return "${nf.format(amount)} đ"
}

fun formatNumber(value: Long): String = NumberFormat.getNumberInstance(viLocale).format(value)

fun formatDecimal(value: Double, decimals: Int = 1): String =
    String.format(viLocale, "%.${decimals}f", value)

fun formatDate(millis: Long): String =
    SimpleDateFormat("dd/MM/yyyy", viLocale).format(Date(millis))
