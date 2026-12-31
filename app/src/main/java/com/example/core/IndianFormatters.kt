package com.example.core

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

object IndianFormatters {
    private val isoFormat = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
    }
    private val displayFormat = ThreadLocal.withInitial {
        SimpleDateFormat("dd/MM/yyyy", Locale.US)
    }
    private val monthLabelFormat = ThreadLocal.withInitial {
        SimpleDateFormat("MMM yyyy", Locale.US)
    }
    private val monthKeyFormat = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM", Locale.US)
    }

    const val MASKED_AMOUNT = "₹ ••••••"

    /**
     * Formats INR using the Indian numbering system (e.g. ₹12,34,567 or -₹4,500).
     */
    fun formatInr(amount: Double, hideBalances: Boolean = false, showDecimals: Boolean = false): String {
        if (hideBalances) return MASKED_AMOUNT
        val negative = amount < 0
        val absVal = abs(amount)
        val rounded = if (showDecimals) absVal else Math.round(absVal).toDouble()
        val integerPart = rounded.toLong()
        val decimalPart = if (showDecimals) {
            val dec = Math.round((absVal - integerPart) * 100).toInt().coerceIn(0, 99)
            "." + dec.toString().padStart(2, '0')
        } else ""

        val intStr = integerPart.toString()
        val formattedInt = if (intStr.length <= 3) {
            intStr
        } else {
            val lastThree = intStr.takeLast(3)
            val rest = intStr.dropLast(3)
            val grouped = rest.reversed().chunked(2).joinToString(",").reversed()
            "$grouped,$lastThree"
        }
        val sign = if (negative && (integerPart > 0L || decimalPart.isNotEmpty())) "-" else ""
        return "${sign}₹$formattedInt$decimalPart"
    }

    /**
     * Compact Indian currency representation using Crore (Cr), Lakh (L), and Thousand (K).
     */
    fun formatCompactInr(amount: Double, hideBalances: Boolean = false): String {
        if (hideBalances) return MASKED_AMOUNT
        val negative = amount < 0
        val absVal = abs(amount)
        val sign = if (negative && absVal >= 0.5) "-" else ""
        val df = DecimalFormat("0.##")
        return when {
            absVal >= 1_00_00_000.0 -> "${sign}₹${df.format(absVal / 1_00_00_000.0)} Cr"
            absVal >= 1_00_000.0 -> "${sign}₹${df.format(absVal / 1_00_000.0)} L"
            absVal >= 1_000.0 -> "${sign}₹${DecimalFormat("0.#").format(absVal / 1_000.0)} K"
            else -> formatInr(amount, hideBalances = false)
        }
    }

    fun formatPercent(pct: Double, includeSign: Boolean = false): String {
        val df = DecimalFormat("0.00")
        val prefix = if (includeSign && pct > 0) "+" else ""
        return "$prefix${df.format(pct)}%"
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes >= 1_048_576L -> "${DecimalFormat("0.0").format(bytes / 1_048_576.0)} MB"
            bytes >= 1_024L -> "${bytes / 1_024L} KB"
            else -> "$bytes B"
        }
    }

    fun todayIso(): String = isoFormat.get()!!.format(Date())

    fun currentMonthKey(): String = monthKeyFormat.get()!!.format(Date())

    fun isoToDisplay(isoDate: String): String {
        if (isoDate.isBlank()) return "—"
        return try {
            val parsed = isoFormat.get()!!.parse(isoDate) ?: return isoDate
            displayFormat.get()!!.format(parsed)
        } catch (_: Exception) {
            isoDate
        }
    }

    fun displayToIso(displayDate: String): String? {
        return try {
            val parsed = displayFormat.get()!!.parse(displayDate.trim()) ?: return null
            isoFormat.get()!!.format(parsed)
        } catch (_: Exception) {
            null
        }
    }

    fun monthKeyToLabel(monthKey: String): String {
        return try {
            val parsed = monthKeyFormat.get()!!.parse(monthKey) ?: return monthKey
            monthLabelFormat.get()!!.format(parsed)
        } catch (_: Exception) {
            monthKey
        }
    }

    fun isValidIsoDate(value: String): Boolean {
        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(value)) return false
        return try {
            isoFormat.get()!!.parse(value) != null
        } catch (_: Exception) {
            false
        }
    }

    fun parseIsoToMillis(isoDate: String): Long? {
        return try {
            isoFormat.get()!!.parse(isoDate)?.time
        } catch (_: Exception) {
            null
        }
    }

    fun millisToIso(millis: Long): String = isoFormat.get()!!.format(Date(millis))

    fun daysFromToday(isoDate: String): Long? {
        val target = parseIsoToMillis(isoDate) ?: return null
        val today = parseIsoToMillis(todayIso()) ?: return null
        return TimeUnit.MILLISECONDS.toDays(target - today)
    }

    fun monthsBetween(startIso: String, endIso: String): Int {
        val start = parseIsoToMillis(startIso) ?: return 0
        val end = parseIsoToMillis(endIso) ?: return 0
        val days = TimeUnit.MILLISECONDS.toDays(end - start)
        return (days / 30.4375).toInt().coerceAtLeast(0)
    }

    fun recentMonthKeys(count: Int = 6): List<String> {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val keys = mutableListOf<String>()
        for (i in count - 1 downTo 0) {
            val c = cal.clone() as Calendar
            c.add(Calendar.MONTH, -i)
            keys.add(monthKeyFormat.get()!!.format(c.time))
        }
        return keys
    }

    fun maskReference(ref: String): String {
        val trimmed = ref.trim()
        if (trimmed.length <= 4) return trimmed
        return "••••" + trimmed.takeLast(4)
    }
}
