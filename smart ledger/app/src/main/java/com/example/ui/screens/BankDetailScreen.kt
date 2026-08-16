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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.ui.components.StyledDropdownMenu
import com.example.ui.components.StyledMenuItem
import com.example.ui.theme.*
import com.example.ui.util.*
import com.example.ui.viewmodel.LedgerViewModel

sealed class BankTxnItem {
    data class Sale(val id: Long, val party: String, val date: String, val paid: Double, val desc: String, val timestamp: Long) : BankTxnItem()
    data class Purchase(val id: Long, val party: String, val date: String, val paid: Double, val desc: String, val timestamp: Long) : BankTxnItem()
    data class Expense(val id: Long, val cat: String, val date: String, val amt: Double, val desc: String, val timestamp: Long) : BankTxnItem()
    data class Transfer(val id: Long, val type: String, val fromBank: String?, val toBank: String?, val amt: Double, val date: String, val note: String, val timestamp: Long) : BankTxnItem()

    val dateStr: String get() = when (this) {
        is Sale -> date
        is Purchase -> date
        is Expense -> date
        is Transfer -> date
    }
    val time: Long get() = when (this) {
        is Sale -> timestamp
        is Purchase -> timestamp
        is Expense -> timestamp
        is Transfer -> timestamp
    }
}

@Composable
fun BankDetailScreen(
    bankName: String,
    viewModel: LedgerViewModel,
    onBack: () -> Unit,
    onDeleteSale: (Long) -> Unit,
    onDeletePurchase: (Long) -> Unit,
    onDeleteExpense: (Long) -> Unit,
    onDeleteTransfer: (Long) -> Unit
) {
    val sales by viewModel.sales.collectAsState()
    val purchases by viewModel.purchases.collectAsState()
    val expenses by viewModel.expenses.collectAsState()
    val transfers by viewModel.transfers.collectAsState()
    val banks by viewModel.banks.collectAsState()
    val bankAdjustments by viewModel.bankAdjustments.collectAsState()
    val settings by viewModel.settings.collectAsState()

    val transactionAmtFontSize = settings.transactionAmtFontSize()

    val currentBalance = viewModel.getBankBalance(bankName)

    val bankTxns = remember(sales, purchases, expenses, transfers, banks, bankAdjustments, bankName) {
        val list = mutableListOf<BankTxnItem>()
        sales.filter { it.mode == "Bank" && it.bankName == bankName }.forEach {
            list.add(BankTxnItem.Sale(it.id, it.party, it.date, it.paid, it.desc, it.timestamp))
        }
        purchases.filter { it.mode == "Bank" && it.bankName == bankName }.forEach {
            list.add(BankTxnItem.Purchase(it.id, it.party, it.date, it.paid, it.desc, it.timestamp))
        }
        expenses.filter { it.mode == "Bank" && it.bankName == bankName }.forEach {
            list.add(BankTxnItem.Expense(it.id, it.cat, it.date, it.amt, it.desc, it.timestamp))
        }
        transfers.filter { (it.type == "c2b" && it.toBank == bankName) || (it.type == "b2c" && it.fromBank == bankName) || (it.type == "b2b" && (it.fromBank == bankName || it.toBank == bankName)) }.forEach {
            list.add(BankTxnItem.Transfer(it.id, it.type, it.fromBank, it.toBank, it.amt, it.date, it.note, it.timestamp))
        }
        list.sortedWith(compareByDescending<BankTxnItem> { it.dateStr }.thenByDescending { it.time })
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (bankTxns.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No transactions for this bank", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = PaddingValues(bottom = 60.dp)
            ) {
                items(bankTxns) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, top = 4.dp, bottom = 4.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                val (iconVector, bg, color, title, sub) = when (item) {
                                    is BankTxnItem.Sale -> Tuple5(Icons.Default.CallReceived, IncomeGreenBg, IncomeGreen, item.party, "${item.dateStr}${if (item.desc.isNotEmpty()) " • ${item.desc}" else ""}")
                                    is BankTxnItem.Purchase -> Tuple5(Icons.Default.CallMade, ExpenseRedBg, ExpenseRed, item.party, "${item.dateStr}${if (item.desc.isNotEmpty()) " • ${item.desc}" else ""}")
                                    is BankTxnItem.Expense -> Tuple5(Icons.Default.ReceiptLong, WarningYellowBg, WarningYellow, item.cat, "${item.dateStr}${if (item.desc.isNotEmpty()) " • ${item.desc}" else ""}")
                                    is BankTxnItem.Transfer -> {
                                        val isIncome = item.toBank == bankName
                                        val tTitle = if (item.type == "c2b") "Cash to Bank" else if (item.type == "b2c") "Bank to Cash" else if (isIncome) "Transfer from ${item.fromBank}" else "Transfer to ${item.toBank}"
                                        Tuple5(Icons.Default.SwapHoriz, TransferBlueBg, PrimaryBlue, tTitle, "${item.dateStr}${if (item.note.isNotEmpty()) " • ${item.note}" else ""}")
                                    }
                                }

                                Box(
                                    modifier = Modifier.size(34.dp).clip(CircleShape).background(bg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(iconVector, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(title, fontWeight = FontWeight.SemiBold, fontSize = AppTypography.sectionSize)
                                    Text(sub, fontSize = AppTypography.metaSize, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            val (amt, sign, amtColor) = when (item) {
                                is BankTxnItem.Sale -> Tuple3(item.paid, "+", IncomeGreen)
                                is BankTxnItem.Purchase -> Tuple3(item.paid, "-", ExpenseRed)
                                is BankTxnItem.Expense -> Tuple3(item.amt, "-", WarningYellow)
                                is BankTxnItem.Transfer -> {
                                    val isIncome = item.toBank == bankName
                                    Tuple3(item.amt, if (isIncome) "+" else "-", if (isIncome) IncomeGreen else ExpenseRed)
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text("$sign${amt.formatIndianCurrency()}", fontWeight = FontWeight.Medium, fontSize = transactionAmtFontSize, color = amtColor)

                                var showMenu by remember { mutableStateOf(false) }
                                Box(
                                    modifier = Modifier.padding(start = 2.dp, end = 2.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    IconButton(
                                        onClick = { showMenu = true },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Default.MoreVert, contentDescription = null)
                                    }
                                    StyledDropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                        StyledMenuItem(
                                            text = "Delete",
                                            icon = Icons.Default.Delete,
                                            isDestructive = true,
                                            onClick = {
                                                showMenu = false
                                                when (item) {
                                                    is BankTxnItem.Sale -> onDeleteSale(item.id)
                                                    is BankTxnItem.Purchase -> onDeletePurchase(item.id)
                                                    is BankTxnItem.Expense -> onDeleteExpense(item.id)
                                                    is BankTxnItem.Transfer -> onDeleteTransfer(item.id)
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


