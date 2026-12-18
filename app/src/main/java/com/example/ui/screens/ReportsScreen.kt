package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ExcelExportResult
import com.example.domain.InrFormatter
import com.example.domain.IntentHelpers
import com.example.ui.MyTeamUiState
import com.example.ui.components.SummaryMetricCard
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardSurface
import com.example.ui.theme.OtFullContainer
import com.example.ui.theme.OtFullContent
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.SoftSurfaceVariant
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ReportsScreen(
    uiState: MyTeamUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onMemberClick: (Long) -> Unit,
    onExportExcel: ((Result<ExcelExportResult>) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var latestExport by remember { mutableStateOf<ExcelExportResult?>(null) }
    var exportError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
        ) {
            // Header
            Surface(color = CardSurface) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = stringResource(R.string.monthly_report_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "${uiState.settings.businessName} • ${uiState.settings.perDayRule.label} rule",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
            HorizontalDivider(color = SoftBorder)

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Month & Year Selector
                item {
                    MonthSwitcherBar(
                        yearMonth = uiState.selectedReportMonth,
                        onPrevious = onPreviousMonth,
                        onNext = onNextMonth
                    )
                }

                // Top Summary Cards: Total Payroll, Total Paid, Total Remaining
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryMetricCard(
                            label = "Total Payroll",
                            value = InrFormatter.formatCurrency(uiState.totalTeamPayroll),
                            modifier = Modifier.weight(1f)
                        )
                        SummaryMetricCard(
                            label = "Total Paid",
                            value = InrFormatter.formatCurrency(uiState.totalTeamPaid),
                            modifier = Modifier.weight(1f)
                        )
                        SummaryMetricCard(
                            label = "Remaining",
                            value = InrFormatter.formatCurrency(uiState.totalTeamRemaining),
                            valueColor = TealPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Live Excel Preview Table Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, SoftBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(OtFullContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.TableChart,
                                        contentDescription = null,
                                        tint = OtFullContent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Live Excel Preview (.xlsx)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "3 tabs with live =COUNTIF, =SUMIF & =SUM formulas",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            if (uiState.reportSummaries.isEmpty()) {
                                Text(
                                    text = "No team records for ${uiState.selectedReportMonth.formatFull()}.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            } else {
                                val scrollState = rememberScrollState()
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(scrollState)
                                ) {
                                    // Table Header
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(SoftSurfaceVariant)
                                            .padding(horizontal = 8.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TableCell("Name", 112.dp, TextAlign.Start, bold = true, color = TextSecondary)
                                        TableCell("Days", 52.dp, TextAlign.End, bold = true, color = TextSecondary)
                                        TableCell("OT", 44.dp, TextAlign.End, bold = true, color = TextSecondary)
                                        TableCell("Earned", 80.dp, TextAlign.End, bold = true, color = TextSecondary)
                                        TableCell("Paid", 76.dp, TextAlign.End, bold = true, color = TextSecondary)
                                        TableCell("Balance", 80.dp, TextAlign.End, bold = true, color = TextSecondary)
                                    }

                                    uiState.reportSummaries.forEach { summary ->
                                        Row(
                                            modifier = Modifier
                                                .clickable { onMemberClick(summary.member.id) }
                                                .padding(horizontal = 8.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            TableCell(
                                                text = summary.member.fullName + if (summary.member.isArchived) " (Arc)" else "",
                                                width = 112.dp,
                                                align = TextAlign.Start,
                                                bold = true,
                                                color = TextPrimary
                                            )
                                            TableCell(
                                                text = InrFormatter.formatDayCount(summary.effectiveDaysWorked),
                                                width = 52.dp,
                                                align = TextAlign.End,
                                                color = TextPrimary
                                            )
                                            TableCell(
                                                text = InrFormatter.formatDayCount(summary.overtimeDays),
                                                width = 44.dp,
                                                align = TextAlign.End,
                                                color = TextSecondary
                                            )
                                            TableCell(
                                                text = InrFormatter.formatCurrency(summary.earnedSalary),
                                                width = 80.dp,
                                                align = TextAlign.End,
                                                color = TextPrimary
                                            )
                                            TableCell(
                                                text = InrFormatter.formatCurrency(summary.totalPaid),
                                                width = 76.dp,
                                                align = TextAlign.End,
                                                color = TextSecondary
                                            )
                                            TableCell(
                                                text = InrFormatter.formatCurrency(summary.remainingBalance),
                                                width = 80.dp,
                                                align = TextAlign.End,
                                                bold = true,
                                                color = TealPrimary
                                            )
                                        }
                                        HorizontalDivider(color = SoftBorder.copy(alpha = 0.6f))
                                    }

                                    // Totals Row
                                    Row(
                                        modifier = Modifier
                                            .padding(horizontal = 8.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TableCell("Total", 112.dp, TextAlign.Start, bold = true, color = TextPrimary)
                                        TableCell("-", 52.dp, TextAlign.End, color = TextMuted)
                                        TableCell("-", 44.dp, TextAlign.End, color = TextMuted)
                                        TableCell(
                                            InrFormatter.formatCurrency(uiState.totalTeamPayroll),
                                            80.dp,
                                            TextAlign.End,
                                            bold = true,
                                            color = TextPrimary
                                        )
                                        TableCell(
                                            InrFormatter.formatCurrency(uiState.totalTeamPaid),
                                            76.dp,
                                            TextAlign.End,
                                            bold = true,
                                            color = TextPrimary
                                        )
                                        TableCell(
                                            InrFormatter.formatCurrency(uiState.totalTeamRemaining),
                                            80.dp,
                                            TextAlign.End,
                                            bold = true,
                                            color = TealPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Workbook structure info card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = SoftSurfaceVariant,
                        border = BorderStroke(1.dp, SoftBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Included Excel Workbook Tabs",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "• Tab 1 (Monthly Summary): Linked formulas referencing Tabs 2 & 3 + bottom =SUM() row\n" +
                                    "• Tab 2 (Daily Attendance): Day 1–31 codes (P, H, A, OT, OT-H) + =COUNTIF() totals\n" +
                                    "• Tab 3 (Payout History): Dated payouts linked to Tab 1 via =SUMIF()",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // Bottom Prominent Export CTA
            Surface(
                color = CardSurface,
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Button(
                        onClick = {
                            onExportExcel { result ->
                                result
                                    .onSuccess { latestExport = it }
                                    .onFailure { exportError = it.message ?: "Export failed" }
                            }
                        },
                        enabled = !uiState.isExportingExcel && uiState.reportSummaries.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("export_excel_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TealPrimary,
                            contentColor = Color.White
                        )
                    ) {
                        if (uiState.isExportingExcel) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Generating Workbook…")
                        } else {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.export_excel_cta),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Generated locally with live Excel formulas",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }
    }

    val exported = latestExport
    if (exported != null) {
        AlertDialog(
            onDismissRequest = { latestExport = null },
            containerColor = CardSurface,
            title = {
                Text(
                    text = "Excel Report Ready",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = buildString {
                        append("Created ${exported.fileName} with 3 live-formula tabs.")
                        if (exported.savedToDownloads) {
                            append("\n\nA copy has been saved to your Downloads folder.")
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        IntentHelpers.shareOrOpenExcel(context, exported.shareUri, exported.fileName)
                        latestExport = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open / Share")
                }
            },
            dismissButton = {
                TextButton(onClick = { latestExport = null }) {
                    Text("Done", color = TextSecondary)
                }
            }
        )
    }

    if (exportError != null) {
        AlertDialog(
            onDismissRequest = { exportError = null },
            containerColor = CardSurface,
            title = { Text("Export Error", color = TextPrimary) },
            text = { Text(exportError.orEmpty(), color = TextSecondary) },
            confirmButton = {
                Button(onClick = { exportError = null }) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
private fun TableCell(
    text: String,
    width: Dp,
    align: TextAlign,
    bold: Boolean = false,
    color: Color = TextPrimary
) {
    Text(
        text = text,
        modifier = Modifier
            .width(width)
            .padding(horizontal = 4.dp),
        textAlign = align,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}
