package com.example.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.db.PayoutEntity
import com.example.domain.AttendanceStatus
import com.example.domain.DateValue
import com.example.domain.MonthlyMemberSummary
import com.example.domain.PerDayRule
import com.example.domain.YearMonthValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ExcelExportResult(
    val fileName: String,
    val shareUri: Uri,
    val savedToDownloads: Boolean
)

data class PayoutReportRow(
    val payout: PayoutEntity,
    val memberName: String
)

object ExcelExporter {

    private const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    suspend fun exportMonthlyWorkbook(
        context: Context,
        businessName: String,
        yearMonth: YearMonthValue,
        perDayRule: PerDayRule,
        summaries: List<MonthlyMemberSummary>,
        payoutRows: List<PayoutReportRow>
    ): Result<ExcelExportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val safeMonth = yearMonth.formatShort().replace(" ", "_")
            val fileName = "MyTeam_Payroll_$safeMonth.xlsx"
            val bytes = buildWorkbookBytes(
                businessName = businessName,
                yearMonth = yearMonth,
                perDayRule = perDayRule,
                summaries = summaries,
                payoutRows = payoutRows
            )

            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val cacheFile = File(exportsDir, fileName)
            FileOutputStream(cacheFile).use { it.write(bytes) }

            val shareUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                cacheFile
            )

            val savedToDownloads = saveToDownloadsIfSupported(context, fileName, bytes)

            ExcelExportResult(
                fileName = fileName,
                shareUri = shareUri,
                savedToDownloads = savedToDownloads
            )
        }
    }

    private fun saveToDownloadsIfSupported(
        context: Context,
        fileName: String,
        bytes: ByteArray
    ): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, XLSX_MIME)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
            }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        }.getOrDefault(false)
    }

    internal fun buildWorkbookBytes(
        businessName: String,
        yearMonth: YearMonthValue,
        perDayRule: PerDayRule,
        summaries: List<MonthlyMemberSummary>,
        payoutRows: List<PayoutReportRow>
    ): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", contentTypesXml())
            writeZipEntry(zip, "_rels/.rels", rootRelsXml())
            writeZipEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml())
            writeZipEntry(zip, "xl/workbook.xml", workbookXml())
            writeZipEntry(zip, "xl/styles.xml", stylesXml())
            writeZipEntry(
                zip,
                "xl/worksheets/sheet1.xml",
                buildMonthlySummarySheet(businessName, yearMonth, perDayRule, summaries, payoutRows.size)
            )
            writeZipEntry(
                zip,
                "xl/worksheets/sheet2.xml",
                buildDailyAttendanceSheet(businessName, yearMonth, summaries)
            )
            writeZipEntry(
                zip,
                "xl/worksheets/sheet3.xml",
                buildPayoutHistorySheet(businessName, yearMonth, payoutRows)
            )
        }
        return baos.toByteArray()
    }

    private fun writeZipEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun buildMonthlySummarySheet(
        businessName: String,
        yearMonth: YearMonthValue,
        perDayRule: PerDayRule,
        summaries: List<MonthlyMemberSummary>,
        payoutCount: Int
    ): String {
        val daysInMonth = yearMonth.daysInMonth()
        val divisor = if (perDayRule == PerDayRule.FLAT_30_DAYS) 30 else daysInMonth
        val lastPayoutRow = maxOf(100, payoutCount + 10)
        val firstMemberRow = 4
        val lastMemberRow = firstMemberRow + summaries.size - 1
        val totalRow = firstMemberRow + summaries.size

        return buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
            append("<cols>")
            append("""<col min="1" max="1" width="22" customWidth="1"/>""")
            append("""<col min="2" max="3" width="15" customWidth="1"/>""")
            append("""<col min="4" max="7" width="11" customWidth="1"/>""")
            append("""<col min="8" max="10" width="17" customWidth="1"/>""")
            append("</cols>")
            append("<sheetData>")

            // Row 1: Title
            append("""<row r="1" ht="24" customHeight="1">""")
            append(inlineStrCell("A1", "$businessName — Monthly Payroll Summary (${yearMonth.formatFull()})", style = 1))
            append("</row>")

            // Row 2: Divisor metadata cell C2 referenced by Per-Day Rate formulas
            append("""<row r="2" ht="18" customHeight="1">""")
            append(inlineStrCell("A2", "Per-Day Rate Rule:", style = 2))
            append(inlineStrCell("B2", perDayRule.label, style = 2))
            append(numberCell("C2", divisor.toDouble(), style = 2))
            append(inlineStrCell("D2", "days divisor", style = 2))
            append("</row>")

            // Row 3: Header
            append("""<row r="3" ht="22" customHeight="1">""")
            val headers = listOf(
                "Member Name", "Base Salary", "Per-Day Rate", "Absences",
                "Half Days", "OT Full", "OT Half", "Earned Salary",
                "Total Paid", "Remaining Balance"
            )
            headers.forEachIndexed { idx, title ->
                append(inlineStrCell("${colName(idx + 1)}3", title, style = 3))
            }
            append("</row>")

            // Member rows
            summaries.forEachIndexed { idx, s ->
                val r = firstMemberRow + idx
                append("""<row r="$r" ht="20" customHeight="1">""")
                append(inlineStrCell("A$r", s.member.fullName, style = 4))
                append(numberCell("B$r", s.member.monthlySalary, style = 5))
                append(formulaCell("C$r", "B$r/\$C\$2", s.perDayRate, style = 5))
                append(formulaCell("D$r", "'Daily Attendance'!AJ$r", s.absencesCount.toDouble(), style = 6))
                append(formulaCell("E$r", "'Daily Attendance'!AI$r", s.halfDaysCount.toDouble(), style = 6))
                append(formulaCell("F$r", "'Daily Attendance'!AK$r", s.otFullCount.toDouble(), style = 6))
                append(formulaCell("G$r", "'Daily Attendance'!AL$r", s.otHalfCount.toDouble(), style = 6))
                append(
                    formulaCell(
                        "H$r",
                        "B$r-((D$r+0.5*E$r)*C$r)+((F$r+0.5*G$r)*C$r)",
                        s.earnedSalary,
                        style = 5
                    )
                )
                append(
                    formulaCell(
                        "I$r",
                        "SUMIF('Payout History'!\$B\$3:\$B\$$lastPayoutRow,A$r,'Payout History'!\$C\$3:\$C\$$lastPayoutRow)",
                        s.totalPaid,
                        style = 5
                    )
                )
                append(formulaCell("J$r", "H$r-I$r", s.remainingBalance, style = 5))
                append("</row>")
            }

            // Bottom SUM row
            if (summaries.isNotEmpty()) {
                append("""<row r="$totalRow" ht="22" customHeight="1">""")
                append(inlineStrCell("A$totalRow", "Total", style = 7))
                append(formulaCell("B$totalRow", "SUM(B$firstMemberRow:B$lastMemberRow)", summaries.sumOf { it.member.monthlySalary }, style = 8))
                append(inlineStrCell("C$totalRow", "-", style = 7))
                append(formulaCell("D$totalRow", "SUM(D$firstMemberRow:D$lastMemberRow)", summaries.sumOf { it.absencesCount }.toDouble(), style = 9))
                append(formulaCell("E$totalRow", "SUM(E$firstMemberRow:E$lastMemberRow)", summaries.sumOf { it.halfDaysCount }.toDouble(), style = 9))
                append(formulaCell("F$totalRow", "SUM(F$firstMemberRow:F$lastMemberRow)", summaries.sumOf { it.otFullCount }.toDouble(), style = 9))
                append(formulaCell("G$totalRow", "SUM(G$firstMemberRow:G$lastMemberRow)", summaries.sumOf { it.otHalfCount }.toDouble(), style = 9))
                append(formulaCell("H$totalRow", "SUM(H$firstMemberRow:H$lastMemberRow)", summaries.sumOf { it.earnedSalary }, style = 8))
                append(formulaCell("I$totalRow", "SUM(I$firstMemberRow:I$lastMemberRow)", summaries.sumOf { it.totalPaid }, style = 8))
                append(formulaCell("J$totalRow", "SUM(J$firstMemberRow:J$lastMemberRow)", summaries.sumOf { it.remainingBalance }, style = 8))
                append("</row>")
            }

            append("</sheetData>")
            append("</worksheet>")
        }
    }

    private fun buildDailyAttendanceSheet(
        businessName: String,
        yearMonth: YearMonthValue,
        summaries: List<MonthlyMemberSummary>
    ): String {
        val daysInMonth = yearMonth.daysInMonth()
        val firstMemberRow = 4

        return buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
            append("<cols>")
            append("""<col min="1" max="1" width="22" customWidth="1"/>""")
            append("""<col min="2" max="2" width="16" customWidth="1"/>""")
            append("""<col min="3" max="33" width="6" customWidth="1"/>""")
            append("""<col min="34" max="38" width="12" customWidth="1"/>""")
            append("</cols>")
            append("<sheetData>")

            // Row 1: Title
            append("""<row r="1" ht="24" customHeight="1">""")
            append(inlineStrCell("A1", "$businessName — Daily Attendance (${yearMonth.formatFull()})", style = 1))
            append("</row>")

            // Row 2: Legend
            append("""<row r="2" ht="18" customHeight="1">""")
            append(inlineStrCell("A2", "Codes: P = Full Day | H = Half Day | A = Absent | OT = OT Full | OT-H = OT Half", style = 2))
            append("</row>")

            // Row 3: Headers
            append("""<row r="3" ht="22" customHeight="1">""")
            append(inlineStrCell("A3", "Member Name", style = 3))
            append(inlineStrCell("B3", "Role", style = 3))
            for (d in 1..31) {
                append(numberCell("${colName(2 + d)}3", d.toDouble(), style = 3))
            }
            append(inlineStrCell("AH3", "Full (P)", style = 3))
            append(inlineStrCell("AI3", "Half (H)", style = 3))
            append(inlineStrCell("AJ3", "Absent (A)", style = 3))
            append(inlineStrCell("AK3", "OT Full", style = 3))
            append(inlineStrCell("AL3", "OT Half", style = 3))
            append("</row>")

            // Member rows
            summaries.forEachIndexed { idx, s ->
                val r = firstMemberRow + idx
                append("""<row r="$r" ht="20" customHeight="1">""")
                append(inlineStrCell("A$r", s.member.fullName, style = 4))
                append(inlineStrCell("B$r", s.member.role, style = 4))
                for (d in 1..31) {
                    val cellRef = "${colName(2 + d)}$r"
                    if (d <= daysInMonth) {
                        val code = (s.dayStatusMap[d] ?: AttendanceStatus.FULL_DAY).code
                        append(inlineStrCell(cellRef, code, style = 10))
                    } else {
                        append(inlineStrCell(cellRef, "", style = 10))
                    }
                }
                append(formulaCell("AH$r", """COUNTIF(C$r:AG$r,"P")""", s.fullDaysCount.toDouble(), style = 6))
                append(formulaCell("AI$r", """COUNTIF(C$r:AG$r,"H")""", s.halfDaysCount.toDouble(), style = 6))
                append(formulaCell("AJ$r", """COUNTIF(C$r:AG$r,"A")""", s.absencesCount.toDouble(), style = 6))
                append(formulaCell("AK$r", """COUNTIF(C$r:AG$r,"OT")""", s.otFullCount.toDouble(), style = 6))
                append(formulaCell("AL$r", """COUNTIF(C$r:AG$r,"OT-H")""", s.otHalfCount.toDouble(), style = 6))
                append("</row>")
            }

            append("</sheetData>")
            append("</worksheet>")
        }
    }

    private fun buildPayoutHistorySheet(
        businessName: String,
        yearMonth: YearMonthValue,
        payoutRows: List<PayoutReportRow>
    ): String {
        val firstRow = 3
        val lastRow = firstRow + payoutRows.size - 1
        val totalRow = firstRow + payoutRows.size

        return buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
            append("<cols>")
            append("""<col min="1" max="1" width="15" customWidth="1"/>""")
            append("""<col min="2" max="2" width="22" customWidth="1"/>""")
            append("""<col min="3" max="3" width="16" customWidth="1"/>""")
            append("""<col min="4" max="4" width="16" customWidth="1"/>""")
            append("""<col min="5" max="5" width="32" customWidth="1"/>""")
            append("</cols>")
            append("<sheetData>")

            // Row 1: Title
            append("""<row r="1" ht="24" customHeight="1">""")
            append(inlineStrCell("A1", "$businessName — Payout History (${yearMonth.formatFull()})", style = 1))
            append("</row>")

            // Row 2: Header
            append("""<row r="2" ht="22" customHeight="1">""")
            append(inlineStrCell("A2", "Date", style = 3))
            append(inlineStrCell("B2", "Member Name", style = 3))
            append(inlineStrCell("C2", "Amount", style = 3))
            append(inlineStrCell("D2", "Mode", style = 3))
            append(inlineStrCell("E2", "Note", style = 3))
            append("</row>")

            payoutRows.forEachIndexed { idx, row ->
                val r = firstRow + idx
                val dateLabel = DateValue.parse(row.payout.dateIso)?.formatShortDate() ?: row.payout.dateIso
                append("""<row r="$r" ht="20" customHeight="1">""")
                append(inlineStrCell("A$r", dateLabel, style = 4))
                append(inlineStrCell("B$r", row.memberName, style = 4))
                append(numberCell("C$r", row.payout.amount, style = 5))
                append(inlineStrCell("D$r", row.payout.mode, style = 4))
                append(inlineStrCell("E$r", row.payout.note.ifBlank { "-" }, style = 4))
                append("</row>")
            }

            if (payoutRows.isNotEmpty()) {
                append("""<row r="$totalRow" ht="22" customHeight="1">""")
                append(inlineStrCell("A$totalRow", "Total Paid", style = 7))
                append(inlineStrCell("B$totalRow", "", style = 7))
                append(formulaCell("C$totalRow", "SUM(C$firstRow:C$lastRow)", payoutRows.sumOf { it.payout.amount }, style = 8))
                append(inlineStrCell("D$totalRow", "", style = 7))
                append(inlineStrCell("E$totalRow", "", style = 7))
                append("</row>")
            }

            append("</sheetData>")
            append("</worksheet>")
        }
    }

    private fun inlineStrCell(ref: String, text: String, style: Int): String {
        val escaped = escapeXml(text)
        return """<c r="$ref" s="$style" t="inlineStr"><is><t>$escaped</t></is></c>"""
    }

    private fun numberCell(ref: String, value: Double, style: Int): String {
        val formatted = formatNumericForXml(value)
        return """<c r="$ref" s="$style"><v>$formatted</v></c>"""
    }

    private fun formulaCell(ref: String, formula: String, cachedValue: Double, style: Int): String {
        val escapedFormula = escapeXmlText(formula)
        val formatted = formatNumericForXml(cachedValue)
        return """<c r="$ref" s="$style"><f>$escapedFormula</f><v>$formatted</v></c>"""
    }

    private fun formatNumericForXml(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", value)
        }
    }

    private fun colName(index1Based: Int): String {
        var n = index1Based
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append(('A'.code + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
    }

    private fun escapeXmlText(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                else -> if (ch.code >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun escapeXml(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> if (ch.code >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun contentTypesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet3.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""

    private fun rootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun workbookRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet3.xml"/>
  <Relationship Id="rId4" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private fun workbookXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
          xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Monthly Summary" sheetId="1" r:id="rId1"/>
    <sheet name="Daily Attendance" sheetId="2" r:id="rId2"/>
    <sheet name="Payout History" sheetId="3" r:id="rId3"/>
  </sheets>
  <calcPr calcId="191029" fullCalcOnLoad="1"/>
</workbook>"""

    private fun stylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <numFmts count="2">
    <numFmt numFmtId="164" formatCode="₹#,##0"/>
    <numFmt numFmtId="165" formatCode="0.#"/>
  </numFmts>
  <fonts count="4">
    <font><sz val="11"/><color rgb="FF172220"/><name val="Calibri"/></font>
    <font><b/><sz val="13"/><color rgb="FF0F5C54"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FF172220"/><name val="Calibri"/></font>
  </fonts>
  <fills count="4">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0F5C54"/></patternFill></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FFEFF2EE"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFD6DDD8"/></left>
      <right style="thin"><color rgb="FFD6DDD8"/></right>
      <top style="thin"><color rgb="FFD6DDD8"/></top>
      <bottom style="thin"><color rgb="FFD6DDD8"/></bottom>
    </border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="11">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="2" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
    <xf numFmtId="164" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="165" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="3" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment vertical="center"/></xf>
    <xf numFmtId="164" fontId="3" fillId="3" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="165" fontId="3" fillId="3" borderId="1" xfId="0" applyNumberFormat="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
  </cellXfs>
</styleSheet>"""
}
