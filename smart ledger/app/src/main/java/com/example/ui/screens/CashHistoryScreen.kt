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

@Composable
fun CashHistoryScreen(
    viewModel: LedgerViewModel,
    onBack: () -> Unit,
    onOpenAdjustCashModal: () -> Unit,
    onDeleteAdjustment: (Long) -> Unit
) {
    val cashAdjustments by viewModel.cashAdjustments.collectAsState()
    val sales by viewModel.sales.collectAsState()
    val purchases by viewModel.purchases.collectAsState()
    val expenses by viewModel.expenses.collectAsState()
    val transfers by viewModel.transfers.collectAsState()
    val settings by viewModel.settings.collectAsState()

    val transactionAmtFontSize = settings.transactionAmtFontSize()

    val cashInHand = viewModel.getCashBalance()

    val sortedAdjustments = remember(cashAdjustments) {
        cashAdjustments.sortedWith(compareByDescending<CashAdjustmentEntity> { it.date }.thenByDescending { it.timestamp })
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Spacer(modifier = Modifier.height(4.dp))

        // Adjustments List
        if (sortedAdjustments.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No cash adjustments recorded", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = PaddingValues(bottom = 60.dp)
            ) {
                items(sortedAdjustments) { adj ->
                    val isAdd = adj.type == "ADD"
                    val (iconVector, bg, color, sign) = if (isAdd) {
                        Tuple4(Icons.Default.Add, IncomeGreenBg, IncomeGreen, "+")
                    } else {
                        Tuple4(Icons.Default.Remove, ExpenseRedBg, ExpenseRed, "-")
                    }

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
                                Box(
                                    modifier = Modifier.size(34.dp).clip(CircleShape).background(bg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(imageVector = iconVector, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(adj.reason, fontWeight = FontWeight.SemiBold, fontSize = AppTypography.sectionSize)
                                    Text("${adj.date} • Cash ${if (isAdd) "Added" else "Removed"}", fontSize = AppTypography.metaSize, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text("$sign${adj.amt.formatIndianCurrency()}", fontWeight = FontWeight.Medium, fontSize = transactionAmtFontSize, color = color)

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
                                                onDeleteAdjustment(adj.id)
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


