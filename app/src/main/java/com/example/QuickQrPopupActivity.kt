package com.example

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.qr.QrShareAndSaveHelper
import com.example.ui.popup.DirectQrPreviewRequest
import com.example.ui.popup.PopupStage
import com.example.ui.popup.QuickQrPopupOverlay
import com.example.ui.popup.QuickQrPopupViewModel
import com.example.ui.theme.QrNhanhTheme
import kotlinx.coroutines.launch

/**
 * Lightweight translucent popup Activity launched from Android Quick Settings Tile,
 * Home Screen Pinned Shortcut, or inside the main app to enter an amount and display
 * a scannable VietQR code immediately over the current screen.
 */
class QuickQrPopupActivity : ComponentActivity() {

    private val viewModel: QuickQrPopupViewModel by viewModels {
        val app = application as QrNhanhApplication
        QuickQrPopupViewModel.factory(
            repository = app.repository,
            directPreview = extractDirectPreviewRequest(intent)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val scope = rememberCoroutineScope()

            LaunchedEffect(uiState.shouldBoostBrightness) {
                applyWindowBrightness(uiState.shouldBoostBrightness)
            }

            BackHandler {
                val stage = uiState.stage
                if (stage is PopupStage.QrDisplay && stage.canEditAmount) {
                    viewModel.backToAmountEntry()
                } else {
                    finish()
                }
            }

            QrNhanhTheme {
                QuickQrPopupOverlay(
                    uiState = uiState,
                    onDismiss = { finish() },
                    onOpenSetup = {
                        val mainIntent = Intent(this, MainActivity::class.java).apply {
                            putExtra(MainActivity.EXTRA_OPEN_ADD_ACCOUNT, true)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        }
                        startActivity(mainIntent)
                        finish()
                    },
                    onToggleAccountPicker = viewModel::toggleAccountPicker,
                    onSelectAccount = viewModel::selectAccount,
                    onApplyClipboard = viewModel::applyClipboardSuggestion,
                    onDismissClipboard = viewModel::dismissClipboardSuggestion,
                    onKeypadTap = viewModel::appendKeypadInput,
                    onBackspace = viewModel::backspaceAmount,
                    onClearAmount = viewModel::clearAmount,
                    onQuickAmountTap = viewModel::setQuickPresetAmount,
                    onToggleNoteEditor = viewModel::toggleNoteEditor,
                    onNoteChange = viewModel::updateTransferNote,
                    onGenerateQr = viewModel::generateQrCode,
                    onEditAmount = viewModel::backToAmountEntry,
                    onToggleBrightness = viewModel::toggleLiveBrightnessBoost,
                    onShareQr = {
                        val stage = uiState.stage as? PopupStage.QrDisplay ?: return@QuickQrPopupOverlay
                        scope.launch {
                            val cardBitmap = viewModel.renderShareableCardBitmap() ?: return@launch
                            val shared = QrShareAndSaveHelper.shareQrCard(
                                context = this@QuickQrPopupActivity,
                                cardBitmap = cardBitmap,
                                bankShortName = stage.bankShortName,
                                amountVnd = stage.amountVnd
                            )
                            if (!shared) {
                                viewModel.showStatusMessage(getString(R.string.msg_share_failed))
                            }
                        }
                    },
                    onSaveQr = {
                        val stage = uiState.stage as? PopupStage.QrDisplay ?: return@QuickQrPopupOverlay
                        scope.launch {
                            val cardBitmap = viewModel.renderShareableCardBitmap() ?: return@launch
                            val saved = QrShareAndSaveHelper.saveQrCardToGallery(
                                context = this@QuickQrPopupActivity,
                                cardBitmap = cardBitmap,
                                bankShortName = stage.bankShortName
                            )
                            viewModel.showStatusMessage(
                                if (saved) getString(R.string.msg_saved_to_gallery)
                                else getString(R.string.msg_save_failed)
                            )
                        }
                    },
                    onClearStatusMessage = viewModel::clearStatusMessage
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            readClipboardSuggestion()
        }
    }

    override fun onDestroy() {
        applyWindowBrightness(false)
        super.onDestroy()
    }

    private fun readClipboardSuggestion() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val clip = clipboard.primaryClip ?: return
        if (clip.itemCount > 0) {
            val text = clip.getItemAt(0)?.coerceToText(this)?.toString()
            viewModel.inspectClipboardText(text)
        }
    }

    private fun applyWindowBrightness(boostToMax: Boolean) {
        val params = window.attributes
        val target = if (boostToMax) {
            WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
        } else {
            WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
        if (params.screenBrightness != target) {
            params.screenBrightness = target
            window.attributes = params
        }
    }

    companion object {
        const val EXTRA_PREVIEW_PAYLOAD = "extra_preview_payload"
        const val EXTRA_PREVIEW_BIN = "extra_preview_bin"
        const val EXTRA_PREVIEW_BANK = "extra_preview_bank"
        const val EXTRA_PREVIEW_LOGO = "extra_preview_logo"
        const val EXTRA_PREVIEW_ACCOUNT = "extra_preview_account"
        const val EXTRA_PREVIEW_HOLDER = "extra_preview_holder"
        const val EXTRA_PREVIEW_AMOUNT = "extra_preview_amount"
        const val EXTRA_PREVIEW_NOTE = "extra_preview_note"

        fun createDirectPreviewIntent(
            context: Context,
            bankBin: String,
            bankShortName: String,
            bankLogoUrl: String,
            accountNumber: String,
            accountHolder: String,
            amountVnd: Long,
            transferNote: String,
            payload: String
        ): Intent {
            return Intent(context, QuickQrPopupActivity::class.java).apply {
                putExtra(EXTRA_PREVIEW_PAYLOAD, payload)
                putExtra(EXTRA_PREVIEW_BIN, bankBin)
                putExtra(EXTRA_PREVIEW_BANK, bankShortName)
                putExtra(EXTRA_PREVIEW_LOGO, bankLogoUrl)
                putExtra(EXTRA_PREVIEW_ACCOUNT, accountNumber)
                putExtra(EXTRA_PREVIEW_HOLDER, accountHolder)
                putExtra(EXTRA_PREVIEW_AMOUNT, amountVnd)
                putExtra(EXTRA_PREVIEW_NOTE, transferNote)
            }
        }

        private fun extractDirectPreviewRequest(intent: Intent?): DirectQrPreviewRequest? {
            val payload = intent?.getStringExtra(EXTRA_PREVIEW_PAYLOAD) ?: return null
            val bank = intent.getStringExtra(EXTRA_PREVIEW_BANK) ?: return null
            val account = intent.getStringExtra(EXTRA_PREVIEW_ACCOUNT) ?: return null
            return DirectQrPreviewRequest(
                bankBin = intent.getStringExtra(EXTRA_PREVIEW_BIN).orEmpty(),
                bankShortName = bank,
                bankLogoUrl = intent.getStringExtra(EXTRA_PREVIEW_LOGO).orEmpty(),
                accountNumber = account,
                accountHolder = intent.getStringExtra(EXTRA_PREVIEW_HOLDER).orEmpty(),
                amountVnd = intent.getLongExtra(EXTRA_PREVIEW_AMOUNT, 0L),
                transferNote = intent.getStringExtra(EXTRA_PREVIEW_NOTE).orEmpty(),
                payload = payload
            )
        }
    }
}
