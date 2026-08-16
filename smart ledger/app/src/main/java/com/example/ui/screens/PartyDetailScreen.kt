package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.ui.components.ClayCard
import com.example.ui.components.StyledDropdownMenu
import com.example.ui.components.StyledMenuDivider
import com.example.ui.components.StyledMenuItem
import com.example.ui.components.WhatsAppIcon
import com.example.ui.dialogs.Base64Image
import com.example.ui.dialogs.ImageViewerDialog
import com.example.ui.theme.*
import com.example.ui.util.*
import com.example.ui.viewmodel.LedgerViewModel

sealed class PartyTxnItem {
    data class Sale(val data: SalesTransactionEntity) : PartyTxnItem()
    data class Purchase(val data: PurchaseTransactionEntity) : PartyTxnItem()

    val date: String get() = when (this) {
        is Sale -> data.date
        is Purchase -> data.date
    }
    val timestamp: Long get() = when (this) {
        is Sale -> data.timestamp
        is Purchase -> data.timestamp
    }
}

@Composable
fun PartyDetailScreen(
    partyName: String,
    viewModel: LedgerViewModel,
    onBack: () -> Unit,
    onOpenTransactionModal: (type: String, name: String, amount: Double) -> Unit,
    onOpenWhatsappReceipt: (partyName: String, phone: String, type: String, amount: Double) -> Unit,
    onEditTransaction: (type: String, partyName: String, id: Long, amount: Double, date: String, desc: String, mode: String, bankName: String?) -> Unit,
    onDeleteTransaction: (type: String, id: Long) -> Unit
) {
    val sales by viewModel.sales.collectAsState()
    val purchases by viewModel.purchases.collectAsState()
    val parties by viewModel.parties.collectAsState()
    val settings by viewModel.settings.collectAsState()

    val transactionAmtFontSize = settings.transactionAmtFontSize()

    val partyObj = parties.find { it.name == partyName } ?: PartyEntity(name = partyName)
    val partyBalance = viewModel.getPartyBalance(partyName)

    val partyTxns = remember(sales, purchases, partyName) {
        val list = mutableListOf<PartyTxnItem>()
        sales.filter { it.party == partyName }.forEach { list.add(PartyTxnItem.Sale(it)) }
        purchases.filter { it.party == partyName }.forEach { list.add(PartyTxnItem.Purchase(it)) }
        list.sortedWith(compareByDescending<PartyTxnItem> { it.date }.thenByDescending { it.timestamp })
    }

    var isFabExpanded by remember { mutableStateOf(false) }
    var previewImage by remember { mutableStateOf<String?>(null) }

    if (previewImage != null) {
        ImageViewerDialog(base64String = previewImage!!, onDismiss = { previewImage = null })
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Transactions List
            if (partyTxns.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No transactions for this party", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(partyTxns) { item ->
                        ClayCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            elevation = 3.dp,
                            padding = PaddingValues(start = 6.dp, top = 6.dp, bottom = 6.dp, end = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val (iconVector, iconBg, iconColor, amtSign, amtColor) = when (item) {
                                        is PartyTxnItem.Sale -> Tuple5(Icons.Default.CallReceived, IncomeGreenBg, IncomeGreen, "+", IncomeGreen)
                                        is PartyTxnItem.Purchase -> Tuple5(Icons.Default.CallMade, ExpenseRedBg, ExpenseRed, "-", ExpenseRed)
                                    }

                                    Box(
                                        modifier = Modifier.size(34.dp).clip(CircleShape).background(iconBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(imageVector = iconVector, contentDescription = null, tint = iconColor, modifier = Modifier.size(18.dp))
                                    }

                                    val desc = when (item) {
                                        is PartyTxnItem.Sale -> item.data.desc
                                        is PartyTxnItem.Purchase -> item.data.desc
                                    }
                                    val date = item.date
                                    val mode = when (item) {
                                        is PartyTxnItem.Sale -> item.data.mode
                                        is PartyTxnItem.Purchase -> item.data.mode
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        if (desc.isNotBlank()) {
                                            Text(text = desc, fontWeight = FontWeight.SemiBold, fontSize = AppTypography.cardSize)
                                        }
                                        Text(text = "$date • $mode", fontSize = AppTypography.metaSize, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }

                                val amount = when (item) {
                                    is PartyTxnItem.Sale -> item.data.paid
                                    is PartyTxnItem.Purchase -> item.data.paid
                                }
                                val amtSign = when (item) {
                                    is PartyTxnItem.Sale -> "+"
                                    else -> "-"
                                }
                                val amtColor = when (item) {
                                    is PartyTxnItem.Sale -> IncomeGreen
                                    else -> ExpenseRed
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Text(text = "$amtSign${amount.formatIndianCurrency()}", fontWeight = FontWeight.Medium, fontSize = transactionAmtFontSize, color = amtColor)

                                    var showMenu by remember { mutableStateOf(false) }
                                    Box(
                                        modifier = Modifier.padding(start = 2.dp, end = 2.dp),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        IconButton(
                                            onClick = { showMenu = true },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Default.MoreVert, contentDescription = "Menu", modifier = Modifier.size(18.dp))
                                        }
                                        StyledDropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                            StyledMenuItem(
                                                text = "Edit",
                                                icon = Icons.Default.Edit,
                                                iconTint = PrimaryBlue,
                                                onClick = {
                                                    showMenu = false
                                                    when (item) {
                                                        is PartyTxnItem.Sale -> onEditTransaction("Pay In", partyName, item.data.id, item.data.paid, item.data.date, item.data.desc, item.data.mode, item.data.bankName)
                                                        is PartyTxnItem.Purchase -> onEditTransaction("Pay Out", partyName, item.data.id, item.data.paid, item.data.date, item.data.desc, item.data.mode, item.data.bankName)
                                                    }
                                                }
                                            )
                                            StyledMenuDivider()
                                            StyledMenuItem(
                                                text = "WhatsApp",
                                                customIcon = { WhatsAppIcon(modifier = Modifier.size(14.dp)) },
                                                iconBgColor = Color(0xFFECFDF5),
                                                onClick = {
                                                    showMenu = false
                                                    val txnType = if (item is PartyTxnItem.Sale) "IN" else "OUT"
                                                    onOpenWhatsappReceipt(partyName, partyObj.phone ?: "", txnType, amount)
                                                }
                                            )
                                            StyledMenuDivider()
                                            StyledMenuItem(
                                                text = "Delete",
                                                icon = Icons.Default.Delete,
                                                isDestructive = true,
                                                onClick = {
                                                    showMenu = false
                                                    when (item) {
                                                        is PartyTxnItem.Sale -> onDeleteTransaction("Pay In", item.data.id)
                                                        is PartyTxnItem.Purchase -> onDeleteTransaction("Pay Out", item.data.id)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

    }
}


