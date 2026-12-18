package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.data.db.PayoutEntity
import com.example.domain.AttendanceStatus
import com.example.domain.DateValue
import com.example.domain.InrFormatter
import com.example.domain.IntentHelpers
import com.example.domain.MonthlyMemberSummary
import com.example.domain.PerDayRule
import com.example.domain.SalaryCalculator
import com.example.domain.YearMonthValue
import com.example.ui.MyTeamUiState
import com.example.ui.components.AttendanceStatusPillSelector
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MemberQrImage
import com.example.ui.components.attendanceStatusStyle
import com.example.ui.theme.AbsentContent
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardSurface
import com.example.ui.theme.PhonePePurple
import com.example.ui.theme.PhonePePurpleLight
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.SoftSurfaceVariant
import com.example.ui.theme.TealContainer
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberSalaryScreen(
    memberId: Long,
    uiState: MyTeamUiState,
    onBack: () -> Unit,
    onSetAttendance: (Long, String, AttendanceStatus, String) -> Unit,
    onRecordPayout: (Long, String, Double, String) -> Unit,
    onDeletePayout: (Long) -> Unit,
    onToggleAutoWhatsApp: (Boolean) -> Unit,
    onUpdateMemberQr: (com.example.data.db.TeamMemberEntity, Uri) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val member = uiState.allMembers.firstOrNull { it.id == memberId }
    if (member == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.salary_payout_title)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back_content_desc)
                            )
                        }
                    }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Team member not found", color = TextSecondary)
            }
        }
        return
    }

    var selectedMonth by remember { mutableStateOf(uiState.selectedDate.toYearMonth()) }
    val summary = remember(member, selectedMonth, uiState.settings.perDayRule, uiState.allAttendance, uiState.allPayouts) {
        SalaryCalculator.calculateMonthlySummary(
            member = member,
            yearMonth = selectedMonth,
            perDayRule = uiState.settings.perDayRule,
            attendanceRecords = uiState.allAttendance,
            payouts = uiState.allPayouts
        )
    }

    val monthKey = selectedMonth.toMonthKey()
    val monthPayouts = remember(uiState.allPayouts, member.id, monthKey) {
        uiState.allPayouts.filter { it.memberId == member.id && it.dateIso.startsWith(monthKey) }
    }

    var amountInput by remember(member.id, selectedMonth) {
        mutableStateOf(
            summary.remainingBalance.roundToLong().coerceAtLeast(0L).toString()
        )
    }
    LaunchedEffect(summary.remainingBalance) {
        amountInput = summary.remainingBalance.roundToLong().coerceAtLeast(0L).toString()
    }
    var payoutNoteInput by remember { mutableStateOf("") }

    var editingDay by remember { mutableStateOf<Int?>(null) }
    var showQrModal by remember { mutableStateOf(false) }
    var pendingPaymentConfirmAmount by remember { mutableStateOf<Double?>(null) }
    var pendingPaymentConfirmNote by remember { mutableStateOf("") }
    var payoutToDelete by remember { mutableStateOf<PayoutEntity?>(null) }
    var receiptPreviewText by remember { mutableStateOf<String?>(null) }

    val qrPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUpdateMemberQr(member, uri)
            scope.launch { snackbarHostState.showSnackbar("Updated UPI QR image") }
        }
    }

    Scaffold(
        containerColor = AppBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CardSurface,
                    titleContentColor = TextPrimary
                ),
                title = {
                    Text(
                        text = stringResource(R.string.salary_payout_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("back_to_attendance_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back_content_desc),
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showQrModal = true },
                        modifier = Modifier.testTag("topbar_qr_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCode2,
                            contentDescription = "View UPI QR Code",
                            tint = TealPrimary
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Month Switcher
                item {
                    MonthSwitcherBar(
                        yearMonth = selectedMonth,
                        onPrevious = { selectedMonth = selectedMonth.previous() },
                        onNext = { selectedMonth = selectedMonth.next() }
                    )
                }

                // Member & Salary Summary Card
                item {
                    MemberSalarySummaryCard(
                        summary = summary,
                        perDayRule = uiState.settings.perDayRule
                    )
                }

                // Interactive Monthly Attendance Calendar
                item {
                    MonthlyAttendanceCalendarCard(
                        summary = summary,
                        onDayClick = { day -> editingDay = day }
                    )
                }

                // PhonePe Payout Card
                item {
                    PayoutActionCard(
                        member = member,
                        amountInput = amountInput,
                        onAmountChange = { amountInput = it },
                        noteInput = payoutNoteInput,
                        onNoteChange = { payoutNoteInput = it },
                        autoWhatsApp = uiState.settings.autoOpenWhatsAppReceipt,
                        onToggleAutoWhatsApp = onToggleAutoWhatsApp,
                        onCopyUpi = {
                            if (member.upiId.isBlank()) {
                                scope.launch { snackbarHostState.showSnackbar("No UPI ID saved for ${member.fullName}") }
                            } else {
                                IntentHelpers.copyToClipboard(context, "UPI ID", member.upiId)
                                scope.launch { snackbarHostState.showSnackbar("Copied ${member.upiId}") }
                            }
                        },
                        onViewQr = { showQrModal = true },
                        onPayViaPhonePe = {
                            val amount = amountInput.toDoubleOrNull()
                            if (amount == null || amount <= 0.0) {
                                scope.launch { snackbarHostState.showSnackbar("Enter a valid payment amount") }
                                return@PayoutActionCard
                            }
                            if (member.upiId.isBlank()) {
                                scope.launch { snackbarHostState.showSnackbar("Please add a UPI ID in Team tab first") }
                                return@PayoutActionCard
                            }
                            val launched = IntentHelpers.launchPhonePeOrUpiPayment(
                                context = context,
                                upiId = member.upiId,
                                payeeName = member.fullName,
                                amount = amount,
                                note = payoutNoteInput.ifBlank { "Salary" }
                            )
                            pendingPaymentConfirmAmount = amount
                            pendingPaymentConfirmNote = payoutNoteInput.trim()
                            if (!launched) {
                                scope.launch {
                                    snackbarHostState.showSnackbar("No UPI app detected — confirm manually if paid via QR/bank")
                                }
                            }
                        }
                    )
                }

                // Payout History Header
                item {
                    Text(
                        text = "Payout History (${selectedMonth.formatShort()})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (monthPayouts.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = CardSurface,
                            border = BorderStroke(1.dp, SoftBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = TextMuted
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "No payments recorded for ${selectedMonth.formatFull()} yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(monthPayouts, key = { it.id }) { payout ->
                        PayoutHistoryItemCard(
                            payout = payout,
                            onSendWhatsApp = {
                                val opened = IntentHelpers.launchWhatsAppReceipt(
                                    context = context,
                                    phoneNumber = member.phoneNumber,
                                    businessName = uiState.settings.businessName,
                                    summary = summary,
                                    amountPaid = payout.amount,
                                    paymentDateIso = payout.dateIso
                                )
                                if (!opened) {
                                    receiptPreviewText = IntentHelpers.formatWhatsAppReceiptMessage(
                                        businessName = uiState.settings.businessName,
                                        summary = summary,
                                        amountPaid = payout.amount,
                                        paymentDateIso = payout.dateIso
                                    )
                                }
                            },
                            onDeleteClick = { payoutToDelete = payout }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }

    // Modal 1: Edit day attendance status & note
    val dayToEdit = editingDay
    if (dayToEdit != null) {
        val currentStatus = summary.dayStatusMap[dayToEdit] ?: AttendanceStatus.FULL_DAY
        val currentNote = summary.dayNoteMap[dayToEdit].orEmpty()
        EditDayAttendanceDialog(
            memberId = member.id,
            date = DateValue(selectedMonth.year, selectedMonth.month, dayToEdit),
            initialStatus = currentStatus,
            initialNote = currentNote,
            onDismiss = { editingDay = null },
            onSave = { status, note ->
                val dateIso = DateValue(selectedMonth.year, selectedMonth.month, dayToEdit).toIsoString()
                onSetAttendance(member.id, dateIso, status, note)
                editingDay = null
            }
        )
    }

    // Modal 2: QR Code Viewer
    if (showQrModal) {
        Dialog(onDismissRequest = { showQrModal = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CardSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${member.fullName}'s UPI QR",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = member.upiId.ifBlank { "No UPI ID added" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    val qrPath = member.qrImagePath
                    val hasUploadedFile = !qrPath.isNullOrBlank() && File(qrPath).exists()
                    if (hasUploadedFile || member.upiId.isNotBlank()) {
                        MemberQrImage(
                            qrImagePath = qrPath,
                            upiId = member.upiId,
                            payeeName = member.fullName,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, SoftBorder, RoundedCornerShape(16.dp))
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (hasUploadedFile) {
                                "Uploaded QR Code"
                            } else {
                                "Scannable UPI QR generated from ${member.upiId}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(SoftSurfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.QrCode2,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.size(56.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Add a UPI ID or upload a QR image\nto display it here.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                qrPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (!qrPath.isNullOrBlank()) "Change QR" else "Upload QR")
                        }
                        Button(
                            onClick = { showQrModal = false },
                            colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Close")
                        }
                    }
                }
            }
        }
    }

    // Modal 3: PhonePe "Payment completed?" confirmation
    val confirmAmount = pendingPaymentConfirmAmount
    if (confirmAmount != null) {
        AlertDialog(
            onDismissRequest = { pendingPaymentConfirmAmount = null },
            containerColor = CardSurface,
            title = {
                Text(
                    text = "Payment completed?",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = "Record ${InrFormatter.formatCurrency(confirmAmount)} paid to ${member.fullName} today?",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val todayIso = DateValue.today().toIsoString()
                        onRecordPayout(member.id, todayIso, confirmAmount, pendingPaymentConfirmNote)
                        payoutNoteInput = ""
                        pendingPaymentConfirmAmount = null

                        if (uiState.settings.autoOpenWhatsAppReceipt) {
                            val updatedSummary = summary.copy(
                                totalPaid = summary.totalPaid + confirmAmount,
                                remainingBalance = summary.remainingBalance - confirmAmount
                            )
                            val opened = IntentHelpers.launchWhatsAppReceipt(
                                context = context,
                                phoneNumber = member.phoneNumber,
                                businessName = uiState.settings.businessName,
                                summary = updatedSummary,
                                amountPaid = confirmAmount,
                                paymentDateIso = todayIso
                            )
                            if (!opened) {
                                receiptPreviewText = IntentHelpers.formatWhatsAppReceiptMessage(
                                    businessName = uiState.settings.businessName,
                                    summary = updatedSummary,
                                    amountPaid = confirmAmount,
                                    paymentDateIso = todayIso
                                )
                            }
                        }
                        scope.launch {
                            snackbarHostState.showSnackbar("Recorded ${InrFormatter.formatCurrency(confirmAmount)} payout")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                    modifier = Modifier.testTag("confirm_record_payout_button")
                ) {
                    Text("Yes, Record Payout")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPaymentConfirmAmount = null }) {
                    Text("Not Yet", color = TextSecondary)
                }
            }
        )
    }

    // Modal 4: Confirm delete payout
    val toDelete = payoutToDelete
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { payoutToDelete = null },
            containerColor = CardSurface,
            title = { Text("Remove Payout Entry?", color = TextPrimary) },
            text = {
                Text(
                    "Remove ${InrFormatter.formatCurrency(toDelete.amount)} payment from ${selectedMonth.formatShort()}?",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePayout(toDelete.id)
                        payoutToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AbsentContent)
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { payoutToDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    // Modal 5: WhatsApp receipt preview fallback when WhatsApp app is not installed
    val previewMsg = receiptPreviewText
    if (previewMsg != null) {
        AlertDialog(
            onDismissRequest = { receiptPreviewText = null },
            containerColor = CardSurface,
            title = { Text("WhatsApp Receipt", color = TextPrimary) },
            text = {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SoftSurfaceVariant,
                    border = BorderStroke(1.dp, SoftBorder)
                ) {
                    Text(
                        text = previewMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        IntentHelpers.copyToClipboard(context, "Salary Receipt", previewMsg)
                        receiptPreviewText = null
                        scope.launch { snackbarHostState.showSnackbar("Receipt copied to clipboard") }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
                ) {
                    Text("Copy Receipt")
                }
            },
            dismissButton = {
                TextButton(onClick = { receiptPreviewText = null }) {
                    Text("Close", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
fun MonthSwitcherBar(
    yearMonth: YearMonthValue,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, SoftBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPrevious, modifier = Modifier.testTag("prev_month_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.prev_month_desc),
                    tint = TextPrimary
                )
            }
            Text(
                text = yearMonth.formatFull(),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            IconButton(onClick = onNext, modifier = Modifier.testTag("next_month_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.next_month_desc),
                    tint = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun MemberSalarySummaryCard(
    summary: MonthlyMemberSummary,
    perDayRule: PerDayRule
) {
    val member = summary.member
    val joinedLabel = DateValue.parse(member.joiningDateIso)?.formatShortDate() ?: member.joiningDateIso
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, SoftBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MemberAvatar(fullName = member.fullName, size = 50.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = member.fullName,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "${member.role} • Joined $joinedLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = SoftBorder)
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Monthly Salary",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = InrFormatter.formatCurrency(member.monthlySalary),
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "${InrFormatter.formatPreciseRate(summary.perDayRate)} / day (${perDayRule.label})",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(bottom = 5.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = SoftBorder)
            Spacer(modifier = Modifier.height(12.dp))

            SummaryLineRow(
                label = "Effective Days Worked",
                value = "${InrFormatter.formatDayCount(summary.effectiveDaysWorked)} / ${summary.daysInMonth} days"
            )
            SummaryLineRow(
                label = "Overtime Days",
                value = "${InrFormatter.formatDayCount(summary.overtimeDays)} days"
            )
            val deductionAmount = (summary.absencesCount + 0.5 * summary.halfDaysCount) * summary.perDayRate
            val overtimeBonus = (summary.otFullCount + 0.5 * summary.otHalfCount) * summary.perDayRate
            if (deductionAmount > 0.0) {
                SummaryLineRow(
                    label = "Leave Deductions (${summary.absencesCount}A, ${summary.halfDaysCount}H)",
                    value = "-${InrFormatter.formatCurrency(deductionAmount)}"
                )
            }
            if (overtimeBonus > 0.0) {
                SummaryLineRow(
                    label = "Overtime Pay (+${InrFormatter.formatDayCount(summary.overtimeDays)}d)",
                    value = "+${InrFormatter.formatCurrency(overtimeBonus)}"
                )
            }
            SummaryLineRow(
                label = "Total Earned Salary",
                value = InrFormatter.formatCurrency(summary.earnedSalary),
                valueBold = true
            )
            SummaryLineRow(
                label = "Total Paid",
                value = InrFormatter.formatCurrency(summary.totalPaid)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = TealContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Remaining Balance",
                        style = MaterialTheme.typography.titleSmall,
                        color = TealPrimary
                    )
                    Text(
                        text = InrFormatter.formatCurrency(summary.remainingBalance),
                        style = MaterialTheme.typography.titleLarge,
                        color = TealPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryLineRow(
    label: String,
    value: String,
    valueBold: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (valueBold) FontWeight.Bold else FontWeight.SemiBold,
            color = TextPrimary
        )
    }
}

@Composable
private fun MonthlyAttendanceCalendarCard(
    summary: MonthlyMemberSummary,
    onDayClick: (Int) -> Unit
) {
    val ym = summary.yearMonth
    val offset = ym.firstDayOfWeekOffsetMondayStart()
    val totalCells = offset + summary.daysInMonth
    val weeks = (totalCells + 6) / 7
    val weekdays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, SoftBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Attendance Calendar",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Tap any date to edit",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                weekdays.forEach { dayName ->
                    Text(
                        text = dayName,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            for (week in 0 until weeks) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (col in 0 until 7) {
                        val cellIndex = week * 7 + col
                        val day = cellIndex - offset + 1
                        if (day in 1..summary.daysInMonth) {
                            val status = summary.dayStatusMap[day] ?: AttendanceStatus.FULL_DAY
                            val style = attendanceStatusStyle(status)
                            val hasNote = summary.dayNoteMap.containsKey(day)

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (status == AttendanceStatus.FULL_DAY) {
                                            SoftSurfaceVariant.copy(alpha = 0.5f)
                                        } else {
                                            style.container.copy(alpha = 0.7f)
                                        }
                                    )
                                    .clickable { onDayClick(day) }
                                    .padding(vertical = 6.dp)
                                    .testTag("calendar_day_$day"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = day.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (status == AttendanceStatus.FULL_DAY) TextPrimary else style.content,
                                        fontWeight = if (hasNote) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(style.dot)
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LegendDot("Full", attendanceStatusStyle(AttendanceStatus.FULL_DAY).dot)
                LegendDot("Half", attendanceStatusStyle(AttendanceStatus.HALF_DAY).dot)
                LegendDot("Absent", attendanceStatusStyle(AttendanceStatus.ABSENT).dot)
                LegendDot("OT", attendanceStatusStyle(AttendanceStatus.OT_FULL).dot)
                LegendDot("OT-H", attendanceStatusStyle(AttendanceStatus.OT_HALF).dot)
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun PayoutActionCard(
    member: com.example.data.db.TeamMemberEntity,
    amountInput: String,
    onAmountChange: (String) -> Unit,
    noteInput: String,
    onNoteChange: (String) -> Unit,
    autoWhatsApp: Boolean,
    onToggleAutoWhatsApp: (Boolean) -> Unit,
    onCopyUpi: () -> Unit,
    onViewQr: () -> Unit,
    onPayViaPhonePe: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, SoftBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "PhonePe & UPI Payout",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Saved UPI ID + Copy + View QR Code
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SoftSurfaceVariant,
                border = BorderStroke(1.dp, SoftBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Saved UPI ID",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Text(
                                text = member.upiId.ifBlank { "Not added yet" },
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onCopyUpi,
                            modifier = Modifier.testTag("copy_upi_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy UPI ID",
                                tint = TealPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        MemberQrImage(
                            qrImagePath = member.qrImagePath,
                            upiId = member.upiId,
                            payeeName = member.fullName,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, SoftBorder, RoundedCornerShape(10.dp))
                                .clickable(onClick = onViewQr)
                                .testTag("upi_qr_thumbnail")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onViewQr,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("view_qr_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SoftBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CardSurface,
                            contentColor = TextPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCode2,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = TealPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("View QR Code")
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Payment Amount & Note Inputs
            OutlinedTextField(
                value = amountInput,
                onValueChange = { valStr ->
                    if (valStr.all { it.isDigit() || it == '.' }) {
                        onAmountChange(valStr)
                    }
                },
                label = { Text("Payment Amount (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("payout_amount_input"),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TealPrimary,
                    unfocusedBorderColor = SoftBorder
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = noteInput,
                onValueChange = onNoteChange,
                label = { Text("Short Note (optional)") },
                placeholder = { Text("e.g. Mid-month advance or Full salary") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("payout_note_input"),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TealPrimary,
                    unfocusedBorderColor = SoftBorder
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Primary PhonePe Purple Pay Button
            Button(
                onClick = onPayViaPhonePe,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("pay_via_phonepe_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PhonePePurple,
                    contentColor = Color.White
                )
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "पे",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.pay_via_phonepe),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = SoftBorder)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Auto-open WhatsApp Receipt",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "Open receipt message right after recording payment",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Switch(
                    checked = autoWhatsApp,
                    onCheckedChange = onToggleAutoWhatsApp,
                    modifier = Modifier.testTag("auto_whatsapp_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = TealPrimary
                    )
                )
            }
        }
    }
}

@Composable
private fun PayoutHistoryItemCard(
    payout: PayoutEntity,
    onSendWhatsApp: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val dateLabel = DateValue.parse(payout.dateIso)?.formatShortDate() ?: payout.dateIso
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, SoftBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = InrFormatter.formatCurrency(payout.amount),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "$dateLabel • ${payout.mode}" + if (payout.note.isNotBlank()) " • ${payout.note}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove payout",
                        tint = TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onSendWhatsApp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("send_whatsapp_receipt_${payout.id}"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.35f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = TealContainer.copy(alpha = 0.55f),
                    contentColor = TealPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Chat,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Send Receipt on WhatsApp",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun EditDayAttendanceDialog(
    memberId: Long,
    date: DateValue,
    initialStatus: AttendanceStatus,
    initialNote: String,
    onDismiss: () -> Unit,
    onSave: (AttendanceStatus, String) -> Unit
) {
    var status by remember { mutableStateOf(initialStatus) }
    var note by remember { mutableStateOf(initialNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Column {
                Text(
                    text = date.formatDisplayHeader(),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = date.formatShortDate(),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        },
        text = {
            Column {
                AttendanceStatusPillSelector(
                    selectedStatus = status,
                    memberId = memberId,
                    onSelect = { status = it }
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Optional Note") },
                    placeholder = { Text("e.g. Festival duty, Doctor visit") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(status, note) },
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
