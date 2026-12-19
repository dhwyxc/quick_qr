package com.example.ui.main

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BankAccountEntity
import com.example.data.BankCatalog
import com.example.data.BankInfo
import com.example.data.QrHistoryEntity
import com.example.qr.QrBitmapRenderer
import com.example.qr.VietQrPayloadBuilder
import com.example.qr.VndFormatter
import com.example.ui.components.BankLogoBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassIconBadge
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassVariant
import com.example.ui.theme.LiquidGlassTheme
import com.example.ui.theme.QrCanvasPureWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(
    uiState: MainUiState,
    onLaunchPopup: () -> Unit,
    onAddFirstAccount: () -> Unit,
    onRequestAddQsTile: () -> Unit,
    onRequestPinShortcut: () -> Unit,
    onOpenStaticQr: (BankAccountEntity, String) -> Unit,
    onOpenHistoryQr: (QrHistoryEntity) -> Unit,
    onSeeAllHistory: () -> Unit,
    showQsGuideDialog: Boolean,
    onShowQsGuideDialogChange: (Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Minimal Executive Liquid Glass Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.home_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LiquidGlassPill(
                    onClick = { onShowQsGuideDialogChange(true) },
                    isCircle = true,
                    modifier = Modifier.testTag("home_qs_help_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.HelpOutline,
                        contentDescription = stringResource(R.string.qs_guide_dialog_title),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Default Account Dark Graphite Liquid Glass Card or Frosted Empty State
        item {
            val defaultAccount = uiState.defaultAccount
            if (defaultAccount == null) {
                EmptyAccountHeroCard(onAddFirstAccount = onAddFirstAccount)
            } else {
                DefaultAccountHeroCard(
                    account = defaultAccount,
                    allBanks = uiState.allBanks,
                    onLaunchPopup = onLaunchPopup,
                    onOpenStaticQr = onOpenStaticQr
                )
            }
        }

        // Control Center & Home Screen Shortcut Setup Glass Card
        item {
            ControlCenterShortcutsCard(
                onRequestAddQsTile = onRequestAddQsTile,
                onRequestPinShortcut = onRequestPinShortcut,
                onOpenGuide = { onShowQsGuideDialogChange(true) }
            )
        }

        // Recent QR History Section
        if (uiState.recentHistory.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.home_recent_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(
                        onClick = onSeeAllHistory,
                        modifier = Modifier.testTag("home_see_all_history")
                    ) {
                        Text(
                            text = stringResource(R.string.home_see_all),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            items(uiState.recentHistory, key = { it.id }) { item ->
                RecentHistoryRowCard(
                    record = item,
                    allBanks = uiState.allBanks,
                    onClick = { onOpenHistoryQr(item) }
                )
            }
        }
    }

    if (showQsGuideDialog) {
        AlertDialog(
            onDismissRequest = { onShowQsGuideDialogChange(false) },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.qs_guide_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.qs_guide_step_1),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.qs_guide_step_2),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.qs_guide_step_3),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = { onShowQsGuideDialogChange(false) }) {
                    Text("Đã hiểu")
                }
            }
        )
    }
}

@Composable
private fun EmptyAccountHeroCard(onAddFirstAccount: () -> Unit) {
    LiquidGlassCard(
        cornerRadius = 26.dp,
        variant = LiquidGlassVariant.Elevated,
        shadowElevation = 10.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp)
        ) {
            LiquidGlassIconBadge(
                size = 54.dp,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.QrCode2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.home_empty_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.home_empty_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onAddFirstAccount,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("home_add_first_account_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.home_add_first_account))
            }
        }
    }
}

@Composable
private fun DefaultAccountHeroCard(
    account: BankAccountEntity,
    allBanks: List<BankInfo>,
    onLaunchPopup: () -> Unit,
    onOpenStaticQr: (BankAccountEntity, String) -> Unit
) {
    var staticPayload by remember(account.bankBin, account.accountNumber) { mutableStateOf("") }
    var staticQrBitmap by remember(account.bankBin, account.accountNumber) { mutableStateOf<Bitmap?>(null) }
    val resolvedLogo = BankCatalog.resolveLogoUrl(account.bankBin, account.bankLogoUrl, allBanks)

    LaunchedEffect(account.bankBin, account.accountNumber) {
        val result = withContext(Dispatchers.Default) {
            val payload = VietQrPayloadBuilder.buildPayload(
                bankBin = account.bankBin,
                accountNumber = account.accountNumber,
                amountVnd = 0L
            )
            payload to QrBitmapRenderer.generateQrBitmap(payload, sizePx = 360)
        }
        staticPayload = result.first
        staticQrBitmap = result.second
    }

    // Sculpted Smoked-Graphite Liquid Glass Card with AGSL SDF rim + tilt reflection
    LiquidGlassCard(
        cornerRadius = 28.dp,
        variant = LiquidGlassVariant.HeroGraphite,
        shadowElevation = 14.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BankLogoBadge(
                            bankBin = account.bankBin,
                            bankShortName = account.bankShortName,
                            logoUrl = resolvedLogo,
                            width = 62.dp,
                            height = 34.dp,
                            cornerRadius = 9.dp
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                        ) {
                            Text(
                                text = stringResource(R.string.accounts_default_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = account.alias.ifBlank { account.bankShortName },
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = VndFormatter.maskAccountForDisplay(account.accountNumber),
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = Color.White.copy(alpha = 0.92f)
                    )
                    if (account.accountHolder.isNotBlank()) {
                        Text(
                            text = account.accountHolder.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.padding(top = 2.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Mini Scannable Static QR Preview (strictly pure white canvas)
                Surface(
                    onClick = {
                        if (staticPayload.isNotEmpty()) {
                            onOpenStaticQr(account, staticPayload)
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = QrCanvasPureWhite,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .size(94.dp)
                        .testTag("home_static_qr_thumbnail")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = staticQrBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = stringResource(R.string.home_static_qr_hint),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.QrCode2,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onLaunchPopup,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("home_launch_popup_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White.copy(alpha = 0.96f),
                    contentColor = Color(0xFF0F172A)
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.home_launch_popup),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun ControlCenterShortcutsCard(
    onRequestAddQsTile: () -> Unit,
    onRequestPinShortcut: () -> Unit,
    onOpenGuide: () -> Unit
) {
    val palette = LiquidGlassTheme.palette
    LiquidGlassCard(
        cornerRadius = 24.dp,
        variant = LiquidGlassVariant.Standard,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiquidGlassIconBadge(
                    size = 44.dp,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_control_center_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Chạm từ Control Center hoặc màn hình chính",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.home_control_center_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onRequestAddQsTile,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("home_add_qs_tile_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.home_add_qs_tile))
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassPill(
                    onClick = onRequestPinShortcut,
                    cornerRadius = 16.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("home_pin_shortcut_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddToHomeScreen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.home_pin_shortcut),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                OutlinedButton(
                    onClick = onOpenGuide,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("home_guide_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, palette.specularRimMid),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Text("Hướng dẫn")
                }
            }
        }
    }
}

@Composable
fun RecentHistoryRowCard(
    record: QrHistoryEntity,
    allBanks: List<BankInfo>,
    onClick: () -> Unit
) {
    val logoUrl = BankCatalog.resolveLogoUrl(record.bankBin, record.bankLogoUrl, allBanks)

    LiquidGlassCard(
        onClick = onClick,
        cornerRadius = 20.dp,
        variant = LiquidGlassVariant.Standard,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_item_${record.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BankLogoBadge(
                bankBin = record.bankBin,
                bankShortName = record.bankShortName,
                logoUrl = logoUrl,
                width = 52.dp,
                height = 34.dp,
                cornerRadius = 9.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (record.amountVnd > 0L) {
                        VndFormatter.formatCurrency(record.amountVnd)
                    } else {
                        stringResource(R.string.popup_static_badge)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val subtitle = buildString {
                    append(record.bankShortName)
                    if (record.transferNote.isNotBlank()) {
                        append(" • ")
                        append(record.transferNote)
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = VndFormatter.formatTimestamp(record.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Mở mã QR",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
