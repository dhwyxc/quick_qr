package com.example

import android.app.Application
import com.example.data.QrNhanhDatabase
import com.example.data.QrNhanhRepository
import com.example.data.UserPreferencesRepository

class QrNhanhApplication : Application() {
    val database: QrNhanhDatabase by lazy {
        QrNhanhDatabase.getInstance(this)
    }

    val repository: QrNhanhRepository by lazy {
        QrNhanhRepository(
            bankAccountDao = database.bankAccountDao(),
            qrHistoryDao = database.qrHistoryDao(),
            cachedBankDao = database.cachedBankDao(),
            preferencesRepository = UserPreferencesRepository(this)
        )
    }
}
