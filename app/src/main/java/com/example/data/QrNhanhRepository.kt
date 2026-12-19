package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class QrNhanhRepository(
    private val bankAccountDao: BankAccountDao,
    private val qrHistoryDao: QrHistoryDao,
    private val cachedBankDao: CachedBankDao,
    private val preferencesRepository: UserPreferencesRepository
) {
    val accounts: Flow<List<BankAccountEntity>> = bankAccountDao.observeAllAccounts()
    val defaultAccount: Flow<BankAccountEntity?> = bankAccountDao.observeDefaultAccount()
    val history: Flow<List<QrHistoryEntity>> = qrHistoryDao.observeAllHistory()
    val recentHistory: Flow<List<QrHistoryEntity>> = qrHistoryDao.observeRecentHistory(limit = 5)
    val userPreferences: Flow<UserPreferences> = preferencesRepository.preferencesFlow

    /**
     * Merges remotely synced VietQR.io banks (cached in Room) with the bundled offline BankCatalog
     * so popular banks + MoMo are always available immediately even without internet.
     */
    val allBanks: Flow<List<BankInfo>> = cachedBankDao.observeAllBanks().map { cached ->
        val syncedByBin = cached.associateBy { it.bin }
        val merged = LinkedHashMap<String, BankInfo>()

        // Preserve popular banks + MoMo order at the top, enriched with latest synced logo/metadata
        for (bundled in BankCatalog.banks) {
            val remote = syncedByBin[bundled.bin]
            merged[bundled.bin] = if (remote != null) {
                remote.toBankInfo()
            } else {
                bundled
            }
        }
        // Append any additional banks/e-wallets discovered from api.vietqr.io
        for (remote in cached) {
            if (!merged.containsKey(remote.bin)) {
                merged[remote.bin] = remote.toBankInfo()
            }
        }
        merged.values.toList()
    }

    suspend fun syncBanksIfNeeded(force: Boolean = false): Boolean {
        val lastUpdated = cachedBankDao.getLastUpdatedAt() ?: 0L
        val ageMillis = System.currentTimeMillis() - lastUpdated
        if (!force && lastUpdated > 0L && ageMillis < BANK_CACHE_TTL_MS) {
            return true
        }
        val fetched = VietQrNetworkClient.fetchBanks() ?: return false
        if (fetched.isNotEmpty()) {
            cachedBankDao.upsertAll(fetched)
            return true
        }
        return false
    }

    suspend fun saveAccount(account: BankAccountEntity): Long =
        bankAccountDao.saveAccountWithDefaultLogic(account)

    suspend fun setDefaultAccount(accountId: Long) =
        bankAccountDao.setDefaultAccount(accountId)

    suspend fun deleteAccount(accountId: Long) =
        bankAccountDao.deleteAccountAndEnsureDefault(accountId)

    suspend fun recordQrGeneration(record: QrHistoryEntity): Long =
        qrHistoryDao.insertHistory(record)

    suspend fun deleteHistoryItem(id: Long) = qrHistoryDao.deleteById(id)

    suspend fun clearHistory() = qrHistoryDao.clearAll()

    suspend fun setAutoMaxBrightness(enabled: Boolean) =
        preferencesRepository.setAutoMaxBrightness(enabled)

    suspend fun setClipboardSuggestionsEnabled(enabled: Boolean) =
        preferencesRepository.setClipboardSuggestionsEnabled(enabled)

    suspend fun setDefaultTransferNote(note: String) =
        preferencesRepository.setDefaultTransferNote(note)

    suspend fun setQrDisplayMode(mode: QrDisplayMode) =
        preferencesRepository.setQrDisplayMode(mode)

    companion object {
        private const val BANK_CACHE_TTL_MS = 24L * 60L * 60L * 1000L
    }
}
