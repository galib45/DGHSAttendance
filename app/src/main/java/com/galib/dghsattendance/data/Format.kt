package com.galib.dghsattendance.data

import java.util.Locale

/**
 * Formats a number with a fixed decimal point, whatever the phone's language is, so figures read
 * the same everywhere (roadmap A7).
 */
fun formatDecimal(value: Double, decimals: Int): String =
    String.format(Locale.US, "%.${decimals}f", value)

fun formatDecimal(value: Float, decimals: Int): String = formatDecimal(value.toDouble(), decimals)
