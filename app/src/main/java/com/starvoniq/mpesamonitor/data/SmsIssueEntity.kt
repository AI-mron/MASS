package com.starvoniq.mpesamonitor.data
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sms_issues")
data class SmsIssueEntity(
 @PrimaryKey(autoGenerate = true) val id: Long = 0,
 val originatingAddress: String,
 val originalSms: String,
 val reason: String,
 val receivedAtMillis: Long
)
