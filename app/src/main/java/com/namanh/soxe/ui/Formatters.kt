package com.namanh.soxe.ui

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val viLocale = Locale("vi", "VN")

fun formatVnd(amount: Long): String {
    val nf = NumberFormat.getNumberInstance(viLocale)
    return "${nf.format(amount)} đ"
}

fun formatNumber(value: Long): String = NumberFormat.getNumberInstance(viLocale).format(value)

fun formatDecimal(value: Double, decimals: Int = 1): String =
    String.format(viLocale, "%.${decimals}f", value)

fun formatDate(millis: Long): String =
    SimpleDateFormat("dd/MM/yyyy", viLocale).format(Date(millis))
