package com.example.domain

import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToLong

enum class AttendanceStatus(
    val code: String,
    val label: String,
    val shortLabel: String
) {
    FULL_DAY("P", "Full Day", "Full"),
    HALF_DAY("H", "Half Day", "Half"),
    ABSENT("A", "Absent", "Absent"),
    OT_FULL("OT", "OT Full", "OT Full"),
    OT_HALF("OT-H", "OT Half", "OT Half");

    companion object {
        fun fromCode(code: String?): AttendanceStatus {
            return entries.firstOrNull { it.code == code } ?: FULL_DAY
        }
    }
}

enum class PerDayRule(val label: String, val subtitle: String) {
    FLAT_30_DAYS("30 Days", "Monthly Salary ÷ 30"),
    ACTUAL_MONTH_DAYS("Actual Month Days", "Monthly Salary ÷ days in selected month");

    companion object {
        fun fromKey(key: String?): PerDayRule {
            return entries.firstOrNull { it.name == key } ?: FLAT_30_DAYS
        }
    }
}

data class YearMonthValue(
    val year: Int,
    val month: Int // 1..12
) {
    fun daysInMonth(): Int {
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, month - 1)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun firstDayOfWeekOffsetMondayStart(): Int {
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, month - 1)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        // Calendar.SUNDAY = 1, MONDAY = 2 ... SATURDAY = 7 -> Mon=0 .. Sun=6
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        return if (dow == Calendar.SUNDAY) 6 else dow - 2
    }

    fun previous(): YearMonthValue {
        return if (month == 1) YearMonthValue(year - 1, 12) else YearMonthValue(year, month - 1)
    }

    fun next(): YearMonthValue {
        return if (month == 12) YearMonthValue(year + 1, 1) else YearMonthValue(year, month + 1)
    }

    fun toMonthKey(): String = String.format(Locale.US, "%04d-%02d", year, month)

    fun formatShort(): String {
        val months = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        return "${months[month - 1]} $year"
    }

    fun formatFull(): String {
        val months = arrayOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        return "${months[month - 1]} $year"
    }
}

data class DateValue(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) {
    fun toIsoString(): String = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    fun toYearMonth(): YearMonthValue = YearMonthValue(year, month)

    fun plusDays(delta: Int): DateValue {
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(year, month - 1, day)
        cal.add(Calendar.DAY_OF_MONTH, delta)
        return DateValue(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun formatDisplayHeader(): String {
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(year, month - 1, day)
        val days = arrayOf("", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
        val months = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val dayName = days[cal.get(Calendar.DAY_OF_WEEK)]
        return "$dayName, ${months[month - 1]} $day"
    }

    fun formatShortDate(): String {
        val months = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        return "$day ${months[month - 1]} $year"
    }

    companion object {
        fun today(): DateValue {
            val cal = Calendar.getInstance()
            return DateValue(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun parse(iso: String): DateValue? {
            val parts = iso.split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            if (m !in 1..12 || d !in 1..31) return null
            return DateValue(y, m, d)
        }
    }
}

object InrFormatter {
    private val indianLocale = Locale("en", "IN")

    fun formatCurrency(amount: Double): String {
        val nf = NumberFormat.getNumberInstance(indianLocale)
        nf.maximumFractionDigits = 0
        nf.minimumFractionDigits = 0
        val rounded = amount.roundToLong()
        return if (rounded < 0) {
            "-₹${nf.format(-rounded)}"
        } else {
            "₹${nf.format(rounded)}"
        }
    }

    fun formatPreciseRate(amount: Double): String {
        val nf = NumberFormat.getNumberInstance(indianLocale)
        val isWhole = kotlin.math.abs(amount - amount.roundToLong()) < 0.01
        nf.maximumFractionDigits = if (isWhole) 0 else 2
        nf.minimumFractionDigits = 0
        return "₹${nf.format(amount)}"
    }

    fun formatDayCount(value: Double): String {
        return if (kotlin.math.abs(value - value.roundToLong()) < 0.01) {
            value.roundToLong().toString()
        } else {
            String.format(Locale.US, "%.1f", value)
        }
    }
}
