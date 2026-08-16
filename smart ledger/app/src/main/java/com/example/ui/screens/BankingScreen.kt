package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.example.ui.components.ClayButton
import com.example.ui.components.ClayCard
import com.example.ui.components.StyledDropdownMenu
import com.example.ui.components.StyledMenuDivider
import com.example.ui.components.StyledMenuItem
import com.example.ui.theme.*
import com.example.ui.util.*
import com.example.ui.viewmodel.LedgerViewModel

sealed class BankActivityItem {
    data class Sale(val party: String, val date: String, val bank: String, val paid: Double, val timestamp: Long) : BankActivityItem()
    data class Purchase(val party: String, val date: String, val bank: String, val paid: Double, val timestamp: Long) : BankActivityItem()
    data class Expense(val cat: String, val date: String, val bank: String, val amt: Double, val timestamp: Long) : BankActivityItem()
    data class Transfer(val desc: String, val date: String, val note: String, val amt: Double, val type: String, val timestamp: Long) : BankActivityItem()
    data class Adjustment(val bank: String, val type: String, val amt: Double, val reason: String, val date: String, val timestamp: Long) : BankActivityItem()

    val dateStr: String get() = when (this) {
        is Sale -> date
        is Purchase -> date
        is Expense -> date
        is Transfer -> date
        is Adjustment -> date
    }
    val time: Long get() = when (this) {
        is Sale -> timestamp
        is Purchase -> timestamp
        is Expense -> timestamp
        is Transfer -> timestamp
        is Adjustment -> timestamp
    }
}

@Composable
fun BankingScreen(
    viewModel: LedgerViewModel,
    onSelectBank: (BankEntity) -> Unit,
    onOpenAddBank: () -> Unit,
    onOpenEditBank: (BankEntity) -> Unit,
    onDeleteBank: (BankEntity) -> Unit,
    onOpenTransfer: () -> Unit,
    onNavigateToCashHistory: () -> Unit,
    onOpenAdjustCashModal: () -> Unit = {}
) {
    val banks by viewModel.banks.collectAsState()
    val sales by viewModel.sales.collectAsState()
    val purchases by viewModel.purchases.collectAsState()
    val expenses by viewModel.expenses.collectAsState()
    val transfers by viewModel.transfers.collectAsState()
    val bankAdjustments by viewModel.bankAdjustments.collectAsState()
    val cashAdjustments by viewModel.cashAdjustments.collectAsState()
    val settings by viewModel.settings.collectAsState()

    val topBarAmtFontSize = settings.topBarAmtFontSize()
    val bankAmtFontSize = settings.bankAmtFontSize()
    val transactionAmtFontSize = settings.transactionAmtFontSize()

    val totalBankBalance = viewModel.getTotalBankBalance()
    val cashInHand = viewModel.getCashBalance()

    val activities = remember(sales, purchases, expenses, transfers, bankAdjustments, cashAdjustments, settings, banks) {
        val list = mutableListOf<BankActivityItem>()
        sales.filter { it.mode == "Bank" }.forEach {
            list.add(BankActivityItem.Sale(it.party, it.date, it.bankName ?: "Bank", it.paid, it.timestamp))
        }
        purchases.filter { it.mode == "Bank" }.forEach {
            list.add(BankActivityItem.Purchase(it.party, it.date, it.bankName ?: "Bank", it.paid, it.timestamp))
        }
        expenses.filter { it.mode == "Bank" }.forEach {
            list.add(BankActivityItem.Expense(it.cat, it.date, it.bankName ?: "Bank", it.amt, it.timestamp))
        }
        transfers.forEach { t ->
            val desc = when (t.type) {
                "c2b" -> t.toBank ?: "Bank"
                "b2c" -> t.fromBank ?: "Bank"
                else -> "${t.fromBank ?: "Bank"} → ${t.toBank ?: "Bank"}"
            }
            list.add(BankActivityItem.Transfer(desc, t.date, t.note, t.amt, t.type, t.timestamp))
        }
        bankAdjustments.forEach { ba ->
            list.add(BankActivityItem.Adjustment(ba.bank, ba.type, ba.amt, ba.reason, ba.date, ba.timestamp))
        }
        list.sortedWith(compareByDescending<BankActivityItem> { it.dateStr }.thenByDescending { it.time })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp)
    ) {
        // Fixed Summary Cards (BANKS TOTAL BAL & CASH IN HAND)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // BANKS TOTAL BAL Card
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                ) {
                    // Left Blue Indicator Bar
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(
                                PrimaryBlue,
                                shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp)
                            )
                            .align(Alignment.CenterStart)
                    )

                    // Top Right Faint Bank Building Icon
                    Icon(
                        imageVector = Icons.Default.AccountBalance,
                        contentDescription = null,
                        tint = Color(0xFFDBEAFE),
                        modifier = Modifier
                            .padding(top = 6.dp, end = 6.dp)
                            .size(32.dp)
                            .align(Alignment.TopEnd)
                    )

                    // Content
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 10.dp, top = 8.dp, end = 4.dp)
                    ) {
                        Text(
                            text = "BANKS TOTAL BAL",
                            fontSize = AppTypography.metaSize,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF64748B),
                            letterSpacing = 0.2.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = totalBankBalance.formatIndianCurrency(),
                            fontSize = AppTypography.heroSize,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A),
                            maxLines = 1
                        )
                    }
                }
            }

            // CASH IN HAND Card
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onNavigateToCashHistory() },
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                ) {
                    // Left Amber Indicator Bar
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(
                                Color(0xFFEAB308),
                                shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp)
                            )
                            .align(Alignment.CenterStart)
                    )

                    // Top Right Rupee Circle Badge
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp, end = 6.dp)
                            .size(32.dp)
                            .align(Alignment.TopEnd)
                            .clip(CircleShape)
                            .background(Color(0xFFFFFBEB))
                            .border(1.dp, Color(0xFFFEF3C7), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "₹",
                            fontSize = AppTypography.cardSize,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF59E0B).copy(alpha = 0.35f)
                        )
                    }

                    // Content
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 10.dp, top = 8.dp, end = 4.dp)
                    ) {
                        Text(
                            text = "CASH IN HAND",
                            fontSize = AppTypography.metaSize,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF64748B),
                            letterSpacing = 0.2.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = cashInHand.formatIndianCurrency(),
                            fontSize = AppTypography.heroSize,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Scrollable Content Below Top Summary Cards
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
            contentPadding = PaddingValues(top = 2.dp, bottom = 60.dp)
        ) {

        // Section Header: Your Banks
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Home,
                        contentDescription = null,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "YOUR BANKS",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = AppTypography.metaSize,
                        color = Color(0xFF0F172A),
                        letterSpacing = 0.5.sp
                    )
                }

                Text(
                    text = "Adjust Cash",
                    fontSize = AppTypography.metaSize,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryBlue,
                    modifier = Modifier
                        .clickable { onOpenAdjustCashModal() }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }

        // Bank Items
        if (banks.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    shadowElevation = 1.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No banks added yet",
                            color = Color(0xFF64748B),
                            fontSize = AppTypography.cardSize,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        } else {
            items(banks) { b ->
                val bal = viewModel.getBankBalance(b.name)
                ClayCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    elevation = 3.dp,
                    padding = PaddingValues(start = 6.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                    onClick = { onSelectBank(b) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier.size(38.dp).clip(CircleShape).background(TransferBlueBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = b.name.take(1).uppercase(),
                                    fontWeight = FontWeight.Black,
                                    fontSize = AppTypography.itemSize,
                                    color = PrimaryBlue
                                )
                            }
                            Column {
                                Text(b.name, fontWeight = FontWeight.SemiBold, fontSize = AppTypography.cardSize)
                                Text(b.accountType, fontSize = AppTypography.metaSize, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                text = bal.formatIndianCurrency(),
                                fontWeight = FontWeight.Bold,
                                fontSize = AppTypography.cardSize,
                                color = if (bal >= 0) IncomeGreen else ExpenseRed
                            )

                            var showMenu by remember { mutableStateOf(false) }
                            Box(
                                modifier = Modifier.padding(start = 2.dp, end = 2.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                IconButton(
                                    onClick = { showMenu = true },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.MoreVert, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                StyledDropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                    StyledMenuItem(
                                        text = "Adjust / Edit Bank",
                                        icon = Icons.Default.Tune,
                                        iconTint = PrimaryBlue,
                                        onClick = { showMenu = false; onOpenEditBank(b) }
                                    )
                                    StyledMenuDivider()
                                    StyledMenuItem(
                                        text = "Delete",
                                        icon = Icons.Default.Delete,
                                        isDestructive = true,
                                        onClick = { showMenu = false; onDeleteBank(b) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section Header: All Bank Activity
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Description,
                    contentDescription = null,
                    tint = Color(0xFF0F172A),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "ALL BANK ACTIVITY",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = AppTypography.metaSize,
                    color = Color(0xFF0F172A),
                    letterSpacing = 0.5.sp
                )
            }
        }

        // Activity List
        if (activities.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    shadowElevation = 1.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No recent activity",
                            color = Color(0xFF64748B),
                            fontSize = AppTypography.cardSize,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        } else {
            items(activities) { act ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, top = 6.dp, bottom = 6.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            val (iconVector, bg, color, title, sub, sign, amtColor) = when (act) {
                                is BankActivityItem.Sale -> Tuple7(Icons.Default.CallReceived, IncomeGreenBg, IncomeGreen, act.party, "${act.dateStr} • ${act.bank}", "+", IncomeGreen)
                                is BankActivityItem.Purchase -> Tuple7(Icons.Default.CallMade, ExpenseRedBg, ExpenseRed, act.party, "${act.dateStr} • ${act.bank}", "-", ExpenseRed)
                                is BankActivityItem.Expense -> Tuple7(Icons.Default.ReceiptLong, WarningYellowBg, WarningYellow, act.cat, "${act.dateStr} • ${act.bank}", "-", WarningYellow)
                                is BankActivityItem.Transfer -> {
                                    val (tIcon, tColor, signStr, cColor) = when (act.type) {
                                        "c2b" -> Tuple4(Icons.Default.CallReceived, IncomeGreen, "+", IncomeGreen)
                                        "b2c" -> Tuple4(Icons.Default.CallMade, ExpenseRed, "-", ExpenseRed)
                                        else -> Tuple4(Icons.Default.SwapHoriz, PrimaryBlue, "", PrimaryBlue)
                                    }
                                    Tuple7(tIcon, TransferBlueBg, tColor, act.desc, "${act.dateStr}${if (act.note.isNotEmpty()) " • ${act.note}" else ""}", signStr, cColor)
                                }
                                is BankActivityItem.Adjustment -> {
                                    val isAdd = act.type == "ADD"
                                    Tuple7(Icons.Default.Tune, if (isAdd) IncomeGreenBg else ExpenseRedBg, if (isAdd) IncomeGreen else ExpenseRed, "Adjustment • ${act.bank}", "${act.dateStr} • ${act.reason}", if (isAdd) "+" else "-", if (isAdd) IncomeGreen else ExpenseRed)
                                }
                            }

                            Box(
                                modifier = Modifier.size(34.dp).clip(CircleShape).background(bg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(iconVector, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, fontWeight = FontWeight.SemiBold, fontSize = AppTypography.cardSize)
                                Text(sub, fontSize = AppTypography.metaSize, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        val amt = when (act) {
                            is BankActivityItem.Sale -> act.paid
                            is BankActivityItem.Purchase -> act.paid
                            is BankActivityItem.Expense -> act.amt
                            is BankActivityItem.Transfer -> act.amt
                            is BankActivityItem.Adjustment -> act.amt
                        }

                        val amtSign = when (act) {
                            is BankActivityItem.Sale -> "+"
                            is BankActivityItem.Purchase -> "-"
                            is BankActivityItem.Expense -> "-"
                            is BankActivityItem.Transfer -> if (act.type == "c2b") "+" else if (act.type == "b2c") "-" else ""
                            is BankActivityItem.Adjustment -> if (act.type == "ADD") "+" else "-"
                        }

                        val amtColor = when (act) {
                            is BankActivityItem.Sale -> IncomeGreen
                            is BankActivityItem.Purchase -> ExpenseRed
                            is BankActivityItem.Expense -> WarningYellow
                            is BankActivityItem.Transfer -> if (act.type == "c2b") IncomeGreen else if (act.type == "b2c") ExpenseRed else PrimaryBlue
                            is BankActivityItem.Adjustment -> if (act.type == "ADD") IncomeGreen else ExpenseRed
                        }

                        Text("$amtSign${amt.formatIndianCurrency()}", fontWeight = FontWeight.Medium, fontSize = transactionAmtFontSize, color = amtColor)
                    }
                }
            }
        }
    }
}
}


