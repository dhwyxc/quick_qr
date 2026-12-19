package com.example.ui.popup

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BankAccountEntity
import com.example.data.BankCatalog
import com.example.data.BankInfo
import com.example.data.QrDisplayMode
import com.example.data.QrHistoryEntity
import com.example.data.QrNhanhRepository
import com.example.data.VietQrNetworkClient
import com.example.qr.ClipboardAmountParser
import com.example.qr.QrBitmapRenderer
import com.example.qr.VietQrPayloadBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface PopupStage {
    data object Loading : PopupStage
    data object NoAccounts : PopupStage
    data object AmountEntry : PopupStage
    data class QrDisplay(
        val bankBin: String,
        val bankShortName: String,
        val bankLogoUrl: String,
        val accountNumber: String,
        val accountHolder: String,
        val amountVnd: Long,
        val transferNote: String,
        val payload: String,
        val quickLinkUrl: String,
        val qrBitmap: Bitmap,
        val canEditAmount: Boolean
    ) : PopupStage
}

data class QuickQrPopupUiState(
    val stage: PopupStage = PopupStage.Loading,
    val accounts: List<BankAccountEntity> = emptyList(),
    val allBanks: List<BankInfo> = BankCatalog.banks,
    val selectedAccount: BankAccountEntity? = null,
    val amountDigits: String = "",
    val transferNote: String = "",
    val clipboardSuggestionVnd: Long? = null,
    val autoMaxBrightness: Boolean = true,
    val brightnessBoostOverride: Boolean? = null,
    val clipboardSuggestionsEnabled: Boolean = true,
    val qrDisplayMode: QrDisplayMode = QrDisplayMode.OFFLINE_WITH_LOGO,
    val isAccountPickerExpanded: Boolean = false,
    val isNoteEditorVisible: Boolean = false,
    val isExporting: Boolean = false,
    val statusMessage: String? = null
) {
    val parsedAmountVnd: Long
        get() = amountDigits.toLongOrNull() ?: 0L

    val shouldBoostBrightness: Boolean
        get() = stage is PopupStage.QrDisplay && (brightnessBoostOverride ?: autoMaxBrightness)
}

data class DirectQrPreviewRequest(
    val bankBin: String,
    val bankShortName: String,
    val bankLogoUrl: String,
    val accountNumber: String,
    val accountHolder: String,
    val amountVnd: Long,
    val transferNote: String,
    val payload: String
)

class QuickQrPopupViewModel(
    private val repository: QrNhanhRepository,
    private val directPreview: DirectQrPreviewRequest? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuickQrPopupUiState())
    val uiState: StateFlow<QuickQrPopupUiState> = _uiState.asStateFlow()

    private var defaultNoteApplied = false
    private var lastCheckedClipboardText: String? = null

    init {
        if (directPreview != null) {
            openDirectPreview(directPreview)
        }
        observeLocalData()
    }

    private fun openDirectPreview(request: DirectQrPreviewRequest) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.Default) {
                QrBitmapRenderer.generateQrBitmap(request.payload, sizePx = 720)
            }
            val resolvedLogo = BankCatalog.resolveLogoUrl(request.bankBin, request.bankLogoUrl)
            val quickLink = if (request.bankBin.length == 6) {
                VietQrNetworkClient.buildQuickLinkUrl(
                    bankBin = request.bankBin,
                    accountNumber = request.accountNumber,
                    amountVnd = request.amountVnd,
                    transferNote = request.transferNote,
                    accountHolder = request.accountHolder
                )
            } else {
                ""
            }
            _uiState.update { state ->
                state.copy(
                    stage = PopupStage.QrDisplay(
                        bankBin = request.bankBin,
                        bankShortName = request.bankShortName,
                        bankLogoUrl = resolvedLogo,
                        accountNumber = request.accountNumber,
                        accountHolder = request.accountHolder,
                        amountVnd = request.amountVnd,
                        transferNote = request.transferNote,
                        payload = request.payload,
                        quickLinkUrl = quickLink,
                        qrBitmap = bitmap,
                        canEditAmount = false
                    )
                )
            }
        }
    }

    private fun observeLocalData() {
        viewModelScope.launch {
            combine(
                repository.accounts,
                repository.userPreferences,
                repository.allBanks
            ) { accounts, prefs, banks ->
                Triple(accounts, prefs, banks)
            }.collect { (accounts, prefs, banks) ->
                _uiState.update { current ->
                    val resolvedAccount = when {
                        current.selectedAccount != null ->
                            accounts.firstOrNull { it.id == current.selectedAccount.id }
                                ?: accounts.firstOrNull { it.isDefault }
                                ?: accounts.firstOrNull()
                        else ->
                            accounts.firstOrNull { it.isDefault } ?: accounts.firstOrNull()
                    }

                    val nextNote = if (!defaultNoteApplied && current.transferNote.isEmpty() && prefs.defaultTransferNote.isNotBlank()) {
                        defaultNoteApplied = true
                        prefs.defaultTransferNote
                    } else {
                        current.transferNote
                    }

                    val nextStage = when {
                        current.stage is PopupStage.QrDisplay -> {
                            val qr = current.stage
                            val refreshedLogo = BankCatalog.resolveLogoUrl(qr.bankBin, qr.bankLogoUrl, banks)
                            if (refreshedLogo != qr.bankLogoUrl) qr.copy(bankLogoUrl = refreshedLogo) else qr
                        }
                        accounts.isEmpty() -> PopupStage.NoAccounts
                        else -> PopupStage.AmountEntry
                    }

                    current.copy(
                        stage = nextStage,
                        accounts = accounts,
                        allBanks = banks,
                        selectedAccount = resolvedAccount,
                        transferNote = nextNote,
                        autoMaxBrightness = prefs.autoMaxBrightness,
                        clipboardSuggestionsEnabled = prefs.clipboardSuggestionsEnabled,
                        qrDisplayMode = prefs.qrDisplayMode,
                        clipboardSuggestionVnd = if (prefs.clipboardSuggestionsEnabled) {
                            current.clipboardSuggestionVnd
                        } else {
                            null
                        }
                    )
                }
            }
        }
    }

    fun inspectClipboardText(rawText: String?) {
        val state = _uiState.value
        if (!state.clipboardSuggestionsEnabled || state.stage !is PopupStage.AmountEntry) return
        if (rawText.isNullOrBlank() || rawText == lastCheckedClipboardText) return
        lastCheckedClipboardText = rawText
        val parsed = ClipboardAmountParser.parseAmountVnd(rawText)
        if (parsed != null && parsed != state.parsedAmountVnd) {
            _uiState.update { it.copy(clipboardSuggestionVnd = parsed) }
        }
    }

    fun applyClipboardSuggestion() {
        val suggested = _uiState.value.clipboardSuggestionVnd ?: return
        _uiState.update {
            it.copy(
                amountDigits = suggested.toString().take(MAX_DIGITS),
                clipboardSuggestionVnd = null
            )
        }
    }

    fun dismissClipboardSuggestion() {
        _uiState.update { it.copy(clipboardSuggestionVnd = null) }
    }

    fun toggleAccountPicker() {
        _uiState.update { it.copy(isAccountPickerExpanded = !it.isAccountPickerExpanded) }
    }

    fun selectAccount(account: BankAccountEntity) {
        _uiState.update {
            it.copy(
                selectedAccount = account,
                isAccountPickerExpanded = false
            )
        }
    }

    fun appendKeypadInput(token: String) {
        _uiState.update { state ->
            val current = state.amountDigits
            val candidate = when {
                current.isEmpty() && (token == "0" || token == "000") -> ""
                else -> (current + token).take(MAX_DIGITS)
            }
            state.copy(amountDigits = candidate)
        }
    }

    fun backspaceAmount() {
        _uiState.update { state ->
            state.copy(amountDigits = state.amountDigits.dropLast(1))
        }
    }

    fun clearAmount() {
        _uiState.update { it.copy(amountDigits = "") }
    }

    fun setQuickPresetAmount(amountVnd: Long) {
        _uiState.update {
            it.copy(
                amountDigits = amountVnd.toString().take(MAX_DIGITS),
                clipboardSuggestionVnd = null
            )
        }
    }

    fun toggleNoteEditor() {
        _uiState.update { it.copy(isNoteEditorVisible = !it.isNoteEditorVisible) }
    }

    fun updateTransferNote(note: String) {
        _uiState.update { it.copy(transferNote = note.take(50)) }
    }

    fun toggleLiveBrightnessBoost() {
        _uiState.update { state ->
            val currentBoost = state.brightnessBoostOverride ?: state.autoMaxBrightness
            state.copy(brightnessBoostOverride = !currentBoost)
        }
    }

    fun generateQrCode() {
        val state = _uiState.value
        val account = state.selectedAccount ?: return
        val amount = state.parsedAmountVnd
        val cleanNote = state.transferNote.trim()
        val resolvedLogo = BankCatalog.resolveLogoUrl(account.bankBin, account.bankLogoUrl, state.allBanks)

        viewModelScope.launch {
            val payload = VietQrPayloadBuilder.buildPayload(
                bankBin = account.bankBin,
                accountNumber = account.accountNumber,
                amountVnd = amount,
                transferNote = cleanNote
            )
            val qrBitmap = withContext(Dispatchers.Default) {
                QrBitmapRenderer.generateQrBitmap(payload, sizePx = 720)
            }
            val displayNote = VietQrPayloadBuilder.sanitizeVietnameseNote(cleanNote)
            val quickLinkUrl = VietQrNetworkClient.buildQuickLinkUrl(
                bankBin = account.bankBin,
                accountNumber = account.accountNumber,
                amountVnd = amount,
                transferNote = displayNote,
                accountHolder = account.accountHolder
            )

            repository.recordQrGeneration(
                QrHistoryEntity(
                    bankBin = account.bankBin,
                    bankShortName = account.bankShortName,
                    accountNumber = account.accountNumber,
                    accountHolder = account.accountHolder,
                    amountVnd = amount,
                    transferNote = displayNote,
                    qrPayload = payload,
                    accentHex = account.accentHex,
                    bankLogoUrl = resolvedLogo
                )
            )

            _uiState.update {
                it.copy(
                    stage = PopupStage.QrDisplay(
                        bankBin = account.bankBin,
                        bankShortName = account.bankShortName,
                        bankLogoUrl = resolvedLogo,
                        accountNumber = account.accountNumber,
                        accountHolder = account.accountHolder,
                        amountVnd = amount,
                        transferNote = displayNote,
                        payload = payload,
                        quickLinkUrl = quickLinkUrl,
                        qrBitmap = qrBitmap,
                        canEditAmount = true
                    ),
                    brightnessBoostOverride = null
                )
            }
        }
    }

    fun backToAmountEntry() {
        _uiState.update { state ->
            if (state.accounts.isNotEmpty()) {
                state.copy(
                    stage = PopupStage.AmountEntry,
                    brightnessBoostOverride = null
                )
            } else {
                state
            }
        }
    }

    suspend fun renderShareableCardBitmap(): Bitmap? {
        val state = _uiState.value
        val qrStage = state.stage as? PopupStage.QrDisplay ?: return null
        _uiState.update { it.copy(isExporting = true) }
        return try {
            withContext(Dispatchers.Default) {
                // If user selected VietQR.io Template mode, try exporting the exact template PNG first
                if (state.qrDisplayMode == QrDisplayMode.VIETQR_TEMPLATE && qrStage.quickLinkUrl.isNotBlank()) {
                    VietQrNetworkClient.downloadBitmap(qrStage.quickLinkUrl)?.let { return@withContext it }
                }

                // Offline card with real official bank logo embedded
                val logoBitmap = if (qrStage.bankLogoUrl.isNotBlank()) {
                    VietQrNetworkClient.downloadBitmap(qrStage.bankLogoUrl)
                } else {
                    null
                }
                QrBitmapRenderer.renderShareableQrCardBitmap(
                    bankShortName = qrStage.bankShortName,
                    accountNumber = qrStage.accountNumber,
                    accountHolder = qrStage.accountHolder,
                    amountVnd = qrStage.amountVnd,
                    transferNote = qrStage.transferNote,
                    qrPayload = qrStage.payload,
                    bankLogoBitmap = logoBitmap
                )
            }
        } finally {
            _uiState.update { it.copy(isExporting = false) }
        }
    }

    fun showStatusMessage(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    companion object {
        private const val MAX_DIGITS = 9

        fun factory(
            repository: QrNhanhRepository,
            directPreview: DirectQrPreviewRequest? = null
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return QuickQrPopupViewModel(repository, directPreview) as T
            }
        }
    }
}
