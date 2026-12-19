package com.example.qr

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.QuickQrPopupActivity
import com.example.R
import com.example.service.VietQrTileService

enum class QuickTileRequestOutcome {
    ADDED,
    ALREADY_ADDED,
    DISMISSED,
    SHOW_MANUAL_GUIDE
}

object QuickShortcutsHelper {
    const val ACTION_QUICK_QR_POPUP = "com.example.ACTION_QUICK_QR_POPUP"

    fun createPopupIntent(context: Context): Intent {
        return Intent(context, QuickQrPopupActivity::class.java).apply {
            action = ACTION_QUICK_QR_POPUP
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
    }

    fun requestPinHomeShortcut(context: Context): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            return false
        }
        val shortcut = ShortcutInfoCompat.Builder(context, "pinned_vietqr_popup")
            .setShortLabel(context.getString(R.string.shortcut_short_label))
            .setLongLabel(context.getString(R.string.shortcut_long_label))
            .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher_round))
            .setIntent(createPopupIntent(context))
            .build()
        return ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
    }

    fun requestAddQuickSettingsTile(
        context: Context,
        onOutcome: (QuickTileRequestOutcome) -> Unit
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            onOutcome(QuickTileRequestOutcome.SHOW_MANUAL_GUIDE)
            return
        }
        val statusBarManager = context.getSystemService(StatusBarManager::class.java)
        if (statusBarManager == null) {
            onOutcome(QuickTileRequestOutcome.SHOW_MANUAL_GUIDE)
            return
        }
        val component = ComponentName(context, VietQrTileService::class.java)
        val icon = Icon.createWithResource(context, R.drawable.ic_qs_vietqr)
        statusBarManager.requestAddTileService(
            component,
            context.getString(R.string.qs_tile_label),
            icon,
            ContextCompat.getMainExecutor(context)
        ) { resultCode ->
            when (resultCode) {
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                    onOutcome(QuickTileRequestOutcome.ADDED)
                StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                    onOutcome(QuickTileRequestOutcome.ALREADY_ADDED)
                else ->
                    onOutcome(QuickTileRequestOutcome.DISMISSED)
            }
        }
    }
}
