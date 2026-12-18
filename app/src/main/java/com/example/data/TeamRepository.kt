package com.example.data

import android.content.Context
import android.net.Uri
import com.example.data.db.AttendanceRecordEntity
import com.example.data.db.MyTeamDao
import com.example.data.db.PayoutEntity
import com.example.data.db.TeamMemberEntity
import com.example.domain.AttendanceStatus
import com.example.domain.DateValue
import com.example.domain.PerDayRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class TeamRepository(
    private val context: Context,
    private val dao: MyTeamDao,
    private val settingsStore: SettingsStore
) {
    val allMembers: Flow<List<TeamMemberEntity>> = dao.observeAllMembers()
    val activeMembers: Flow<List<TeamMemberEntity>> = dao.observeActiveMembers()
    val allAttendance: Flow<List<AttendanceRecordEntity>> = dao.observeAllAttendance()
    val allPayouts: Flow<List<PayoutEntity>> = dao.observeAllPayouts()
    val settings: Flow<AppSettings> = settingsStore.settingsFlow

    suspend fun seedInitialDataIfNeeded() {
        val alreadySeeded = settingsStore.isSeededFlow.first()
        if (alreadySeeded || dao.getMemberCount() > 0) {
            settingsStore.markSeeded()
            return
        }

        val today = DateValue.today()
        val ym = today.toYearMonth()
        val day3 = DateValue(ym.year, ym.month, minOf(3, ym.daysInMonth())).toIsoString()
        val day6 = DateValue(ym.year, ym.month, minOf(6, ym.daysInMonth())).toIsoString()
        val day10 = DateValue(ym.year, ym.month, minOf(10, ym.daysInMonth())).toIsoString()
        val day12 = DateValue(ym.year, ym.month, minOf(12, ym.daysInMonth())).toIsoString()
        val day14 = DateValue(ym.year, ym.month, minOf(14, ym.daysInMonth())).toIsoString()

        val rahulId = dao.insertMember(
            TeamMemberEntity(
                fullName = "Rahul Sharma",
                phoneNumber = "9876543210",
                role = "Supervisor",
                monthlySalary = 18000.0,
                joiningDateIso = "2024-03-10",
                upiId = "rahul.sharma@ybl"
            )
        )
        val amitId = dao.insertMember(
            TeamMemberEntity(
                fullName = "Amit Patel",
                phoneNumber = "9820112233",
                role = "Delivery Lead",
                monthlySalary = 15000.0,
                joiningDateIso = "2024-03-15",
                upiId = "amitpatel@ybl"
            )
        )
        val sunitaId = dao.insertMember(
            TeamMemberEntity(
                fullName = "Sunita Roy",
                phoneNumber = "9831445566",
                role = "Store Manager",
                monthlySalary = 20000.0,
                joiningDateIso = "2023-11-01",
                upiId = "sunitaroy@okicici"
            )
        )
        val vikramId = dao.insertMember(
            TeamMemberEntity(
                fullName = "Vikram Singh",
                phoneNumber = "9711889900",
                role = "Helper",
                monthlySalary = 12000.0,
                joiningDateIso = "2025-01-05",
                upiId = "vikram.singh@paytm"
            )
        )

        // Pre-load realistic sample exceptions so reports & calendar dots are immediately testable
        dao.upsertAttendance(AttendanceRecordEntity(rahulId, day6, AttendanceStatus.OT_FULL.code, "Sunday stock audit"))
        dao.upsertAttendance(AttendanceRecordEntity(amitId, day3, AttendanceStatus.ABSENT.code, "Family function"))
        dao.upsertAttendance(AttendanceRecordEntity(amitId, day12, AttendanceStatus.OT_FULL.code, "Festival rush delivery"))
        dao.upsertAttendance(AttendanceRecordEntity(vikramId, today.toIsoString(), AttendanceStatus.HALF_DAY.code, "Left at 2 PM"))
        dao.upsertAttendance(AttendanceRecordEntity(vikramId, day10, AttendanceStatus.ABSENT.code, "Medical leave"))
        dao.upsertAttendance(AttendanceRecordEntity(sunitaId, day14, AttendanceStatus.OT_HALF.code, "Inventory closing"))

        dao.insertPayout(
            PayoutEntity(
                memberId = amitId,
                dateIso = day10,
                amount = 5000.0,
                mode = "PhonePe UPI",
                note = "Mid-month advance"
            )
        )
        dao.insertPayout(
            PayoutEntity(
                memberId = rahulId,
                dateIso = day12,
                amount = 8000.0,
                mode = "PhonePe UPI",
                note = "Part salary payment"
            )
        )
        dao.insertPayout(
            PayoutEntity(
                memberId = sunitaId,
                dateIso = day14,
                amount = 10000.0,
                mode = "PhonePe UPI",
                note = "First half payout"
            )
        )

        settingsStore.markSeeded()
    }

    suspend fun setAttendanceStatus(
        memberId: Long,
        dateIso: String,
        status: AttendanceStatus,
        note: String = ""
    ) {
        if (status == AttendanceStatus.FULL_DAY && note.isBlank()) {
            // Default-Present Rule: removing exception restores Full Day cleanly
            dao.deleteAttendance(memberId, dateIso)
        } else {
            dao.upsertAttendance(
                AttendanceRecordEntity(
                    memberId = memberId,
                    dateIso = dateIso,
                    statusCode = status.code,
                    note = note.trim()
                )
            )
        }
    }

    suspend fun saveMember(member: TeamMemberEntity): Long {
        return if (member.id == 0L) {
            dao.insertMember(member)
        } else {
            dao.updateMember(member)
            member.id
        }
    }

    suspend fun setMemberArchived(member: TeamMemberEntity, archived: Boolean) {
        dao.updateMember(member.copy(isArchived = archived))
    }

    suspend fun recordPayout(
        memberId: Long,
        dateIso: String,
        amount: Double,
        mode: String = "PhonePe UPI",
        note: String = ""
    ): Long {
        return dao.insertPayout(
            PayoutEntity(
                memberId = memberId,
                dateIso = dateIso,
                amount = amount,
                mode = mode,
                note = note.trim()
            )
        )
    }

    suspend fun deletePayout(payoutId: Long) {
        dao.deletePayoutById(payoutId)
    }

    suspend fun updateBusinessName(name: String) = settingsStore.updateBusinessName(name)

    suspend fun updatePerDayRule(rule: PerDayRule) = settingsStore.updatePerDayRule(rule)

    suspend fun updateAutoWhatsAppReceipt(enabled: Boolean) = settingsStore.updateAutoWhatsAppReceipt(enabled)

    suspend fun copyQrImageToAppStorage(sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val qrDir = File(context.filesDir, "qr_codes").apply { mkdirs() }
            val outFile = File(qrDir, "qr_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (outFile.exists() && outFile.length() > 0) outFile.absolutePath else null
        }.getOrNull()
    }
}
