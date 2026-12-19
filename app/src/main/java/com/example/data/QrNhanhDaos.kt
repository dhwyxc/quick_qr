package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BankAccountDao {
    @Query("SELECT * FROM bank_accounts ORDER BY isDefault DESC, createdAt DESC")
    fun observeAllAccounts(): Flow<List<BankAccountEntity>>

    @Query("SELECT * FROM bank_accounts WHERE isDefault = 1 LIMIT 1")
    fun observeDefaultAccount(): Flow<BankAccountEntity?>

    @Query("SELECT * FROM bank_accounts ORDER BY isDefault DESC, createdAt DESC LIMIT 1")
    suspend fun getPrimaryAccountOnce(): BankAccountEntity?

    @Query("SELECT COUNT(*) FROM bank_accounts")
    suspend fun countAccounts(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: BankAccountEntity): Long

    @Update
    suspend fun updateAccount(account: BankAccountEntity)

    @Query("UPDATE bank_accounts SET isDefault = 0")
    suspend fun clearDefaultFlags()

    @Query("UPDATE bank_accounts SET isDefault = 1 WHERE id = :accountId")
    suspend fun markAsDefault(accountId: Long)

    @Query("DELETE FROM bank_accounts WHERE id = :accountId")
    suspend fun deleteAccountById(accountId: Long)

    @Transaction
    suspend fun setDefaultAccount(accountId: Long) {
        clearDefaultFlags()
        markAsDefault(accountId)
    }

    @Transaction
    suspend fun saveAccountWithDefaultLogic(account: BankAccountEntity): Long {
        val existingCount = countAccounts()
        val shouldBeDefault = account.isDefault || existingCount == 0
        if (shouldBeDefault) {
            clearDefaultFlags()
        }
        val toSave = account.copy(isDefault = shouldBeDefault)
        return if (toSave.id == 0L) {
            insertAccount(toSave)
        } else {
            updateAccount(toSave)
            toSave.id
        }
    }

    @Transaction
    suspend fun deleteAccountAndEnsureDefault(accountId: Long) {
        deleteAccountById(accountId)
        val fallback = getPrimaryAccountOnce()
        if (fallback != null && !fallback.isDefault) {
            markAsDefault(fallback.id)
        }
    }
}

@Dao
interface QrHistoryDao {
    @Query("SELECT * FROM qr_history ORDER BY createdAt DESC")
    fun observeAllHistory(): Flow<List<QrHistoryEntity>>

    @Query("SELECT * FROM qr_history ORDER BY createdAt DESC LIMIT :limit")
    fun observeRecentHistory(limit: Int): Flow<List<QrHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(record: QrHistoryEntity): Long

    @Query("DELETE FROM qr_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM qr_history")
    suspend fun clearAll()
}

@Dao
interface CachedBankDao {
    @Query("SELECT * FROM cached_banks ORDER BY shortName COLLATE NOCASE ASC")
    fun observeAllBanks(): Flow<List<CachedBankEntity>>

    @Query("SELECT MAX(updatedAt) FROM cached_banks")
    suspend fun getLastUpdatedAt(): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(banks: List<CachedBankEntity>)
}
