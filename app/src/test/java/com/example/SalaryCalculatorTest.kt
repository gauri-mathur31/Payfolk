package com.example

import com.example.data.db.AttendanceRecordEntity
import com.example.data.db.PayoutEntity
import com.example.data.db.TeamMemberEntity
import com.example.domain.AttendanceStatus
import com.example.domain.PerDayRule
import com.example.domain.SalaryCalculator
import com.example.domain.YearMonthValue
import org.junit.Assert.assertEquals
import org.junit.Test

class SalaryCalculatorTest {

    @Test
    fun `default present rule yields full monthly salary with no exceptions`() {
        val member = TeamMemberEntity(
            id = 1L,
            fullName = "Amit Patel",
            phoneNumber = "9820112233",
            role = "Delivery Lead",
            monthlySalary = 15000.0,
            joiningDateIso = "2024-03-15",
            upiId = "amitpatel@ybl"
        )
        val dec2026 = YearMonthValue(2026, 12)
        val summary = SalaryCalculator.calculateMonthlySummary(
            member = member,
            yearMonth = dec2026,
            perDayRule = PerDayRule.FLAT_30_DAYS,
            attendanceRecords = emptyList(),
            payouts = emptyList()
        )

        assertEquals(500.0, summary.perDayRate, 0.01)
        assertEquals(31, summary.fullDaysCount)
        assertEquals(31.0, summary.effectiveDaysWorked, 0.01)
        assertEquals(15000.0, summary.earnedSalary, 0.01)
        assertEquals(15000.0, summary.remainingBalance, 0.01)
    }

    @Test
    fun `earned salary and remaining balance match exact deductions, overtime, and payouts`() {
        val member = TeamMemberEntity(
            id = 2L,
            fullName = "Rahul Sharma",
            phoneNumber = "9876543210",
            role = "Supervisor",
            monthlySalary = 18000.0,
            joiningDateIso = "2024-03-10",
            upiId = "rahul.sharma@ybl"
        )
        val dec2026 = YearMonthValue(2026, 12)
        val records = listOf(
            AttendanceRecordEntity(2L, "2026-12-03", AttendanceStatus.ABSENT.code),
            AttendanceRecordEntity(2L, "2026-12-05", AttendanceStatus.HALF_DAY.code),
            AttendanceRecordEntity(2L, "2026-12-06", AttendanceStatus.OT_FULL.code),
            AttendanceRecordEntity(2L, "2026-12-13", AttendanceStatus.OT_HALF.code)
        )
        val payouts = listOf(
            PayoutEntity(id = 1L, memberId = 2L, dateIso = "2026-12-10", amount = 8000.0)
        )

        val summary = SalaryCalculator.calculateMonthlySummary(
            member = member,
            yearMonth = dec2026,
            perDayRule = PerDayRule.FLAT_30_DAYS,
            attendanceRecords = records,
            payouts = payouts
        )

        // Per-day = 18000 / 30 = 600
        // Deductions = (1 + 0.5 * 1) * 600 = 900
        // Overtime = (1 + 0.5 * 1) * 600 = 900
        // Earned = 18000 - 900 + 900 = 18000
        // Remaining = 18000 - 8000 = 10000
        assertEquals(600.0, summary.perDayRate, 0.01)
        assertEquals(1, summary.absencesCount)
        assertEquals(1, summary.halfDaysCount)
        assertEquals(1, summary.otFullCount)
        assertEquals(1, summary.otHalfCount)
        assertEquals(18000.0, summary.earnedSalary, 0.01)
        assertEquals(8000.0, summary.totalPaid, 0.01)
        assertEquals(10000.0, summary.remainingBalance, 0.01)
    }

    @Test
    fun `actual month days rule divides by 31 in December`() {
        val member = TeamMemberEntity(
            id = 3L,
            fullName = "Vikram Singh",
            phoneNumber = "9711889900",
            role = "Helper",
            monthlySalary = 15500.0,
            joiningDateIso = "2025-01-05",
            upiId = "vikram@paytm"
        )
        val dec2026 = YearMonthValue(2026, 12)
        val records = listOf(
            AttendanceRecordEntity(3L, "2026-12-02", AttendanceStatus.ABSENT.code)
        )
        val summary = SalaryCalculator.calculateMonthlySummary(
            member = member,
            yearMonth = dec2026,
            perDayRule = PerDayRule.ACTUAL_MONTH_DAYS,
            attendanceRecords = records,
            payouts = emptyList()
        )

        assertEquals(500.0, summary.perDayRate, 0.01)
        assertEquals(15000.0, summary.earnedSalary, 0.01)
    }
}
