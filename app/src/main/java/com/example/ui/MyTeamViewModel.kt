package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSettings
import com.example.data.ExcelExportResult
import com.example.data.ExcelExporter
import com.example.data.PayoutReportRow
import com.example.data.SettingsStore
import com.example.data.TeamRepository
import com.example.data.db.AppDatabase
import com.example.data.db.AttendanceRecordEntity
import com.example.data.db.PayoutEntity
import com.example.data.db.TeamMemberEntity
import com.example.domain.AttendanceStatus
import com.example.domain.DateValue
import com.example.domain.MonthlyMemberSummary
import com.example.domain.PerDayRule
import com.example.domain.SalaryCalculator
import com.example.domain.YearMonthValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DailyMemberRow(
    val member: TeamMemberEntity,
    val status: AttendanceStatus,
    val note: String
)

data class MyTeamUiState(
    val isLoading: Boolean = true,
    val selectedDate: DateValue = DateValue.today(),
    val searchQuery: String = "",
    val selectedReportMonth: YearMonthValue = DateValue.today().toYearMonth(),
    val settings: AppSettings = AppSettings(),
    val allMembers: List<TeamMemberEntity> = emptyList(),
    val activeMembers: List<TeamMemberEntity> = emptyList(),
    val dailyRows: List<DailyMemberRow> = emptyList(),
    val reportSummaries: List<MonthlyMemberSummary> = emptyList(),
    val reportPayoutRows: List<PayoutReportRow> = emptyList(),
    val totalTeamPayroll: Double = 0.0,
    val totalTeamPaid: Double = 0.0,
    val totalTeamRemaining: Double = 0.0,
    val allAttendance: List<AttendanceRecordEntity> = emptyList(),
    val allPayouts: List<PayoutEntity> = emptyList(),
    val isExportingExcel: Boolean = false
)

class MyTeamViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val settingsStore = SettingsStore(application)
    val repository = TeamRepository(application, database.myTeamDao(), settingsStore)

    private val selectedDateFlow = MutableStateFlow(DateValue.today())
    private val searchQueryFlow = MutableStateFlow("")
    private val selectedReportMonthFlow = MutableStateFlow(DateValue.today().toYearMonth())
    private val isExportingFlow = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            repository.seedInitialDataIfNeeded()
        }
    }

    private val dataFlow = combine(
        repository.allMembers,
        repository.allAttendance,
        repository.allPayouts,
        repository.settings
    ) { members, attendance, payouts, settings ->
        DataSnapshot(members, attendance, payouts, settings)
    }

    private val filterFlow = combine(
        selectedDateFlow,
        searchQueryFlow,
        selectedReportMonthFlow,
        isExportingFlow
    ) { date, query, reportMonth, isExporting ->
        FilterSnapshot(date, query, reportMonth, isExporting)
    }

    val uiState: StateFlow<MyTeamUiState> = combine(dataFlow, filterFlow) { data, filter ->
        val activeMembers = data.members.filter { !it.isArchived }
        val dateIso = filter.selectedDate.toIsoString()
        val queryLower = filter.searchQuery.trim().lowercase()

        val dailyRows = activeMembers
            .filter {
                queryLower.isEmpty() ||
                    it.fullName.lowercase().contains(queryLower) ||
                    it.role.lowercase().contains(queryLower)
            }
            .map { member ->
                val rec = data.attendance.firstOrNull { it.memberId == member.id && it.dateIso == dateIso }
                DailyMemberRow(
                    member = member,
                    status = AttendanceStatus.fromCode(rec?.statusCode),
                    note = rec?.note.orEmpty()
                )
            }

        val monthKey = filter.selectedReportMonth.toMonthKey()
        val reportMembers = data.members.filter { member ->
            !member.isArchived ||
                data.payouts.any { it.memberId == member.id && it.dateIso.startsWith(monthKey) } ||
                data.attendance.any { it.memberId == member.id && it.dateIso.startsWith(monthKey) }
        }

        val reportSummaries = reportMembers.map { member ->
            SalaryCalculator.calculateMonthlySummary(
                member = member,
                yearMonth = filter.selectedReportMonth,
                perDayRule = data.settings.perDayRule,
                attendanceRecords = data.attendance,
                payouts = data.payouts
            )
        }

        val memberNameById = data.members.associate { it.id to it.fullName }
        val reportPayoutRows = data.payouts
            .filter { it.dateIso.startsWith(monthKey) }
            .map { payout ->
                PayoutReportRow(
                    payout = payout,
                    memberName = memberNameById[payout.memberId] ?: "Team Member"
                )
            }

        MyTeamUiState(
            isLoading = false,
            selectedDate = filter.selectedDate,
            searchQuery = filter.searchQuery,
            selectedReportMonth = filter.selectedReportMonth,
            settings = data.settings,
            allMembers = data.members,
            activeMembers = activeMembers,
            dailyRows = dailyRows,
            reportSummaries = reportSummaries,
            reportPayoutRows = reportPayoutRows,
            totalTeamPayroll = reportSummaries.sumOf { it.earnedSalary },
            totalTeamPaid = reportSummaries.sumOf { it.totalPaid },
            totalTeamRemaining = reportSummaries.sumOf { it.remainingBalance },
            allAttendance = data.attendance,
            allPayouts = data.payouts,
            isExportingExcel = filter.isExporting
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MyTeamUiState()
    )

    fun setSelectedDate(date: DateValue) {
        selectedDateFlow.value = date
    }

    fun shiftSelectedDate(deltaDays: Int) {
        selectedDateFlow.value = selectedDateFlow.value.plusDays(deltaDays)
    }

    fun setSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun shiftReportMonth(deltaMonths: Int) {
        selectedReportMonthFlow.value = if (deltaMonths < 0) {
            selectedReportMonthFlow.value.previous()
        } else {
            selectedReportMonthFlow.value.next()
        }
    }

    fun setReportMonth(ym: YearMonthValue) {
        selectedReportMonthFlow.value = ym
    }

    fun setAttendanceStatus(
        memberId: Long,
        dateIso: String,
        status: AttendanceStatus,
        note: String = ""
    ) {
        viewModelScope.launch {
            repository.setAttendanceStatus(memberId, dateIso, status, note)
        }
    }

    fun recordPayout(
        memberId: Long,
        dateIso: String,
        amount: Double,
        note: String
    ) {
        viewModelScope.launch {
            repository.recordPayout(
                memberId = memberId,
                dateIso = dateIso,
                amount = amount,
                mode = "PhonePe UPI",
                note = note
            )
        }
    }

    fun deletePayout(payoutId: Long) {
        viewModelScope.launch {
            repository.deletePayout(payoutId)
        }
    }

    fun saveMember(
        existing: TeamMemberEntity?,
        fullName: String,
        phoneNumber: String,
        role: String,
        monthlySalary: Double,
        joiningDateIso: String,
        upiId: String,
        qrImagePath: String?
    ) {
        viewModelScope.launch {
            val entity = if (existing == null) {
                TeamMemberEntity(
                    fullName = fullName.trim(),
                    phoneNumber = phoneNumber.trim(),
                    role = role.trim(),
                    monthlySalary = monthlySalary,
                    joiningDateIso = joiningDateIso.trim(),
                    upiId = upiId.trim(),
                    qrImagePath = qrImagePath
                )
            } else {
                existing.copy(
                    fullName = fullName.trim(),
                    phoneNumber = phoneNumber.trim(),
                    role = role.trim(),
                    monthlySalary = monthlySalary,
                    joiningDateIso = joiningDateIso.trim(),
                    upiId = upiId.trim(),
                    qrImagePath = qrImagePath
                )
            }
            repository.saveMember(entity)
        }
    }

    fun setMemberArchived(member: TeamMemberEntity, archived: Boolean) {
        viewModelScope.launch {
            repository.setMemberArchived(member, archived)
        }
    }

    fun updateBusinessName(name: String) {
        viewModelScope.launch { repository.updateBusinessName(name) }
    }

    fun updatePerDayRule(rule: PerDayRule) {
        viewModelScope.launch { repository.updatePerDayRule(rule) }
    }

    fun updateAutoWhatsAppReceipt(enabled: Boolean) {
        viewModelScope.launch { repository.updateAutoWhatsAppReceipt(enabled) }
    }

    suspend fun copyQrImage(uri: Uri): String? {
        return repository.copyQrImageToAppStorage(uri)
    }

    fun updateMemberQr(member: TeamMemberEntity, uri: Uri) {
        viewModelScope.launch {
            val copied = repository.copyQrImageToAppStorage(uri) ?: return@launch
            repository.saveMember(member.copy(qrImagePath = copied))
        }
    }

    fun calculateMemberSummary(
        member: TeamMemberEntity,
        yearMonth: YearMonthValue,
        state: MyTeamUiState
    ): MonthlyMemberSummary {
        return SalaryCalculator.calculateMonthlySummary(
            member = member,
            yearMonth = yearMonth,
            perDayRule = state.settings.perDayRule,
            attendanceRecords = state.allAttendance,
            payouts = state.allPayouts
        )
    }

    fun exportMonthlyExcel(onResult: (Result<ExcelExportResult>) -> Unit) {
        val snapshot = uiState.value
        if (isExportingFlow.value) return
        viewModelScope.launch {
            isExportingFlow.value = true
            val result = ExcelExporter.exportMonthlyWorkbook(
                context = getApplication(),
                businessName = snapshot.settings.businessName,
                yearMonth = snapshot.selectedReportMonth,
                perDayRule = snapshot.settings.perDayRule,
                summaries = snapshot.reportSummaries,
                payoutRows = snapshot.reportPayoutRows
            )
            isExportingFlow.value = false
            onResult(result)
        }
    }

    private data class DataSnapshot(
        val members: List<TeamMemberEntity>,
        val attendance: List<AttendanceRecordEntity>,
        val payouts: List<PayoutEntity>,
        val settings: AppSettings
    )

    private data class FilterSnapshot(
        val selectedDate: DateValue,
        val searchQuery: String,
        val selectedReportMonth: YearMonthValue,
        val isExporting: Boolean
    )
}
