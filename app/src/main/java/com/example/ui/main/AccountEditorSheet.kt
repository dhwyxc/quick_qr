package com.example.ui.main

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BankAccountEntity
import com.example.data.BankCatalog
import com.example.data.BankInfo
import com.example.qr.QrImageDecoder
import com.example.qr.QrImportResult
import com.example.ui.components.BankLogoBadge
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassVariant
import com.example.ui.theme.LiquidGlassTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountEditorSheet(
    editingAccount: BankAccountEntity?,
    allBanks: List<BankInfo>,
    isFirstAccount: Boolean,
    onDismiss: () -> Unit,
    onSave: (BankAccountEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LiquidGlassTheme.palette

    val initialBank = remember(editingAccount, allBanks) {
        editingAccount?.let { BankCatalog.findByBin(it.bankBin, allBanks) }
    }
    var useCustomBin by remember(editingAccount) {
        mutableStateOf(editingAccount != null && initialBank == null)
    }
    var selectedBank by remember(editingAccount) { mutableStateOf<BankInfo?>(initialBank) }
    var bankSearchQuery by remember { mutableStateOf("") }
    var customBin by remember(editingAccount) { mutableStateOf(editingAccount?.bankBin.orEmpty()) }
    var customBankName by remember(editingAccount) { mutableStateOf(editingAccount?.bankShortName.orEmpty()) }
    var accountNumber by remember(editingAccount) { mutableStateOf(editingAccount?.accountNumber.orEmpty()) }
    var accountHolder by remember(editingAccount) { mutableStateOf(editingAccount?.accountHolder.orEmpty()) }
    var alias by remember(editingAccount) { mutableStateOf(editingAccount?.alias.orEmpty()) }
    var makeDefault by remember(editingAccount, isFirstAccount) {
        mutableStateOf(editingAccount?.isDefault ?: isFirstAccount)
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var importFeedback by remember { mutableStateOf<String?>(null) }
    var isDecodingImage by remember { mutableStateOf(false) }

    val filteredBanks = remember(bankSearchQuery, allBanks) {
        BankCatalog.search(bankSearchQuery, allBanks)
    }

    val errSelectBank = stringResource(R.string.error_select_bank)
    val errInvalidBin = stringResource(R.string.error_invalid_bin)
    val errInvalidAccount = stringResource(R.string.error_invalid_account)
    val msgNotVietQr = stringResource(R.string.msg_qr_not_vietqr)
    val msgNotFound = stringResource(R.string.msg_qr_not_found)

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

    // Zero-permission Android Photo Picker to decode existing bank/MoMo QR screenshots
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isDecodingImage = true
            errorMessage = null
            importFeedback = null
            when (val result = QrImageDecoder.decodeVietQrFromUri(context, uri)) {
                is QrImportResult.Success -> {
                    val parsed = result.parsed
                    val matchedBank = BankCatalog.findByBin(parsed.bankBin, allBanks)
                    if (matchedBank != null) {
                        useCustomBin = false
                        selectedBank = matchedBank
                        bankSearchQuery = matchedBank.shortName
                    } else {
                        useCustomBin = true
                        customBin = parsed.bankBin
                        customBankName = "Ngân hàng ${parsed.bankBin}"
                    }
                    accountNumber = parsed.accountNumber
                    if (parsed.accountHolder.isNotBlank()) {
                        accountHolder = parsed.accountHolder
                    }
                    val bankLabel = matchedBank?.shortName ?: "BIN ${parsed.bankBin}"
                    importFeedback = context.getString(R.string.msg_qr_imported, bankLabel, parsed.accountNumber)
                }

                QrImportResult.NotVietQr -> {
                    errorMessage = msgNotVietQr
                }

                QrImportResult.NoQrFound -> {
                    errorMessage = msgNotFound
                }
            }
            isDecodingImage = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        containerColor = palette.popupFallbackFillTop,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (editingAccount == null) {
                        stringResource(R.string.accounts_add)
                    } else {
                        stringResource(R.string.accounts_edit)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LiquidGlassPill(
                    onClick = onDismiss,
                    isCircle = true
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.action_close),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Import from existing Bank / MoMo QR Image via zero-permission Photo Picker
            LiquidGlassCard(
                cornerRadius = 20.dp,
                variant = LiquidGlassVariant.Elevated,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassPill(
                        onClick = {
                            if (!isDecodingImage) {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        },
                        selected = true,
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("editor_import_qr_image_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isDecodingImage) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.QrCodeScanner,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.editor_import_qr_button),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.editor_import_qr_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    importFeedback?.let { feedback ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = feedback,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Toggle between Synced Bank Catalog (includes MoMo) and Manual 6-digit BIN
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stringResource(R.string.field_bank)} (${allBanks.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = {
                        useCustomBin = !useCustomBin
                        errorMessage = null
                    }
                ) {
                    Text(if (useCustomBin) "Chọn từ danh sách" else "Nhập mã BIN thủ công")
                }
            }

            if (useCustomBin) {
                OutlinedTextField(
                    value = customBin,
                    onValueChange = {
                        customBin = it.filter { ch -> ch.isDigit() }.take(6)
                        errorMessage = null
                    },
                    label = { Text(stringResource(R.string.field_custom_bin)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_custom_bin_input")
                )
                OutlinedTextField(
                    value = customBankName,
                    onValueChange = {
                        customBankName = it.take(30)
                        errorMessage = null
                    },
                    label = { Text(stringResource(R.string.field_custom_bank_name)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = textFieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                OutlinedTextField(
                    value = bankSearchQuery,
                    onValueChange = { bankSearchQuery = it },
                    placeholder = {
                        Text(
                            text = "Tìm VCB, TCB, MB, MoMo, ViettelMoney...",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_bank_search_input")
                )

                LiquidGlassCard(
                    cornerRadius = 18.dp,
                    variant = LiquidGlassVariant.Standard,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                ) {
                    LazyColumn(modifier = Modifier.fillMaxWidth()) {
                        items(filteredBanks, key = { it.bin }) { bank ->
                            val isSelected = selectedBank?.bin == bank.bin
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedBank = bank
                                        errorMessage = null
                                    }
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                                        else Color.Transparent
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("bank_option_${bank.bin}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BankLogoBadge(
                                    bankBin = bank.bin,
                                    bankShortName = bank.shortName,
                                    logoUrl = bank.logoUrl,
                                    width = 54.dp,
                                    height = 32.dp,
                                    cornerRadius = 8.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${bank.shortName} (${bank.code})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "BIN ${bank.bin} • ${bank.fullName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = accountNumber,
                onValueChange = {
                    accountNumber = it.filter { ch -> ch.isLetterOrDigit() }.take(19)
                    errorMessage = null
                },
                label = { Text(stringResource(R.string.field_account_number)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Ascii,
                    capitalization = KeyboardCapitalization.Characters
                ),
                shape = RoundedCornerShape(16.dp),
                colors = textFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_account_number_input")
            )

            OutlinedTextField(
                value = accountHolder,
                onValueChange = { accountHolder = it.take(40) },
                label = { Text(stringResource(R.string.field_account_holder)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                shape = RoundedCornerShape(16.dp),
                colors = textFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_account_holder_input")
            )

            OutlinedTextField(
                value = alias,
                onValueChange = { alias = it.take(30) },
                label = { Text(stringResource(R.string.field_account_alias)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = textFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_account_alias_input")
            )

            LiquidGlassCard(
                cornerRadius = 16.dp,
                variant = LiquidGlassVariant.Standard,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.field_make_default),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = makeDefault,
                        onCheckedChange = { makeDefault = it },
                        modifier = Modifier.testTag("editor_default_switch")
                    )
                }
            }

            errorMessage?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    val resolvedBin: String
                    val resolvedShortName: String
                    val resolvedFullName: String
                    val resolvedLogoUrl: String

                    if (useCustomBin) {
                        if (customBin.length != 6) {
                            errorMessage = errInvalidBin
                            return@Button
                        }
                        resolvedBin = customBin
                        resolvedShortName = customBankName.trim().ifBlank { "Ngân hàng $customBin" }
                        resolvedFullName = resolvedShortName
                        resolvedLogoUrl = BankCatalog.resolveLogoUrl(customBin, "", allBanks)
                    } else {
                        val bank = selectedBank
                        if (bank == null) {
                            errorMessage = errSelectBank
                            return@Button
                        }
                        resolvedBin = bank.bin
                        resolvedShortName = bank.shortName
                        resolvedFullName = bank.fullName
                        resolvedLogoUrl = bank.logoUrl
                    }

                    val cleanAccount = accountNumber.trim()
                    if (cleanAccount.length !in 4..19) {
                        errorMessage = errInvalidAccount
                        return@Button
                    }

                    onSave(
                        BankAccountEntity(
                            id = editingAccount?.id ?: 0L,
                            bankBin = resolvedBin,
                            bankShortName = resolvedShortName,
                            bankFullName = resolvedFullName,
                            accountNumber = cleanAccount,
                            accountHolder = accountHolder.trim(),
                            alias = alias.trim(),
                            accentHex = 0xFF334155L,
                            bankLogoUrl = resolvedLogoUrl,
                            isDefault = makeDefault || isFirstAccount,
                            createdAt = editingAccount?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("editor_save_account_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(stringResource(R.string.action_save))
            }
        }
    }
}
