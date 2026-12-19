package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bank_accounts")
data class BankAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val bankBin: String,
    val bankShortName: String,
    val bankFullName: String,
    val accountNumber: String,
    val accountHolder: String = "",
    val alias: String = "",
    val accentHex: Long = 0xFF334155L,
    val bankLogoUrl: String = "",
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "qr_history")
data class QrHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val bankBin: String,
    val bankShortName: String,
    val accountNumber: String,
    val accountHolder: String = "",
    val amountVnd: Long = 0L,
    val transferNote: String = "",
    val qrPayload: String,
    val accentHex: Long = 0xFF334155L,
    val bankLogoUrl: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_banks")
data class CachedBankEntity(
    @PrimaryKey val bin: String,
    val code: String,
    val shortName: String,
    val fullName: String,
    val logoUrl: String,
    val transferSupported: Int = 1,
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toBankInfo(): BankInfo = BankInfo(
        bin = bin,
        shortName = shortName,
        code = code,
        fullName = fullName,
        logoUrl = logoUrl,
        accentHex = 0xFF334155L
    )
}
