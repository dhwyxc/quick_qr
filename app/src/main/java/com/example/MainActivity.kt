package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BankAccountEntity
import com.example.data.BankCatalog
import com.example.data.QrHistoryEntity
import com.example.qr.QuickShortcutsHelper
import com.example.qr.QuickTileRequestOutcome
import com.example.ui.main.AccountEditorSheet
import com.example.ui.main.AccountsScreen
import com.example.ui.main.HistorySettingsScreen
import com.example.ui.main.HomeScreen
import com.example.ui.main.MainViewModel
import com.example.ui.theme.QrNhanhTheme
import kotlinx.coroutines.launch

private enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME(R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    ACCOUNTS(R.string.nav_accounts, Icons.Filled.AccountBalance, Icons.Outlined.AccountBalance, "nav_accounts"),
    HISTORY(R.string.nav_history, Icons.Filled.History, Icons.Outlined.History, "nav_history")
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        val app = application as QrNhanhApplication
        MainViewModel.factory(app.repository)
    }

    private var openEditorTrigger by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (intent?.getBooleanExtra(EXTRA_OPEN_ADD_ACCOUNT, false) == true) {
            openEditorTrigger = true
        }

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()

            var selectedTab by remember { mutableStateOf(AppTab.HOME) }
            var showEditorSheet by remember { mutableStateOf(false) }
            var editingAccount by remember { mutableStateOf<BankAccountEntity?>(null) }
            var showQsGuideDialog by remember { mutableStateOf(false) }

            LaunchedEffect(openEditorTrigger) {
                if (openEditorTrigger) {
                    selectedTab = AppTab.ACCOUNTS
                    editingAccount = null
                    showEditorSheet = true
                    openEditorTrigger = false
                }
            }

            BackHandler(enabled = selectedTab != AppTab.HOME) {
                selectedTab = AppTab.HOME
            }

            fun showToastMessage(msg: String) {
                scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(msg)
                }
            }

            fun openQuickPopup() {
                startActivity(QuickShortcutsHelper.createPopupIntent(this@MainActivity))
            }

            fun openStaticQrPreview(account: BankAccountEntity, payload: String) {
                val logoUrl = BankCatalog.resolveLogoUrl(
                    account.bankBin,
                    account.bankLogoUrl,
                    uiState.allBanks
                )
                val intent = QuickQrPopupActivity.createDirectPreviewIntent(
                    context = this@MainActivity,
                    bankBin = account.bankBin,
                    bankShortName = account.bankShortName,
                    bankLogoUrl = logoUrl,
                    accountNumber = account.accountNumber,
                    accountHolder = account.accountHolder,
                    amountVnd = 0L,
                    transferNote = "",
                    payload = payload
                )
                startActivity(intent)
            }

            fun openHistoryQrPreview(record: QrHistoryEntity) {
                val logoUrl = BankCatalog.resolveLogoUrl(
                    record.bankBin,
                    record.bankLogoUrl,
                    uiState.allBanks
                )
                val intent = QuickQrPopupActivity.createDirectPreviewIntent(
                    context = this@MainActivity,
                    bankBin = record.bankBin,
                    bankShortName = record.bankShortName,
                    bankLogoUrl = logoUrl,
                    accountNumber = record.accountNumber,
                    accountHolder = record.accountHolder,
                    amountVnd = record.amountVnd,
                    transferNote = record.transferNote,
                    payload = record.qrPayload
                )
                startActivity(intent)
            }

            QrNhanhTheme {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavigationRail = maxWidth >= 600.dp

                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        contentWindowInsets = WindowInsets.safeDrawing,
                        containerColor = MaterialTheme.colorScheme.background,
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        floatingActionButton = {
                            if (uiState.defaultAccount != null && selectedTab != AppTab.HOME) {
                                FloatingActionButton(
                                    onClick = { openQuickPopup() },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.testTag("fab_quick_qr")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Bolt,
                                        contentDescription = stringResource(R.string.home_launch_popup)
                                    )
                                }
                            }
                        },
                        bottomBar = {
                            if (!useNavigationRail) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ) {
                                    AppTab.entries.forEach { tab ->
                                        val isSelected = selectedTab == tab
                                        NavigationBarItem(
                                            selected = isSelected,
                                            onClick = { selectedTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = stringResource(tab.labelRes)
                                                )
                                            },
                                            label = { Text(stringResource(tab.labelRes)) },
                                            modifier = Modifier.testTag(tab.tag)
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useNavigationRail) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxHeight()
                                ) {
                                    AppTab.entries.forEach { tab ->
                                        val isSelected = selectedTab == tab
                                        NavigationRailItem(
                                            selected = isSelected,
                                            onClick = { selectedTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = stringResource(tab.labelRes)
                                                )
                                            },
                                            label = { Text(stringResource(tab.labelRes)) },
                                            modifier = Modifier.testTag(tab.tag)
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .widthIn(max = 720.dp)
                                ) {
                                    when (selectedTab) {
                                        AppTab.HOME -> {
                                            HomeScreen(
                                                uiState = uiState,
                                                onLaunchPopup = { openQuickPopup() },
                                                onAddFirstAccount = {
                                                    editingAccount = null
                                                    showEditorSheet = true
                                                },
                                                onRequestAddQsTile = {
                                                    QuickShortcutsHelper.requestAddQuickSettingsTile(this@MainActivity) { outcome ->
                                                        when (outcome) {
                                                            QuickTileRequestOutcome.ADDED ->
                                                                showToastMessage(getString(R.string.msg_qs_added))
                                                            QuickTileRequestOutcome.ALREADY_ADDED ->
                                                                showToastMessage(getString(R.string.msg_qs_already_added))
                                                            QuickTileRequestOutcome.SHOW_MANUAL_GUIDE ->
                                                                showQsGuideDialog = true
                                                            QuickTileRequestOutcome.DISMISSED -> Unit
                                                        }
                                                    }
                                                },
                                                onRequestPinShortcut = {
                                                    val pinned = QuickShortcutsHelper.requestPinHomeShortcut(this@MainActivity)
                                                    showToastMessage(
                                                        if (pinned) getString(R.string.msg_shortcut_pinned)
                                                        else getString(R.string.msg_shortcut_unsupported)
                                                    )
                                                },
                                                onOpenStaticQr = ::openStaticQrPreview,
                                                onOpenHistoryQr = ::openHistoryQrPreview,
                                                onSeeAllHistory = { selectedTab = AppTab.HISTORY },
                                                showQsGuideDialog = showQsGuideDialog,
                                                onShowQsGuideDialogChange = { showQsGuideDialog = it }
                                            )
                                        }

                                        AppTab.ACCOUNTS -> {
                                            AccountsScreen(
                                                accounts = uiState.accounts,
                                                allBanks = uiState.allBanks,
                                                onAddAccount = {
                                                    editingAccount = null
                                                    showEditorSheet = true
                                                },
                                                onEditAccount = { account ->
                                                    editingAccount = account
                                                    showEditorSheet = true
                                                },
                                                onSetDefaultAccount = viewModel::setDefaultAccount,
                                                onDeleteAccount = viewModel::deleteAccount,
                                                onCopyAccountNumber = { accountNo ->
                                                    copyToClipboard(accountNo)
                                                    showToastMessage(getString(R.string.msg_copied_account))
                                                },
                                                onShowStaticQr = ::openStaticQrPreview
                                            )
                                        }

                                        AppTab.HISTORY -> {
                                            HistorySettingsScreen(
                                                history = uiState.allHistory,
                                                allBanks = uiState.allBanks,
                                                isSyncingBanks = uiState.isSyncingBanks,
                                                preferences = uiState.preferences,
                                                onOpenHistoryQr = ::openHistoryQrPreview,
                                                onDeleteHistoryItem = viewModel::deleteHistoryItem,
                                                onClearAllHistory = viewModel::clearHistory,
                                                onToggleAutoBrightness = viewModel::setAutoMaxBrightness,
                                                onToggleClipboard = viewModel::setClipboardSuggestionsEnabled,
                                                onSaveDefaultNote = viewModel::setDefaultTransferNote,
                                                onSelectQrDisplayMode = viewModel::setQrDisplayMode,
                                                onSyncBanksNow = {
                                                    viewModel.syncBanksNow { ok ->
                                                        showToastMessage(
                                                            if (ok) getString(R.string.msg_banks_synced)
                                                            else getString(R.string.msg_banks_sync_failed)
                                                        )
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showEditorSheet) {
                        AccountEditorSheet(
                            editingAccount = editingAccount,
                            allBanks = uiState.allBanks,
                            isFirstAccount = uiState.accounts.isEmpty(),
                            onDismiss = { showEditorSheet = false },
                            onSave = { account ->
                                viewModel.saveAccount(account)
                                showEditorSheet = false
                                showToastMessage("Đã lưu tài khoản ${account.bankShortName}")
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_ADD_ACCOUNT, false)) {
            openEditorTrigger = true
        }
    }

    private fun copyToClipboard(text: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("Số tài khoản", text))
    }

    companion object {
        const val EXTRA_OPEN_ADD_ACCOUNT = "extra_open_add_account"
    }
}
