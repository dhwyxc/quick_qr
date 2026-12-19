package com.example

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.qr.QrShareAndSaveHelper
import com.example.ui.components.ProvideTiltLightSensor
import com.example.ui.popup.DirectQrPreviewRequest
import com.example.ui.popup.PopupStage
import com.example.ui.popup.QuickQrPopupOverlay
import com.example.ui.popup.QuickQrPopupViewModel
import com.example.ui.theme.QrNhanhTheme
import java.util.function.Consumer
import kotlinx.coroutines.launch

/**
 * Compact floating Liquid Glass popup Activity launched from Android Quick Settings Tile,
 * Home Screen Pinned Shortcut, or inside the main app.
 * Keeps the surrounding screen 100% sharp (no FLAG_BLUR_BEHIND or full-screen dim) while
 * applying localized crystal window blur (API 31+) and AGSL SDF bezel optics strictly inside
 * the 30dp rounded popup window bounds.
 */
class QuickQrPopupActivity : ComponentActivity() {

    private val viewModel: QuickQrPopupViewModel by viewModels {
        val app = application as QrNhanhApplication
        QuickQrPopupViewModel.factory(
            repository = app.repository,
            directPreview = extractDirectPreviewRequest(intent)
        )
    }

    private var isWindowBlurActive by mutableStateOf(false)
    private var blurEnabledListener: Consumer<Boolean>? = null
    private var desiredBlurRadiusPx: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setFinishOnTouchOutside(true)
        configureBoundedLiquidGlassWindow()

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
                ProvideTiltLightSensor {
                    QuickQrPopupOverlay(
                        uiState = uiState,
                        isLiveBlurActive = isWindowBlurActive,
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
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        // Re-apply localized window background blur once DecorView is attached to ViewRootImpl
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val enabled = windowManager.isCrossWindowBlurEnabled
                isWindowBlurActive = enabled
                window.setBackgroundBlurRadius(if (enabled) desiredBlurRadiusPx else 0)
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            blurEnabledListener?.let { listener ->
                runCatching { windowManager.removeCrossWindowBlurEnabledListener(listener) }
            }
            blurEnabledListener = null
        }
        applyWindowBrightness(false)
        super.onDestroy()
    }

    private fun configureBoundedLiquidGlassWindow() {
        val density = resources.displayMetrics.density
        val screenWidthPx = resources.displayMetrics.widthPixels
        val marginPx = (24f * density).toInt()
        val maxPopupWidthPx = (448f * density).toInt()
        val targetWidthPx = (screenWidthPx - marginPx).coerceAtMost(maxPopupWidthPx).coerceAtLeast(280)
        desiredBlurRadiusPx = (30f * density).toInt().coerceIn(64, 108)

        // Keep everything outside the 30dp popup frame 100% sharp (no dim, no full-screen blur)
        window.clearFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)

        // Neutral near-transparent rounded drawable provides exact 30dp blur outline without milky haze
        val roundedGlassDrawable = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            cornerRadius = 30f * density
            setColor(android.graphics.Color.argb(10, 11, 15, 23))
        }
        window.setBackgroundDrawable(roundedGlassDrawable)
        window.decorView.clipToOutline = true
        window.setLayout(targetWidthPx, WindowManager.LayoutParams.WRAP_CONTENT)
        window.setGravity(Gravity.CENTER)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        val params = window.attributes
        params.dimAmount = 0f
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            params.blurBehindRadius = 0
        }
        window.attributes = params

        // On Android 12+, setBackgroundBlurRadius blurs strictly inside the 30dp rounded window bounds
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val enabled = windowManager.isCrossWindowBlurEnabled
                isWindowBlurActive = enabled
                window.setBackgroundBlurRadius(if (enabled) desiredBlurRadiusPx else 0)

                val listener = Consumer<Boolean> { isEnabled ->
                    isWindowBlurActive = isEnabled
                    window.setBackgroundBlurRadius(if (isEnabled) desiredBlurRadiusPx else 0)
                }
                blurEnabledListener = listener
                windowManager.addCrossWindowBlurEnabledListener(listener)
            }.onFailure {
                isWindowBlurActive = false
            }
        } else {
            isWindowBlurActive = false
        }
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
