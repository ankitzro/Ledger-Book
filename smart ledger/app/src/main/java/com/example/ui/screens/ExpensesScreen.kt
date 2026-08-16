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
import com.example.data.model.CategoryEntity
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
fun ExpensesScreen(
    viewModel: LedgerViewModel,
    searchQuery: String,
    onSelectCategory: (CategoryEntity) -> Unit,
    onEditCategory: (CategoryEntity) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onOpenAddCategoryDialog: () -> Unit
) {
    val categories by viewModel.categories.collectAsState()
    val expenses by viewModel.expenses.collectAsState()
    val settings by viewModel.settings.collectAsState()
    var previewImage by remember { mutableStateOf<String?>(null) }

    val expenseAmtFontSize = when (settings.expenseAmountFontSize) {
        "Small" -> 12.sp
        "Large" -> 18.sp
        "Extra Large" -> 20.sp
        else -> 16.sp
    }

    if (previewImage != null) {
        ImageViewerDialog(base64String = previewImage!!, onDismiss = { previewImage = null })
    }

    val filteredCategories = remember(categories, searchQuery, expenses) {
        categories.filter { c ->
            c.name.contains(searchQuery, ignoreCase = true)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (filteredCategories.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (searchQuery.isNotEmpty()) "No categories match search" else "No expense categories added yet",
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
                items(filteredCategories) { cat ->
                    val totalSpent = viewModel.getCategoryExpenseTotal(cat.name)

                    ClayCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        elevation = 3.dp,
                        padding = PaddingValues(start = 6.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                        onClick = { onSelectCategory(cat) }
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
                                if (!cat.image.isNullOrEmpty()) {
                                    Base64Image(
                                        base64String = cat.image,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .clickable { previewImage = cat.image }
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(WarningYellowBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = cat.name.take(1).uppercase(),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = AppTypography.itemSize,
                                            color = WarningYellow
                                        )
                                    }
                                }

                                Text(
                                    text = cat.name,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = AppTypography.cardSize,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text(
                                    text = "-${totalSpent.formatIndianCurrency()}",
                                    fontWeight = FontWeight.Medium,
                                    fontSize = expenseAmtFontSize,
                                    color = WarningYellow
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
                                                onEditCategory(cat)
                                            }
                                        )
                                        StyledMenuDivider()
                                        StyledMenuItem(
                                            text = "Delete",
                                            icon = Icons.Default.Delete,
                                            isDestructive = true,
                                            onClick = {
                                                showMenu = false
                                                onDeleteCategory(cat)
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
