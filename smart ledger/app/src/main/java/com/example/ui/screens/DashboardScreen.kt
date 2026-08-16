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
import com.example.ui.theme.*
import com.example.ui.util.*
import com.example.ui.viewmodel.LedgerViewModel

sealed class RecentActivityItem {
    data class Sale(val data: SalesTransactionEntity) : RecentActivityItem()
    data class Purchase(val data: PurchaseTransactionEntity) : RecentActivityItem()
    data class Expense(val data: ExpenseTransactionEntity) : RecentActivityItem()

    val date: String get() = when (this) {
        is Sale -> data.date
        is Purchase -> data.date
        is Expense -> data.date
    }
    val timestamp: Long get() = when (this) {
        is Sale -> data.timestamp
        is Purchase -> data.timestamp
        is Expense -> data.timestamp
    }
}

@Composable
fun DashboardScreen(
    viewModel: LedgerViewModel,
    onNavigateToPartyFilter: (String) -> Unit,
    onOpenTransactionModal: (String) -> Unit
) {
    val sales by viewModel.sales.collectAsState()
    val purchases by viewModel.purchases.collectAsState()
    val expenses by viewModel.expenses.collectAsState()
    val settings by viewModel.settings.collectAsState()

    val transactionAmtFontSize = settings.transactionAmtFontSize()

    var isHistoryExpanded by remember { mutableStateOf(false) }

    val receivable = viewModel.getReceivableTotal()
    val payable = viewModel.getPayableTotal()

    val allRecentItems = remember(sales, purchases, expenses) {
        val list = mutableListOf<RecentActivityItem>()
        sales.forEach { list.add(RecentActivityItem.Sale(it)) }
        purchases.forEach { list.add(RecentActivityItem.Purchase(it)) }
        expenses.forEach { list.add(RecentActivityItem.Expense(it)) }
        list.sortedWith(compareByDescending<RecentActivityItem> { it.date }.thenByDescending { it.timestamp })
    }

    val displayedItems = if (isHistoryExpanded) allRecentItems.take(50) else allRecentItems.take(5)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp)
    ) {
        // Summary Cards (Receivable & Payable)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Receivable Card
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onNavigateToPartyFilter("RECEIVABLE") },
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
                    // Left Green Indicator Bar
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(
                                IncomeGreen,
                                shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp)
                            )
                            .align(Alignment.CenterStart)
                    )

                    // Right Circular Badge with Rupee + Down Arrow (₹↓) - Watermarked
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp, end = 6.dp)
                            .size(32.dp)
                            .align(Alignment.TopEnd)
                            .clip(CircleShape)
                            .background(Color(0xFFECFDF5))
                            .border(1.dp, Color(0xFFA7F3D0).copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "₹",
                                fontSize = AppTypography.cardSize,
                                fontWeight = FontWeight.Bold,
                                color = IncomeGreen.copy(alpha = 0.35f)
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDownward,
                                contentDescription = null,
                                tint = IncomeGreen.copy(alpha = 0.35f),
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }

                    // Card Content
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 10.dp, top = 8.dp, end = 4.dp)
                    ) {
                        Text(
                            text = "RECEIVABLE",
                            fontSize = AppTypography.metaSize,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF64748B),
                            letterSpacing = 0.2.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = receivable.formatIndianCurrency(),
                            fontSize = AppTypography.heroSize,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A),
                            maxLines = 1
                        )
                    }
                }
            }

            // Payable Card
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onNavigateToPartyFilter("PAYABLE") },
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
                    // Left Red Indicator Bar
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(
                                ExpenseRed,
                                shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp)
                            )
                            .align(Alignment.CenterStart)
                    )

                    // Right Circular Badge with Rupee + Up Arrow (₹↑) - Watermarked
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp, end = 6.dp)
                            .size(32.dp)
                            .align(Alignment.TopEnd)
                            .clip(CircleShape)
                            .background(Color(0xFFFEF2F2))
                            .border(1.dp, Color(0xFFFECACA).copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "₹",
                                fontSize = AppTypography.cardSize,
                                fontWeight = FontWeight.Bold,
                                color = ExpenseRed.copy(alpha = 0.35f)
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowUpward,
                                contentDescription = null,
                                tint = ExpenseRed.copy(alpha = 0.35f),
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }

                    // Card Content
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 10.dp, top = 8.dp, end = 4.dp)
                    ) {
                        Text(
                            text = "PAYABLE",
                            fontSize = AppTypography.metaSize,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF64748B),
                            letterSpacing = 0.2.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = payable.formatIndianCurrency(),
                            fontSize = AppTypography.heroSize,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Quick Actions Row (Floating Round Circular Buttons - Compact)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Quick Pay In Button
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .size(48.dp)
                    .clickable { onOpenTransactionModal("Pay In") },
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFECFDF5)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowDownward,
                            contentDescription = "Pay In",
                            tint = IncomeGreen,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "IN",
                        fontSize = AppTypography.metaSize,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF0F172A)
                    )
                }
            }

            // Quick Pay Out Button
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .size(48.dp)
                    .clickable { onOpenTransactionModal("Pay Out") },
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFEF2F2)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowUpward,
                            contentDescription = "Pay Out",
                            tint = ExpenseRed,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "OUT",
                        fontSize = AppTypography.metaSize,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF0F172A)
                    )
                }
            }

            // Quick Expense Button
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .size(48.dp)
                    .clickable { onOpenTransactionModal("Expense") },
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFFFBEB)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = "Expense",
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "EXP",
                        fontSize = AppTypography.metaSize,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF0F172A)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Recent Activity Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "RECENT ACTIVITY",
                    fontSize = AppTypography.metaSize,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0F172A),
                    letterSpacing = 0.5.sp
                )
            }
            IconButton(
                onClick = { isHistoryExpanded = !isHistoryExpanded },
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = if (isHistoryExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "History Toggle",
                    tint = PrimaryBlue,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Activity List
        if (displayedItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No recent transactions",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = AppTypography.cardSize
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 60.dp)
            ) {
                items(displayedItems) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.8f)),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 8.dp, top = 6.dp, bottom = 6.dp, end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val (iconVector, iconBg, iconColor, title, sub) = when (item) {
                                is RecentActivityItem.Sale -> Tuple5(
                                    Icons.Default.CallReceived, IncomeGreenBg, IncomeGreen, item.data.party,
                                    "${item.data.date} • ${item.data.mode}${if (item.data.desc.isNotEmpty()) " • ${item.data.desc}" else ""}"
                                )
                                is RecentActivityItem.Purchase -> Tuple5(
                                    Icons.Default.CallMade, ExpenseRedBg, ExpenseRed, item.data.party,
                                    "${item.data.date} • ${item.data.mode}${if (item.data.desc.isNotEmpty()) " • ${item.data.desc}" else ""}"
                                )
                                is RecentActivityItem.Expense -> Tuple5(
                                    Icons.Default.ReceiptLong, WarningYellowBg, WarningYellow, item.data.cat,
                                    "${item.data.date} • ${item.data.mode}${if (item.data.desc.isNotEmpty()) " • ${item.data.desc}" else ""}"
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {

                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(iconBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = iconVector,
                                        contentDescription = null,
                                        tint = iconColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = title,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = AppTypography.cardSize,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = sub,
                                        fontSize = AppTypography.metaSize,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            val amt = when (item) {
                                is RecentActivityItem.Sale -> item.data.paid
                                is RecentActivityItem.Purchase -> item.data.paid
                                is RecentActivityItem.Expense -> item.data.amt
                            }

                            val amtSign = when (item) {
                                is RecentActivityItem.Sale -> "+"
                                else -> "-"
                            }

                            val amtColor = when (item) {
                                is RecentActivityItem.Sale -> IncomeGreen
                                is RecentActivityItem.Purchase -> ExpenseRed
                                is RecentActivityItem.Expense -> WarningYellow
                            }

                            Text(
                                text = "$amtSign${amt.formatIndianCurrency()}",
                                fontWeight = FontWeight.Medium,
                                fontSize = transactionAmtFontSize,
                                color = amtColor
                            )
                        }
                    }
                }
            }
        }
    }
}
