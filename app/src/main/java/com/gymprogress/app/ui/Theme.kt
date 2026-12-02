package com.gymprogress.app.ui

import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val Bg = Color(0xFF101114)
val SurfaceDark = Color(0xFF1B1D22)
val Surface2 = Color(0xFF252830)
val Accent = Color(0xFFB7F36B)
val Muted = Color(0xFF9BA1AC)
val TrendColor = Color(0xFF6FC3FF)
val TargetColor = Color(0xFFFFB86C)
val Danger = Color(0xFFFF7777)

const val KG_IN_LB = 0.45359237

fun fmt(v: Double): String =
    if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')

fun parseDecimal(s: String): Double? = s.trim().replace(',', '.').toDoubleOrNull()

fun fmtCsv(v: Double): String = fmt(v).replace('.', ',')

fun formatDate(ms: Long, pattern: String = "dd.MM"): String = SimpleDateFormat(pattern, Locale.getDefault()).format(Date(ms))

fun bmiCategory(bmi: Double): String = when {
    bmi < 18.5 -> "недостаточный вес"
    bmi < 25.0 -> "норма"
    bmi < 30.0 -> "избыточный вес"
    else -> "ожирение"
}
