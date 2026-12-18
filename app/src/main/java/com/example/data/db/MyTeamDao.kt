package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MyTeamDao {

    @Query("SELECT * FROM team_members ORDER BY isArchived ASC, fullName ASC")
    fun observeAllMembers(): Flow<List<TeamMemberEntity>>

    @Query("SELECT * FROM team_members WHERE isArchived = 0 ORDER BY fullName ASC")
    fun observeActiveMembers(): Flow<List<TeamMemberEntity>>

    @Query("SELECT COUNT(*) FROM team_members")
    suspend fun getMemberCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: TeamMemberEntity): Long

    @Update
    suspend fun updateMember(member: TeamMemberEntity)

    @Query("SELECT * FROM attendance_records")
    fun observeAllAttendance(): Flow<List<AttendanceRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendance(record: AttendanceRecordEntity)

    @Query("DELETE FROM attendance_records WHERE memberId = :memberId AND dateIso = :dateIso")
    suspend fun deleteAttendance(memberId: Long, dateIso: String)

    @Query("SELECT * FROM payouts ORDER BY dateIso DESC, createdAt DESC")
    fun observeAllPayouts(): Flow<List<PayoutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayout(payout: PayoutEntity): Long

    @Query("DELETE FROM payouts WHERE id = :payoutId")
    suspend fun deletePayoutById(payoutId: Long)
}
