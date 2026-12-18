package com.example

import com.example.data.ExcelExporter
import com.example.data.PayoutReportRow
import com.example.data.db.AttendanceRecordEntity
import com.example.data.db.PayoutEntity
import com.example.data.db.TeamMemberEntity
import com.example.domain.AttendanceStatus
import com.example.domain.PerDayRule
import com.example.domain.SalaryCalculator
import com.example.domain.YearMonthValue
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

class ExcelExporterTest {

    @Test
    fun `generated xlsx contains all 3 tabs and live SUM COUNTIF SUMIF formulas`() {
        val member = TeamMemberEntity(
            id = 1L,
            fullName = "Amit Patel",
            phoneNumber = "9820112233",
            role = "Delivery Lead",
            monthlySalary = 15000.0,
            joiningDateIso = "2024-03-15",
            upiId = "amitpatel@ybl"
        )
        val ym = YearMonthValue(2026, 12)
        val records = listOf(
            AttendanceRecordEntity(1L, "2026-12-03", AttendanceStatus.ABSENT.code),
            AttendanceRecordEntity(1L, "2026-12-12", AttendanceStatus.OT_FULL.code)
        )
        val payout = PayoutEntity(
            id = 10L,
            memberId = 1L,
            dateIso = "2026-12-10",
            amount = 5000.0,
            mode = "PhonePe UPI",
            note = "Advance"
        )
        val summary = SalaryCalculator.calculateMonthlySummary(
            member = member,
            yearMonth = ym,
            perDayRule = PerDayRule.FLAT_30_DAYS,
            attendanceRecords = records,
            payouts = listOf(payout)
        )

        val bytes = ExcelExporter.buildWorkbookBytes(
            businessName = "Sharma Enterprises",
            yearMonth = ym,
            perDayRule = PerDayRule.FLAT_30_DAYS,
            summaries = listOf(summary),
            payoutRows = listOf(PayoutReportRow(payout, member.fullName))
        )

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val workbookXml = entries["xl/workbook.xml"] ?: ""
        val sheet1Xml = entries["xl/worksheets/sheet1.xml"] ?: ""
        val sheet2Xml = entries["xl/worksheets/sheet2.xml"] ?: ""
        val sheet3Xml = entries["xl/worksheets/sheet3.xml"] ?: ""

        assertTrue(workbookXml.contains("Monthly Summary"))
        assertTrue(workbookXml.contains("Daily Attendance"))
        assertTrue(workbookXml.contains("Payout History"))

        assertTrue(sheet1Xml.contains("SUMIF('Payout History'"))
        assertTrue(sheet1Xml.contains("'Daily Attendance'!AJ4"))
        assertTrue(sheet1Xml.contains("SUM(H4:H4)"))

        assertTrue(sheet2Xml.contains("""COUNTIF(C4:AG4,"P")"""))
        assertTrue(sheet2Xml.contains("""COUNTIF(C4:AG4,"A")"""))
        assertTrue(sheet2Xml.contains("""COUNTIF(C4:AG4,"OT")"""))

        assertTrue(sheet3Xml.contains("SUM(C3:C3)"))
        assertTrue(sheet3Xml.contains("Amit Patel"))
    }
}
