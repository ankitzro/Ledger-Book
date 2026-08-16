package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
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
import com.example.data.model.PartyEntity
import com.example.ui.components.ClayCard
import com.example.ui.components.StyledDropdownMenu
import com.example.ui.components.StyledMenuDivider
import com.example.ui.components.StyledMenuItem
import com.example.ui.dialogs.Base64Image
import com.example.ui.dialogs.ImageViewerDialog
import com.example.ui.theme.*
import com.example.ui.util.*
import com.example.ui.viewmodel.LedgerViewModel

@Composable
fun PartiesScreen(
    viewModel: LedgerViewModel,
    searchQuery: String,
    filterType: String? = null, // "RECEIVABLE" or "PAYABLE" or null
    onSelectParty: (PartyEntity) -> Unit,
    onEditParty: (PartyEntity) -> Unit,
    onDeleteParty: (PartyEntity) -> Unit,
    onOpenAddPartyDialog: () -> Unit
) {
    val parties by viewModel.parties.collectAsState()
    val sales by viewModel.sales.collectAsState()
    val purchases by viewModel.purchases.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current
    var previewImage by remember { mutableStateOf<String?>(null) }

    val partyBalFontSize = when (settings.partyBalanceFontSize) {
        "Small" -> 12.sp
        "Large" -> 18.sp
        "Extra Large" -> 20.sp
        else -> 16.sp
    }

    if (previewImage != null) {
        ImageViewerDialog(base64String = previewImage!!, onDismiss = { previewImage = null })
    }

    val filteredParties = remember(parties, searchQuery, filterType, sales, purchases) {
        parties.filter { p ->
            val matchesQuery = p.name.contains(searchQuery, ignoreCase = true) ||
                    (p.phone != null && p.phone.contains(searchQuery))
            val bal = viewModel.getPartyBalance(p.name)
            val matchesFilter = when (filterType) {
                "RECEIVABLE" -> bal < 0
                "PAYABLE" -> bal > 0
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (filteredParties.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (searchQuery.isNotEmpty()) "No parties match search" else "No parties added yet",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = AppTypography.inputSize,
                    fontWeight = FontWeight.Medium
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 60.dp)
            ) {
                items(filteredParties) { party ->
                    val balance = viewModel.getPartyBalance(party.name)
                    val isReceivable = balance < 0
                    val isPayable = balance > 0

                    ClayCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        elevation = 3.dp,
                        padding = PaddingValues(start = 6.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                        onClick = { onSelectParty(party) }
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
                                // Avatar
                                if (!party.image.isNullOrEmpty()) {
                                    Base64Image(
                                        base64String = party.image,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .clickable { previewImage = party.image }
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(TransferBlueBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = party.name.take(1).uppercase(),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = AppTypography.itemSize,
                                            color = PrimaryBlue
                                        )
                                    }
                                }

                                Column {
                                    Text(
                                        text = party.name,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = AppTypography.cardSize,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (!party.phone.isNullOrEmpty()) {
                                        val cleanPhone = party.phone.replace(Regex("\\D"), "")
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier.clickable {
                                                if (cleanPhone.isNotEmpty()) {
                                                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone"))
                                                    context.startActivity(intent)
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Call,
                                                contentDescription = "Call ${party.name}",
                                                tint = PrimaryBlue,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = party.phone,
                                                fontSize = AppTypography.metaSize,
                                                fontWeight = FontWeight.SemiBold,
                                                color = PrimaryBlue
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End
                            ) {
                                val (balText, balColor) = when {
                                    isReceivable -> Pair("-${Math.abs(balance).formatIndianCurrency()}", ExpenseRed)
                                    isPayable -> Pair("+${balance.formatIndianCurrency()}", IncomeGreen)
                                    else -> Pair("₹0", MaterialTheme.colorScheme.onSurfaceVariant)
                                }

                                Text(
                                    text = balText,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = partyBalFontSize,
                                    color = balColor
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
                                        Icon(Icons.Default.MoreVert, contentDescription = "Menu", modifier = Modifier.size(18.dp))
                                    }
                                    StyledDropdownMenu(
                                        expanded = showMenu,
                                        onDismissRequest = { showMenu = false }
                                    ) {
                                        StyledMenuItem(
                                            text = "Edit",
                                            icon = Icons.Default.Edit,
                                            iconTint = PrimaryBlue,
                                            onClick = {
                                                showMenu = false
                                                onEditParty(party)
                                            }
                                        )
                                        StyledMenuDivider()
                                        StyledMenuItem(
                                            text = "Delete",
                                            icon = Icons.Default.Delete,
                                            isDestructive = true,
                                            onClick = {
                                                showMenu = false
                                                onDeleteParty(party)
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
