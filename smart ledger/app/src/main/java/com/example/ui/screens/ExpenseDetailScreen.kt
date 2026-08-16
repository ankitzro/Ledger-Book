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
import com.example.ui.theme.*
import com.example.ui.util.*
import com.example.ui.viewmodel.LedgerViewModel

@Composable
fun ExpenseDetailScreen(
    categoryName: String,
    viewModel: LedgerViewModel,
    onBack: () -> Unit,
    onOpenAddExpenseModal: (categoryName: String) -> Unit,
    onEditExpense: (id: Long, categoryName: String, amount: Double, date: String, desc: String, mode: String, bankName: String?) -> Unit,
    onDeleteExpense: (id: Long) -> Unit
) {
    val expenses by viewModel.expenses.collectAsState()
    val settings by viewModel.settings.collectAsState()

    val transactionAmtFontSize = settings.transactionAmtFontSize()

    val catExpenses = remember(expenses, categoryName) {
        expenses.filter { it.cat == categoryName }
            .sortedWith(compareByDescending<ExpenseTransactionEntity> { it.date }.thenByDescending { it.timestamp })
    }

    val totalSpent = viewModel.getCategoryExpenseTotal(categoryName)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Expense List
            if (catExpenses.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No expenses in this category", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(catExpenses) { exp ->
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
                                    Box(
                                        modifier = Modifier.size(34.dp).clip(CircleShape).background(WarningYellowBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(imageVector = Icons.Default.ReceiptLong, contentDescription = null, tint = WarningYellow, modifier = Modifier.size(18.dp))
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        if (exp.desc.isNotBlank()) {
                                            Text(text = exp.desc, fontWeight = FontWeight.SemiBold, fontSize = AppTypography.cardSize)
                                        }
                                        Text(text = "${exp.date} • ${exp.mode}", fontSize = AppTypography.metaSize, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Text(text = "-${exp.amt.formatIndianCurrency()}", fontWeight = FontWeight.Medium, fontSize = transactionAmtFontSize, color = WarningYellow)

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
                                                    onEditExpense(exp.id, categoryName, exp.amt, exp.date, exp.desc, exp.mode, exp.bankName)
                                                }
                                            )
                                            StyledMenuDivider()
                                            StyledMenuItem(
                                                text = "Delete",
                                                icon = Icons.Default.Delete,
                                                isDestructive = true,
                                                onClick = {
                                                    showMenu = false
                                                    onDeleteExpense(exp.id)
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
