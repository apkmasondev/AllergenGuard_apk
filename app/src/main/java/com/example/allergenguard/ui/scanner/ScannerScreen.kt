package com.example.allergenguard.ui.scanner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.allergenguard.R
import com.example.allergenguard.theme.AppShapes
import com.example.allergenguard.theme.AppSpacing
import com.example.allergenguard.ui.components.HistoryItem
import com.example.allergenguard.ui.components.ProfileSummaryCard
import com.example.allergenguard.ui.components.SectionHeader

@Composable
fun ScannerScreen(
    onNavigateToResult: (String, Boolean) -> Unit,
    onNavigateToProfile: () -> Unit,
    viewModel: ScannerViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val recentScans by viewModel.recentScans.collectAsStateWithLifecycle()
    var showManualEntry by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState) {
        val success = uiState as? ScannerUiState.Success ?: return@LaunchedEffect
        viewModel.resetState()
        onNavigateToResult(success.barcode, true)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
            contentPadding = PaddingValues(AppSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.section)
        ) {
            item {
                ScannerHeroHeader()
            }

            item {
                ProfileSummaryCard(profile = profile, onEdit = onNavigateToProfile)
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ScanButton(
                        isScanning = uiState == ScannerUiState.Scanning,
                        onClick = viewModel::startScan
                    )
                    OutlinedButton(
                        onClick = { showManualEntry = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shape = AppShapes.control
                    ) {
                        Icon(Icons.Default.Keyboard, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(stringResource(R.string.scanner_manual))
                    }
                    ScannerCameraNote()
                }
            }

            (uiState as? ScannerUiState.Error)?.let { error ->
                item {
                    ScannerErrorCard(reason = error.reason, onRetry = viewModel::startScan)
                }
            }

            if (recentScans.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = stringResource(R.string.scanner_recent),
                        icon = Icons.Default.History
                    )
                }
                items(recentScans, key = { it.id }) { entry ->
                    HistoryItem(
                        entry = entry,
                        onClick = { onNavigateToResult(entry.barcode, false) }
                    )
                }
            }
        }
    }

    if (showManualEntry) {
        ManualBarcodeDialog(
            onDismiss = { showManualEntry = false },
            onSubmit = {
                viewModel.submitBarcode(it)
                showManualEntry = false
            }
        )
    }
}

@Composable
private fun ScannerHeroHeader() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = AppSpacing.small),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.QrCodeScanner,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(AppSpacing.content))
        Text(
            text = stringResource(R.string.scanner_title),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(AppSpacing.small))
        Text(
            text = stringResource(R.string.scanner_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ScannerCameraNote() {
    Surface(
        shape = AppShapes.compact,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f),
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = AppSpacing.content, vertical = AppSpacing.small),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
        ) {
            Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(
                text = stringResource(R.string.scanner_camera_note),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun ScannerErrorCard(reason: ScannerErrorReason, onRetry: () -> Unit) {
    val message = stringResource(
        when (reason) {
            ScannerErrorReason.INVALID_BARCODE -> R.string.scanner_error_invalid_barcode
            ScannerErrorReason.MODULE_UNAVAILABLE -> R.string.scanner_error_module_unavailable
            ScannerErrorReason.GOOGLE_PLAY_SERVICES_UNAVAILABLE -> {
                R.string.scanner_error_google_play_services
            }
            ScannerErrorReason.SCAN_FAILED -> R.string.scanner_error_generic
        }
    )
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        ),
        modifier = Modifier.fillMaxWidth(),
        shape = AppShapes.card
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(message, textAlign = TextAlign.Center)
            TextButton(onClick = onRetry) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.size(8.dp))
                Text(stringResource(R.string.action_retry))
            }
        }
    }
}

@Composable
fun ScanButton(isScanning: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !isScanning,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = AppShapes.control
    ) {
        Icon(Icons.Default.QrCodeScanner, contentDescription = null)
        Spacer(modifier = Modifier.size(10.dp))
        Text(
            stringResource(
                if (isScanning) R.string.scanner_scanning else R.string.scanner_scan
            ),
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun ManualBarcodeDialog(onDismiss: () -> Unit, onSubmit: (String) -> Unit) {
    var value by remember { mutableStateOf("") }
    val isValid = value.matches(Regex("\\d{8,14}"))

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = AppShapes.card,
        title = { Text(stringResource(R.string.scanner_manual_title)) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { input -> value = input.filter(Char::isDigit).take(14) },
                label = { Text(stringResource(R.string.scanner_manual_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { if (isValid) onSubmit(value) }
                ),
                shape = AppShapes.control,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(value) }, enabled = isValid) {
                Text(stringResource(R.string.scanner_scan))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
