package com.example.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "team_members")
data class TeamMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val phoneNumber: String,
    val role: String,
    val monthlySalary: Double,
    val joiningDateIso: String,
    val upiId: String,
    val qrImagePath: String? = null,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "attendance_records",
    primaryKeys = ["memberId", "dateIso"],
    foreignKeys = [
        ForeignKey(
            entity = TeamMemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("dateIso"), Index("memberId")]
)
data class AttendanceRecordEntity(
    val memberId: Long,
    val dateIso: String,
    val statusCode: String,
    val note: String = ""
)

@Entity(
    tableName = "payouts",
    foreignKeys = [
        ForeignKey(
            entity = TeamMemberEntity::class,
            parentColumns = ["id"],
            childColumns = ["memberId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("memberId"), Index("dateIso")]
)
data class PayoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val memberId: Long,
    val dateIso: String,
    val amount: Double,
    val mode: String = "PhonePe UPI",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
