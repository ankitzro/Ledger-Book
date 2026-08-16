package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.StyledDropdownMenu
import com.example.ui.components.StyledMenuItem
import com.example.ui.components.StyledMenuDivider
import com.example.ui.components.CompactOutlinedTextField
import com.example.ui.theme.*
import com.example.ui.viewmodel.LedgerViewModel
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader

@Composable
private fun CompactButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color(0xFF1E293B),
    contentColor: Color = Color.White,
    borderColor: Color? = null,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(36.dp),
        shape = RoundedCornerShape(8.dp),
        color = if (enabled) containerColor else containerColor.copy(alpha = 0.5f),
        contentColor = if (enabled) contentColor else contentColor.copy(alpha = 0.5f),
        border = borderColor?.let { BorderStroke(1.dp, it) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
fun SettingsScreen(
    viewModel: LedgerViewModel,
    onOpenBusinessProfile: () -> Unit,
    onOpenSetPin: () -> Unit,
    onOpenChangePin: () -> Unit,
    onVerifyPinForAction: (onSuccess: () -> Unit) -> Unit,
    onOpenResetModal: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val settings by viewModel.settings.collectAsState()

    var isEditingCash by remember { mutableStateOf(false) }
    var cashInput by remember { mutableStateOf(if (settings.cashOpeningBalance > 0) settings.cashOpeningBalance.toInt().toString() else "") }

    // UI Customization State
    var selectedFontSize by remember { mutableStateOf("Medium") } // "Small", "Medium", "Large", "Extra Large"
    var selectedBoxCardScale by remember { mutableStateOf("Standard") } // "Compact", "Standard", "Spacious", "Extra Large"
    var selectedModalListSize by remember { mutableStateOf("Medium") } // "Compact", "Medium", "Large"
    var selectedButtonScale by remember { mutableStateOf("Medium") } // "Small", "Medium", "Large"

    // Document Create launcher for Manual Export Backup (JSON)
    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let {
            coroutineScope.launch {
                try {
                    val jsonStr = viewModel.getExportJsonString()
                    context.contentResolver.openOutputStream(it)?.use { outStream ->
                        outStream.write(jsonStr.toByteArray())
                    }
                    viewModel.showToast("Backup saved to file successfully!", LedgerViewModel.ToastType.SUCCESS)
                } catch (e: Exception) {
                    viewModel.showToast("Failed to save backup: ${e.localizedMessage}", LedgerViewModel.ToastType.ERROR)
                }
            }
        }
    }

    // JSON file picker launcher for Manual Import Restore
    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            try {
                val inputStream = context.contentResolver.openInputStream(it)
                val reader = BufferedReader(InputStreamReader(inputStream))
                val jsonString = reader.readText()
                reader.close()
                viewModel.restoreFromJson(jsonString)
            } catch (e: Exception) {
                viewModel.showToast("Failed to read restore file: ${e.localizedMessage}", LedgerViewModel.ToastType.ERROR)
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = 60.dp)
    ) {
        // Business Profile Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                shadowElevation = 1.dp,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                onClick = onOpenBusinessProfile
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Store, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(18.dp))
                            Text("Business Profile", fontWeight = FontWeight.Bold, fontSize = AppTypography.dialogTitleSize)
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
                    }

                    HorizontalDivider(color = Color(0xFFF1F5F9))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Business", fontSize = AppTypography.metaSize, color = Color(0xFF64748B))
                        Text(settings.businessName.ifEmpty { "Not set" }, fontSize = AppTypography.cardSize, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Owner", fontSize = AppTypography.metaSize, color = Color(0xFF64748B))
                        Text(settings.ownerName.ifEmpty { "Not set" }, fontSize = AppTypography.cardSize, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                    }
                }
            }
        }

        // Cash Opening Balance Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                shadowElevation = 1.dp,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Cash Opening Balance", fontWeight = FontWeight.Bold, fontSize = AppTypography.cardSize, color = Color(0xFF64748B))

                    if (!isEditingCash) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("₹${settings.cashOpeningBalance.toInt()}", fontSize = AppTypography.summarySize, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                            CompactButton(
                                onClick = {
                                    val initialCashStr = if (settings.cashOpeningBalance > 0) settings.cashOpeningBalance.toInt().toString() else ""
                                    if (settings.pinEnabled && !settings.pin.isNullOrEmpty()) {
                                        onVerifyPinForAction {
                                            isEditingCash = true
                                            cashInput = initialCashStr
                                        }
                                    } else {
                                        isEditingCash = true
                                        cashInput = initialCashStr
                                    }
                                },
                                modifier = Modifier.height(32.dp),
                                containerColor = Color(0xFFF1F5F9),
                                contentColor = Color(0xFF1E293B),
                                borderColor = Color(0xFFCBD5E1)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(13.dp))
                                    Text("Edit", fontSize = AppTypography.metaSize, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CompactOutlinedTextField(
                                value = cashInput,
                                onValueChange = { cashInput = it.filter { c -> c.isDigit() || c == '.' } },
                                placeholder = { Text("0.0", fontSize = AppTypography.inputSize) },
                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = AppTypography.inputSize, fontWeight = FontWeight.Bold),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .width(120.dp)
                                    .height(34.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                shape = RoundedCornerShape(8.dp)
                            )
                            CompactButton(
                                onClick = {
                                    val amt = cashInput.toDoubleOrNull() ?: 0.0
                                    viewModel.updateCashOpeningBalance(amt)
                                    isEditingCash = false
                                },
                                modifier = Modifier.height(34.dp),
                                containerColor = Color(0xFF2563EB),
                                contentColor = Color.White
                            ) {
                                Text("Update", fontSize = AppTypography.metaSize, fontWeight = FontWeight.Bold)
                            }
                            CompactButton(
                                onClick = { isEditingCash = false },
                                modifier = Modifier.height(34.dp),
                                containerColor = Color(0xFFF1F5F9),
                                contentColor = Color(0xFF64748B),
                                borderColor = Color(0xFFE2E8F0)
                            ) {
                                Text("Cancel", fontSize = AppTypography.metaSize, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Security Card (PIN Lock)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                shadowElevation = 1.dp,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(18.dp))
                            Column {
                                Text("Security & PIN Lock", fontWeight = FontWeight.Bold, fontSize = AppTypography.dialogTitleSize, color = Color(0xFF0F172A))
                                Text("4-Digit & 8-Digit PIN Protection", fontSize = AppTypography.metaSize, color = Color(0xFF64748B))
                            }
                        }
                    }

                    HorizontalDivider(color = Color(0xFFF1F5F9))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Enable App PIN Lock", fontWeight = FontWeight.SemiBold, fontSize = AppTypography.cardSize, color = Color(0xFF0F172A))
                            val pinTypeStr = if (!settings.pin.isNullOrEmpty()) "${settings.pin?.length ?: 4}-Digit PIN Set" else "No PIN Set"
                            Text(pinTypeStr, fontSize = AppTypography.metaSize, color = if (!settings.pin.isNullOrEmpty()) IncomeGreen else Color(0xFF64748B))
                        }
                        Switch(
                            checked = settings.pinEnabled,
                            onCheckedChange = { wantsEnable ->
                                if (wantsEnable) {
                                    if (settings.pin.isNullOrEmpty()) {
                                        onOpenSetPin()
                                    } else {
                                        onVerifyPinForAction { viewModel.setPinEnabled(true) }
                                    }
                                } else {
                                    onVerifyPinForAction { viewModel.setPinEnabled(false) }
                                }
                            }
                        )
                    }

                    CompactButton(
                        onClick = {
                            if (settings.pinEnabled && !settings.pin.isNullOrEmpty()) {
                                onVerifyPinForAction { onOpenChangePin() }
                            } else {
                                onOpenChangePin()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = Color(0xFFEFF6FF),
                        contentColor = Color(0xFF2563EB),
                        borderColor = Color(0xFFBFDBFE)
                    ) {
                        Icon(Icons.Default.Pin, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (!settings.pin.isNullOrEmpty()) "Change PIN (4 or 8 Digit)" else "Set 4 or 8-Digit PIN",
                            fontSize = AppTypography.metaSize,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Local Data Backup & Restore Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                shadowElevation = 1.dp,
                border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEFF6FF)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.SaveAlt,
                                    contentDescription = "Backup and Restore",
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Column {
                                Text(
                                    text = "Local Data Backup & Restore",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = AppTypography.dialogTitleSize,
                                    color = Color(0xFF0F172A)
                                )
                                Text(
                                    text = "100% Offline Local Ledger Storage",
                                    fontSize = AppTypography.metaSize,
                                    color = Color(0xFF64748B)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = Color(0xFFF1F5F9))

                    // Backup & Restore Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Export File Backup Button
                        CompactButton(
                            onClick = {
                                val timestamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.getDefault()).format(java.util.Date())
                                createBackupLauncher.launch("SmartLedger_Backup_$timestamp.json")
                            },
                            modifier = Modifier.weight(1f),
                            containerColor = PrimaryBlue,
                            contentColor = Color.White
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.SaveAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                                Text("Export Backup", fontSize = AppTypography.metaSize, fontWeight = FontWeight.Bold)
                            }
                        }

                        // Import File Restore Button
                        CompactButton(
                            onClick = {
                                restoreLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*"))
                            },
                            modifier = Modifier.weight(1f),
                            containerColor = Color(0xFFF1F5F9),
                            contentColor = Color(0xFF1E293B),
                            borderColor = Color(0xFFCBD5E1)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(15.dp), tint = PrimaryBlue)
                                Text("Restore Data", fontSize = AppTypography.metaSize, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Danger Zone Card (Reset Data)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                shadowElevation = 1.dp,
                border = BorderStroke(1.dp, Color(0xFFFEE2E2))
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Danger Zone", fontWeight = FontWeight.Bold, fontSize = AppTypography.cardSize, color = Color(0xFFDC2626))
                    CompactButton(
                        onClick = {
                            if (settings.pinEnabled && !settings.pin.isNullOrEmpty()) {
                                onVerifyPinForAction { onOpenResetModal() }
                            } else {
                                onOpenResetModal()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = Color(0xFFFEF2F2),
                        contentColor = Color(0xFFDC2626),
                        borderColor = Color(0xFFFECACA)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(15.dp), tint = Color(0xFFDC2626))
                            Text("Reset All Data", fontSize = AppTypography.metaSize, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingDropdownSelectorItem(
    title: String,
    subTitle: String = "",
    selectedValue: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    icon: ImageVector
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(icon, contentDescription = null, tint = Color(0xFF475569), modifier = Modifier.size(16.dp))
                Column {
                    Text(title, fontSize = AppTypography.cardSize, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                    if (subTitle.isNotEmpty()) {
                        Text(subTitle, fontSize = AppTypography.metaSize, color = Color(0xFF64748B))
                    }
                }
            }

            Box {
                Surface(
                    onClick = { expanded = true },
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFF1F5F9),
                    border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = selectedValue,
                            fontSize = AppTypography.cardSize,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryBlue
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            tint = PrimaryBlue,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                StyledDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    options.forEachIndexed { index, opt ->
                        if (index > 0) {
                            StyledMenuDivider()
                        }
                        val isSelected = opt == selectedValue
                        StyledMenuItem(
                            text = opt,
                            onClick = {
                                onSelect(opt)
                                expanded = false
                            },
                            icon = if (isSelected) Icons.Default.Check else null,
                            textColor = if (isSelected) PrimaryBlue else Color(0xFF0F172A)
                        )
                    }
                }
            }
        }
    }
}

