package com.example.domain

import com.example.data.db.AttendanceRecordEntity
import com.example.data.db.PayoutEntity
import com.example.data.db.TeamMemberEntity

data class MonthlyMemberSummary(
    val member: TeamMemberEntity,
    val yearMonth: YearMonthValue,
    val daysInMonth: Int,
    val divisorDays: Int,
    val perDayRate: Double,
    val fullDaysCount: Int,
    val halfDaysCount: Int,
    val absencesCount: Int,
    val otFullCount: Int,
    val otHalfCount: Int,
    val effectiveDaysWorked: Double,
    val overtimeDays: Double,
    val earnedSalary: Double,
    val totalPaid: Double,
    val remainingBalance: Double,
    val dayStatusMap: Map<Int, AttendanceStatus>,
    val dayNoteMap: Map<Int, String>
)

object SalaryCalculator {

    fun calculateMonthlySummary(
        member: TeamMemberEntity,
        yearMonth: YearMonthValue,
        perDayRule: PerDayRule,
        attendanceRecords: List<AttendanceRecordEntity>,
        payouts: List<PayoutEntity>
    ): MonthlyMemberSummary {
        val daysInMonth = yearMonth.daysInMonth()
        val divisorDays = when (perDayRule) {
            PerDayRule.FLAT_30_DAYS -> 30
            PerDayRule.ACTUAL_MONTH_DAYS -> daysInMonth
        }
        val perDayRate = member.monthlySalary / divisorDays.toDouble()

        val prefix = yearMonth.toMonthKey()
        val recordByDay = mutableMapOf<Int, AttendanceRecordEntity>()
        attendanceRecords
            .filter { it.memberId == member.id && it.dateIso.startsWith(prefix) }
            .forEach { rec ->
                val day = rec.dateIso.substringAfterLast("-").toIntOrNull()
                if (day != null && day in 1..daysInMonth) {
                    recordByDay[day] = rec
                }
            }

        var fullCount = 0
        var halfCount = 0
        var absentCount = 0
        var otFullCount = 0
        var otHalfCount = 0

        val dayStatusMap = LinkedHashMap<Int, AttendanceStatus>(daysInMonth)
        val dayNoteMap = LinkedHashMap<Int, String>()

        // Default-Present Rule: every day of the month defaults to FULL_DAY (P)
        for (day in 1..daysInMonth) {
            val rec = recordByDay[day]
            val status = AttendanceStatus.fromCode(rec?.statusCode)
            dayStatusMap[day] = status
            if (!rec?.note.isNullOrBlank()) {
                dayNoteMap[day] = rec!!.note
            }
            when (status) {
                AttendanceStatus.FULL_DAY -> fullCount++
                AttendanceStatus.HALF_DAY -> halfCount++
                AttendanceStatus.ABSENT -> absentCount++
                AttendanceStatus.OT_FULL -> otFullCount++
                AttendanceStatus.OT_HALF -> otHalfCount++
            }
        }

        val deductions = (absentCount + 0.5 * halfCount) * perDayRate
        val overtimePay = (otFullCount + 0.5 * otHalfCount) * perDayRate
        val earnedSalary = member.monthlySalary - deductions + overtimePay

        val totalPaid = payouts
            .filter { it.memberId == member.id && it.dateIso.startsWith(prefix) }
            .sumOf { it.amount }

        val remainingBalance = earnedSalary - totalPaid
        val effectiveDaysWorked = (daysInMonth - absentCount - 0.5 * halfCount).coerceAtLeast(0.0)
        val overtimeDays = otFullCount + 0.5 * otHalfCount

        return MonthlyMemberSummary(
            member = member,
            yearMonth = yearMonth,
            daysInMonth = daysInMonth,
            divisorDays = divisorDays,
            perDayRate = perDayRate,
            fullDaysCount = fullCount,
            halfDaysCount = halfCount,
            absencesCount = absentCount,
            otFullCount = otFullCount,
            otHalfCount = otHalfCount,
            effectiveDaysWorked = effectiveDaysWorked,
            overtimeDays = overtimeDays,
            earnedSalary = earnedSalary,
            totalPaid = totalPaid,
            remainingBalance = remainingBalance,
            dayStatusMap = dayStatusMap,
            dayNoteMap = dayNoteMap
        )
    }
}
