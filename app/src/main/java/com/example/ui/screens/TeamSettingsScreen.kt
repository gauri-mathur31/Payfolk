package com.example.ui.screens

import android.app.DatePickerDialog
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.data.db.TeamMemberEntity
import com.example.domain.DateValue
import com.example.domain.InrFormatter
import com.example.domain.PerDayRule
import com.example.ui.MyTeamUiState
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MemberQrImage
import com.example.ui.theme.AppBackground
import com.example.ui.theme.CardSurface
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.SoftSurfaceVariant
import com.example.ui.theme.TealContainer
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import kotlin.math.roundToLong

@Composable
fun TeamSettingsScreen(
    uiState: MyTeamUiState,
    onSaveMember: (
        existing: TeamMemberEntity?,
        fullName: String,
        phoneNumber: String,
        role: String,
        monthlySalary: Double,
        joiningDateIso: String,
        upiId: String,
        qrImagePath: String?
    ) -> Unit,
    onArchiveMember: (TeamMemberEntity, Boolean) -> Unit,
    onUpdateBusinessName: (String) -> Unit,
    onUpdatePerDayRule: (PerDayRule) -> Unit,
    onCopyQrUri: suspend (android.net.Uri) -> String?,
    onMemberClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingMember by remember { mutableStateOf<TeamMemberEntity?>(null) }
    var showMemberForm by remember { mutableStateOf(false) }
    var qrPreviewMember by remember { mutableStateOf<TeamMemberEntity?>(null) }

    val activeMembers = remember(uiState.allMembers) { uiState.allMembers.filter { !it.isArchived } }
    val archivedMembers = remember(uiState.allMembers) { uiState.allMembers.filter { it.isArchived } }

    var businessNameDraft by remember(uiState.settings.businessName) {
        mutableStateOf(uiState.settings.businessName)
    }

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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.team_directory_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "${activeMembers.size} active team members",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Button(
                        onClick = {
                            editingMember = null
                            showMemberForm = true
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        modifier = Modifier.testTag("add_member_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Member")
                    }
                }
            }
            HorizontalDivider(color = SoftBorder)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "Active Team",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }

                items(activeMembers, key = { it.id }) { member ->
                    DirectoryMemberCard(
                        member = member,
                        onCardClick = { onMemberClick(member.id) },
                        onQrClick = { qrPreviewMember = member },
                        onEditClick = {
                            editingMember = member
                            showMemberForm = true
                        },
                        onArchiveToggle = { onArchiveMember(member, true) }
                    )
                }

                if (archivedMembers.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Archived Members (kept in past reports)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextSecondary
                        )
                    }
                    items(archivedMembers, key = { it.id }) { member ->
                        DirectoryMemberCard(
                            member = member,
                            onCardClick = { onMemberClick(member.id) },
                            onQrClick = { qrPreviewMember = member },
                            onEditClick = {
                                editingMember = member
                                showMemberForm = true
                            },
                            onArchiveToggle = { onArchiveMember(member, false) }
                        )
                    }
                }

                // Settings Card
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Business & Salary Settings",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = CardSurface,
                        border = BorderStroke(1.dp, SoftBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Business,
                                    contentDescription = null,
                                    tint = TealPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Business Name",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Printed on WhatsApp salary receipts and monthly Excel headers",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = businessNameDraft,
                                    onValueChange = { businessNameDraft = it },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("business_name_input"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = TealPrimary,
                                        unfocusedBorderColor = SoftBorder
                                    )
                                )
                                Button(
                                    onClick = { onUpdateBusinessName(businessNameDraft) },
                                    enabled = businessNameDraft.isNotBlank() &&
                                        businessNameDraft.trim() != uiState.settings.businessName,
                                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(52.dp)
                                ) {
                                    Text("Save")
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(color = SoftBorder)
                            Spacer(modifier = Modifier.height(14.dp))

                            Text(
                                text = "Per-Day Rate Calculation Rule",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            PerDayRule.entries.forEach { rule ->
                                val selected = uiState.settings.perDayRule == rule
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onUpdatePerDayRule(rule) }
                                        .padding(vertical = 6.dp)
                                        .testTag("per_day_rule_${rule.name}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = { onUpdatePerDayRule(rule) },
                                        colors = RadioButtonDefaults.colors(selectedColor = TealPrimary)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = rule.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = rule.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    if (showMemberForm) {
        MemberFormDialog(
            existing = editingMember,
            onDismiss = { showMemberForm = false },
            onCopyQrUri = onCopyQrUri,
            onSave = { name, phone, role, salary, joiningIso, upi, qrPath ->
                onSaveMember(editingMember, name, phone, role, salary, joiningIso, upi, qrPath)
                showMemberForm = false
            }
        )
    }

    val qrTarget = qrPreviewMember
    if (qrTarget != null) {
        Dialog(onDismissRequest = { qrPreviewMember = null }) {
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
                        text = "${qrTarget.fullName}'s UPI QR",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = qrTarget.upiId.ifBlank { "No UPI ID added" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    MemberQrImage(
                        qrImagePath = qrTarget.qrImagePath,
                        upiId = qrTarget.upiId,
                        payeeName = qrTarget.fullName,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, SoftBorder, RoundedCornerShape(16.dp))
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (!qrTarget.qrImagePath.isNullOrBlank() && File(qrTarget.qrImagePath).exists()) {
                            "Uploaded QR Code"
                        } else {
                            "Scannable UPI QR generated from ${qrTarget.upiId}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { qrPreviewMember = null },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@Composable
private fun DirectoryMemberCard(
    member: TeamMemberEntity,
    onCardClick: () -> Unit,
    onQrClick: () -> Unit,
    onEditClick: () -> Unit,
    onArchiveToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick),
        shape = RoundedCornerShape(18.dp),
        color = if (member.isArchived) SoftSurfaceVariant.copy(alpha = 0.7f) else CardSurface,
        border = BorderStroke(1.dp, SoftBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MemberAvatar(fullName = member.fullName, size = 44.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = member.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${member.role} • ${InrFormatter.formatCurrency(member.monthlySalary)}/mo",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (member.upiId.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = TealContainer
                        ) {
                            Text(
                                text = member.upiId,
                                style = MaterialTheme.typography.labelSmall,
                                color = TealPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (!member.qrImagePath.isNullOrBlank()) {
                        Icon(
                            imageVector = Icons.Default.QrCode2,
                            contentDescription = "QR attached",
                            tint = TealPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = onQrClick,
                modifier = Modifier.testTag("qr_member_${member.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.QrCode2,
                    contentDescription = "View QR for ${member.fullName}",
                    tint = TealPrimary
                )
            }
            IconButton(
                onClick = onEditClick,
                modifier = Modifier.testTag("edit_member_${member.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit ${member.fullName}",
                    tint = TealPrimary
                )
            }
            IconButton(
                onClick = onArchiveToggle,
                modifier = Modifier.testTag("archive_member_${member.id}")
            ) {
                Icon(
                    imageVector = if (member.isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                    contentDescription = if (member.isArchived) "Restore ${member.fullName}" else "Archive ${member.fullName}",
                    tint = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun MemberFormDialog(
    existing: TeamMemberEntity?,
    onDismiss: () -> Unit,
    onCopyQrUri: suspend (android.net.Uri) -> String?,
    onSave: (
        fullName: String,
        phoneNumber: String,
        role: String,
        monthlySalary: Double,
        joiningDateIso: String,
        upiId: String,
        qrImagePath: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fullName by remember { mutableStateOf(existing?.fullName.orEmpty()) }
    var phone by remember { mutableStateOf(existing?.phoneNumber.orEmpty()) }
    var role by remember { mutableStateOf(existing?.role.orEmpty()) }
    var salaryText by remember {
        mutableStateOf(existing?.monthlySalary?.roundToLong()?.toString().orEmpty())
    }
    var joiningDateIso by remember {
        mutableStateOf(existing?.joiningDateIso ?: DateValue.today().toIsoString())
    }
    var upiId by remember { mutableStateOf(existing?.upiId.orEmpty()) }
    var qrImagePath by remember { mutableStateOf(existing?.qrImagePath) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val copiedPath = onCopyQrUri(uri)
                if (copiedPath != null) {
                    qrImagePath = copiedPath
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardSurface,
        title = {
            Text(
                text = if (existing == null) "Add Team Member" else "Edit Team Member",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; errorMsg = null },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("form_full_name"),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { valStr ->
                        phone = valStr.filter { it.isDigit() }.take(12)
                        errorMsg = null
                    },
                    label = { Text("WhatsApp Phone Number *") },
                    placeholder = { Text("10-digit mobile number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("form_phone"),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = role,
                    onValueChange = { role = it },
                    label = { Text("Role / Designation") },
                    placeholder = { Text("e.g. Supervisor, Helper") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("form_role"),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = salaryText,
                    onValueChange = { valStr ->
                        if (valStr.all { it.isDigit() }) {
                            salaryText = valStr
                            errorMsg = null
                        }
                    },
                    label = { Text("Monthly Salary (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("form_salary"),
                    shape = RoundedCornerShape(12.dp)
                )

                // Joining Date selector row
                OutlinedTextField(
                    value = DateValue.parse(joiningDateIso)?.formatShortDate() ?: joiningDateIso,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Joining Date") },
                    trailingIcon = {
                        IconButton(onClick = {
                            val parsed = DateValue.parse(joiningDateIso) ?: DateValue.today()
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    joiningDateIso = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)
                                },
                                parsed.year,
                                parsed.month - 1,
                                parsed.day
                            ).show()
                        }) {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = "Pick joining date",
                                tint = TealPrimary
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = upiId,
                    onValueChange = { upiId = it },
                    label = { Text("UPI ID (for PhonePe)") },
                    placeholder = { Text("e.g. name@ybl") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("form_upi"),
                    shape = RoundedCornerShape(12.dp)
                )

                // QR Code Image Upload via Zero-Permission Photo Picker
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SoftSurfaceVariant,
                    border = BorderStroke(1.dp, SoftBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            val path = qrImagePath
                            if (!path.isNullOrBlank() && File(path).exists()) {
                                AsyncImage(
                                    model = File(path),
                                    contentDescription = "Uploaded QR thumbnail",
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(1.dp, SoftBorder, RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.QrCode2,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (qrImagePath != null) "QR Code Uploaded" else "UPI QR Code Image",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Optional • Pick from gallery",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Upload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (qrImagePath != null) "Change" else "Upload")
                        }
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val salary = salaryText.toDoubleOrNull()
                    when {
                        fullName.isBlank() -> errorMsg = "Please enter the member's full name."
                        phone.length < 10 -> errorMsg = "Please enter a valid 10-digit WhatsApp number."
                        salary == null || salary <= 0 -> errorMsg = "Please enter a valid monthly salary."
                        else -> {
                            onSave(
                                fullName.trim(),
                                phone.trim(),
                                role.trim().ifBlank { "Staff" },
                                salary,
                                joiningDateIso,
                                upiId.trim(),
                                qrImagePath
                            )
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                modifier = Modifier.testTag("save_member_button")
            ) {
                Text(if (existing == null) "Add Member" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
