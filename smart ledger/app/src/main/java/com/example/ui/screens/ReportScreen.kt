package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.components.StyledDropdownMenu
import com.example.ui.components.StyledMenuItem
import com.example.ui.components.StyledMenuDivider
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.core.content.FileProvider
import com.example.data.model.*
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayChip
import com.example.ui.components.WhatsAppIcon
import com.example.ui.theme.*
import com.example.ui.util.*
import com.example.ui.viewmodel.LedgerViewModel
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

sealed class ReportItem {
    data class Entry(
        val title: String,
        val sub: String,
        val amount: Double,
        val type: String, // "in" or "out"
        val context: String, // "party", "expense", "transfer", "adjustment"
        val date: String,
        val timestamp: Long
    ) : ReportItem()
}

@Composable
fun ReportScreen(
    viewModel: LedgerViewModel,
    onRequestPdfExport: Boolean = false,
    onPdfExportDone: () -> Unit = {},
    onRequestWhatsappShare: Boolean = false,
    onWhatsappShareDone: () -> Unit = {}
) {
    val context = LocalContext.current

    val parties by viewModel.parties.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val banks by viewModel.banks.collectAsState()
    val sales by viewModel.sales.collectAsState()
    val purchases by viewModel.purchases.collectAsState()
    val expenses by viewModel.expenses.collectAsState()
    val transfers by viewModel.transfers.collectAsState()
    val bankAdjustments by viewModel.bankAdjustments.collectAsState()
    val cashAdjustments by viewModel.cashAdjustments.collectAsState()
    val settings by viewModel.settings.collectAsState()

    val transactionAmtFontSize = settings.transactionAmtFontSize()

    var reportCategory by remember { mutableStateOf("party") } // "party", "expense", "banking"
    var dateFilter by remember { mutableStateOf("daily") } // "daily", "monthly", "custom"

    val todayStr = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date()) }
    var fromDate by remember { mutableStateOf(todayStr) }
    var toDate by remember { mutableStateOf(todayStr) }

    var selectedFilterValue by remember { mutableStateOf("all") }

    // Calculate Date Range
    val (startDate, endDate) = remember(dateFilter, fromDate, toDate, todayStr) {
        val cal = Calendar.getInstance()
        when (dateFilter) {
            "daily" -> Pair(todayStr, todayStr)
            "monthly" -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val firstDay = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(cal.time)
                cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
                val lastDay = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(cal.time)
                Pair(firstDay, lastDay)
            }
            else -> Pair(fromDate, toDate)
        }
    }

    // Filtered Report Items
    val reportItems = remember(reportCategory, startDate, endDate, selectedFilterValue, sales, purchases, expenses, transfers, bankAdjustments) {
        val list = mutableListOf<ReportItem.Entry>()

        if (reportCategory == "party") {
            sales.filter { isDateInRange(it.date, startDate, endDate) && (selectedFilterValue == "all" || it.party == selectedFilterValue) }
                .forEach { list.add(ReportItem.Entry(it.party, it.mode, it.paid, "in", "party", it.date, it.timestamp)) }
            purchases.filter { isDateInRange(it.date, startDate, endDate) && (selectedFilterValue == "all" || it.party == selectedFilterValue) }
                .forEach { list.add(ReportItem.Entry(it.party, it.mode, it.paid, "out", "party", it.date, it.timestamp)) }
        } else if (reportCategory == "expense") {
            expenses.filter { isDateInRange(it.date, startDate, endDate) && (selectedFilterValue == "all" || it.cat == selectedFilterValue) }
                .forEach { list.add(ReportItem.Entry(it.cat, it.mode, it.amt, "out", "expense", it.date, it.timestamp)) }
        } else if (reportCategory == "banking") {
            sales.filter { it.mode == "Bank" && isDateInRange(it.date, startDate, endDate) && (selectedFilterValue == "all" || it.bankName == selectedFilterValue) }
                .forEach { list.add(ReportItem.Entry("${it.party} (${it.bankName ?: "Bank"})", "Bank", it.paid, "in", "party", it.date, it.timestamp)) }
            purchases.filter { it.mode == "Bank" && isDateInRange(it.date, startDate, endDate) && (selectedFilterValue == "all" || it.bankName == selectedFilterValue) }
                .forEach { list.add(ReportItem.Entry("${it.party} (${it.bankName ?: "Bank"})", "Bank", it.paid, "out", "party", it.date, it.timestamp)) }
            expenses.filter { it.mode == "Bank" && isDateInRange(it.date, startDate, endDate) && (selectedFilterValue == "all" || it.bankName == selectedFilterValue) }
                .forEach { list.add(ReportItem.Entry("${it.cat} (${it.bankName ?: "Bank"})", "Bank", it.amt, "out", "expense", it.date, it.timestamp)) }
            transfers.filter { isDateInRange(it.date, startDate, endDate) }.forEach { t ->
                if (t.type == "c2b" && (selectedFilterValue == "all" || t.toBank == selectedFilterValue)) {
                    list.add(ReportItem.Entry("Deposit to ${t.toBank}", "Cash to Bank", t.amt, "in", "transfer", t.date, t.timestamp))
                } else if (t.type == "b2c" && (selectedFilterValue == "all" || t.fromBank == selectedFilterValue)) {
                    list.add(ReportItem.Entry("Withdrawal from ${t.fromBank}", "Bank to Cash", t.amt, "out", "transfer", t.date, t.timestamp))
                } else if (t.type == "b2b") {
                    if (selectedFilterValue == "all" || t.fromBank == selectedFilterValue) {
                        list.add(ReportItem.Entry("Transfer to ${t.toBank}", t.fromBank ?: "Bank", t.amt, "out", "transfer", t.date, t.timestamp))
                    }
                    if (selectedFilterValue == "all" || t.toBank == selectedFilterValue) {
                        list.add(ReportItem.Entry("Transfer from ${t.fromBank}", t.toBank ?: "Bank", t.amt, "in", "transfer", t.date, t.timestamp))
                    }
                }
            }
            bankAdjustments.filter { isDateInRange(it.date, startDate, endDate) && (selectedFilterValue == "all" || it.bank == selectedFilterValue) }
                .forEach { ba ->
                    list.add(ReportItem.Entry(ba.reason.ifEmpty { "Adjustment" }, ba.bank, ba.amt, if (ba.type == "ADD") "in" else "out", "adjustment", ba.date, ba.timestamp))
                }
        }

        list.sortedWith(compareByDescending<ReportItem.Entry> { parseDateToMillis(it.date) }.thenByDescending { it.timestamp })
    }

    val totalIn = remember(reportItems) { reportItems.filter { it.type == "in" }.sumOf { it.amount } }
    val totalOut = remember(reportItems) { reportItems.filter { it.type == "out" }.sumOf { it.amount } }
    val netBalance = totalIn - totalOut

    // Handle TopAppBar header button triggers
    LaunchedEffect(onRequestWhatsappShare) {
        if (onRequestWhatsappShare) {
            val bName = settings.businessName.ifEmpty { "SmartLedger" }
            val msg = """
                *$bName - Report Summary*
                -----------------------------------
                *Report Type:* ${reportCategory.replaceFirstChar { it.uppercase() }}
                *Filter:* $selectedFilterValue
                *Date Range:* $startDate to $endDate
                -----------------------------------
                *Total In:* ${totalIn.formatIndianCurrency()}
                *Total Out:* ${totalOut.formatIndianCurrency()}
                *Net Balance:* ${netBalance.formatIndianCurrency()}
                -----------------------------------
                _Generated via SmartLedger_
            """.trimIndent()

            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("https://wa.me/?text=${Uri.encode(msg)}")
            }
            try {
                context.startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(context, "WhatsApp not installed", Toast.LENGTH_SHORT).show()
            }
            onWhatsappShareDone()
        }
    }

    LaunchedEffect(onRequestPdfExport) {
        if (onRequestPdfExport) {
            generateAndSharePdfReport(
                context = context,
                businessName = settings.businessName.ifEmpty { "SmartLedger" },
                reportCategory = reportCategory,
                filterValue = selectedFilterValue,
                startDate = startDate,
                endDate = endDate,
                totalIn = totalIn,
                totalOut = totalOut,
                netBalance = netBalance,
                reportItems = reportItems
            )
            onPdfExportDone()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = 60.dp)
    ) {

        // Category Tabs (Party / Expense / Banking) - Slim with Logos
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Triple("party", "Party", Icons.Default.People),
                    Triple("expense", "Expense", Icons.Default.ReceiptLong),
                    Triple("banking", "Banking", Icons.Default.AccountBalance)
                ).forEach { (key, label, icon) ->
                    val isSelected = reportCategory == key
                    ClayChip(
                        selected = isSelected,
                        onClick = {
                            reportCategory = key
                            selectedFilterValue = "all"
                        },
                        label = label,
                        icon = icon,
                        modifier = Modifier.weight(1f),
                        selectedColor = PrimaryBlue
                    )
                }
            }
        }

        // Summary Cards (Total In, Total Out, Net Balance)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ClayCard(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), elevation = 2.dp, padding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) {
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Total In", fontSize = AppTypography.metaSize, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(totalIn.formatIndianCurrency(), fontSize = AppTypography.summarySize, fontWeight = FontWeight.Bold, color = IncomeGreen)
                    }
                }
                ClayCard(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), elevation = 2.dp, padding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) {
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Total Out", fontSize = AppTypography.metaSize, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(totalOut.formatIndianCurrency(), fontSize = AppTypography.summarySize, fontWeight = FontWeight.Bold, color = ExpenseRed)
                    }
                }
                ClayCard(modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), elevation = 2.dp, padding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) {
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Net Balance", fontSize = AppTypography.metaSize, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(netBalance.formatIndianCurrency(), fontSize = AppTypography.summarySize, fontWeight = FontWeight.Bold, color = if (netBalance >= 0) IncomeGreen else ExpenseRed)
                    }
                }
            }
        }

        // Side by Side Dropdown Filters: Date Filter & Item Filter (Party/Expense/Bank)
        item {
            val density = LocalDensity.current

            // Date Options
            val dateOptions = listOf(
                "daily" to "Daily (Today)",
                "monthly" to "Monthly (This Month)",
                "custom" to "Custom Date"
            )
            val selectedDateLabel = dateOptions.find { it.first == dateFilter }?.second ?: "Daily (Today)"
            var expandedDateFilter by remember { mutableStateOf(false) }
            var dateBoxSize by remember { mutableStateOf(Size.Zero) }

            // Item Options
            val filterOptions = remember(reportCategory, parties, categories, banks) {
                val opts = mutableListOf("all" to "All")
                when (reportCategory) {
                    "party" -> parties.forEach { opts.add(it.name to it.name) }
                    "expense" -> categories.forEach { opts.add(it.name to it.name) }
                    "banking" -> banks.forEach { opts.add(it.name to it.name) }
                }
                opts
            }
            var expandedItemFilter by remember { mutableStateOf(false) }
            var itemBoxSize by remember { mutableStateOf(Size.Zero) }

            val categoryTitle = when(reportCategory) {
                "party" -> "Party"
                "expense" -> "Expense"
                "banking" -> "Bank"
                else -> "Filter"
            }

            val categoryIcon = when(reportCategory) {
                "party" -> Icons.Default.Person
                "expense" -> Icons.Default.ReceiptLong
                "banking" -> Icons.Default.AccountBalance
                else -> Icons.Default.FilterList
            }

            val selectedItemLabel = filterOptions.find { it.first == selectedFilterValue }?.second ?: "All"

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Dropdown: Date Filter (Styled like user screenshot)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 4.dp)
                        .onGloballyPositioned { coordinates -> dateBoxSize = coordinates.size.toSize() }
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clickable { expandedDateFilter = true },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.2.dp, Color(0xFF3B82F6)),
                        color = Color.White
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = selectedDateLabel,
                                fontSize = AppTypography.cardSize,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF0F172A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Floating Top-Notch Label
                    Surface(
                        modifier = Modifier
                            .offset(x = 10.dp, y = (-7).dp)
                            .padding(horizontal = 3.dp),
                        color = Color.White
                    ) {
                        Text(
                            text = "Date Filter",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF2563EB)
                        )
                    }

                    StyledDropdownMenu(
                        expanded = expandedDateFilter,
                        onDismissRequest = { expandedDateFilter = false },
                        modifier = Modifier.width(with(density) { dateBoxSize.width.toDp() })
                    ) {
                        dateOptions.forEachIndexed { index, (key, label) ->
                            if (index > 0) {
                                StyledMenuDivider()
                            }
                            StyledMenuItem(
                                text = label,
                                onClick = {
                                    dateFilter = key
                                    expandedDateFilter = false
                                }
                            )
                        }
                    }
                }

                // Right Dropdown: Party / Expense / Bank Filter (Styled like user screenshot)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 4.dp)
                        .onGloballyPositioned { coordinates -> itemBoxSize = coordinates.size.toSize() }
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clickable { expandedItemFilter = true },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.2.dp, Color(0xFF3B82F6)),
                        color = Color.White
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = categoryIcon,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = selectedItemLabel,
                                fontSize = AppTypography.cardSize,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF0F172A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Floating Top-Notch Label
                    Surface(
                        modifier = Modifier
                            .offset(x = 10.dp, y = (-7).dp)
                            .padding(horizontal = 3.dp),
                        color = Color.White
                    ) {
                        Text(
                            text = "$categoryTitle Filter",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF2563EB)
                        )
                    }

                    StyledDropdownMenu(
                        expanded = expandedItemFilter,
                        onDismissRequest = { expandedItemFilter = false },
                        modifier = Modifier.width(with(density) { itemBoxSize.width.toDp() })
                    ) {
                        filterOptions.forEachIndexed { index, (key, label) ->
                            if (index > 0) {
                                StyledMenuDivider()
                            }
                            StyledMenuItem(
                                text = label,
                                onClick = {
                                    selectedFilterValue = key
                                    expandedItemFilter = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // Custom Date Range Inputs
        if (dateFilter == "custom") {
            item {
                val context = LocalContext.current
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = fromDate,
                        onValueChange = { input -> if (input.all { it.isDigit() || it == '/' || it == '-' }) fromDate = input },
                        label = { Text("From Date") },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = AppTypography.inputSize, fontWeight = FontWeight.Normal),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        trailingIcon = {
                            IconButton(
                                onClick = { com.example.ui.dialogs.showDatePickerDialog(context, fromDate) { fromDate = it } }
                            ) {
                                Icon(imageVector = Icons.Default.CalendarMonth, contentDescription = "Pick From Date", tint = PrimaryBlue)
                            }
                        }
                    )
                    OutlinedTextField(
                        value = toDate,
                        onValueChange = { input -> if (input.all { it.isDigit() || it == '/' || it == '-' }) toDate = input },
                        label = { Text("To Date") },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = AppTypography.inputSize, fontWeight = FontWeight.Normal),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        trailingIcon = {
                            IconButton(
                                onClick = { com.example.ui.dialogs.showDatePickerDialog(context, toDate) { toDate = it } }
                            ) {
                                Icon(imageVector = Icons.Default.CalendarMonth, contentDescription = "Pick To Date", tint = PrimaryBlue)
                            }
                        }
                    )
                }
            }
        }

        // Transactions List
        item {
            Text("TRANSACTIONS (${reportItems.size})", fontSize = AppTypography.metaSize, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (reportItems.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    Text("No transactions found for selected filters", fontSize = AppTypography.inputSize, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(reportItems) { item ->
                ClayCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    elevation = 2.dp,
                    padding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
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
                            val isIn = item.type == "in"
                            val isExp = item.context == "expense"
                            val (iconVector, bg, color) = when {
                                isExp -> Tuple3(Icons.Default.ReceiptLong, WarningYellowBg, WarningYellow)
                                isIn -> Tuple3(Icons.Default.CallReceived, IncomeGreenBg, IncomeGreen)
                                else -> Tuple3(Icons.Default.CallMade, ExpenseRedBg, ExpenseRed)
                            }

                            Box(
                                modifier = Modifier.size(34.dp).clip(CircleShape).background(bg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(imageVector = iconVector, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, fontWeight = FontWeight.SemiBold, fontSize = AppTypography.sectionSize)
                                Text("${item.date} • ${item.sub}", fontSize = AppTypography.metaSize, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        val sign = if (item.type == "in") "+" else "-"
                        val color = if (item.context == "expense") WarningYellow else if (item.type == "in") IncomeGreen else ExpenseRed

                        Text("$sign${item.amount.formatIndianCurrency()}", fontWeight = FontWeight.Medium, fontSize = transactionAmtFontSize, color = color)
                    }
                }
            }
        }
    }
}

fun generateAndSharePdfReport(
    context: Context,
    businessName: String,
    reportCategory: String,
    filterValue: String,
    startDate: String,
    endDate: String,
    totalIn: Double,
    totalOut: Double,
    netBalance: Double,
    reportItems: List<ReportItem.Entry>
) {
    try {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 page
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            textSize = 20f
            isFakeBoldText = true
            color = AndroidColor.BLACK
        }
        val subPaint = Paint().apply {
            textSize = 12f
            color = AndroidColor.DKGRAY
        }
        val boldPaint = Paint().apply {
            textSize = 12f
            isFakeBoldText = true
            color = AndroidColor.BLACK
        }
        val linePaint = Paint().apply {
            color = AndroidColor.LTGRAY
            strokeWidth = 1f
        }
        val itemPaint = Paint().apply {
            textSize = 11f
            color = AndroidColor.BLACK
        }

        var y = 45f
        canvas.drawText(businessName, 40f, y, titlePaint)
        y += 22f
        canvas.drawText("Report Type: ${reportCategory.replaceFirstChar { it.uppercase() }} | Filter: $filterValue", 40f, y, subPaint)
        y += 18f
        canvas.drawText("Date Range: $startDate to $endDate", 40f, y, subPaint)
        y += 20f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 25f

        canvas.drawText("Total In: ${totalIn.formatIndianCurrency()}", 40f, y, boldPaint)
        canvas.drawText("Total Out: ${totalOut.formatIndianCurrency()}", 220f, y, boldPaint)
        canvas.drawText("Net Balance: ${netBalance.formatIndianCurrency()}", 400f, y, boldPaint)
        y += 25f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 25f

        canvas.drawText("Transactions (${reportItems.size}):", 40f, y, boldPaint)
        y += 22f

        for (item in reportItems.take(35)) {
            if (y > 800f) break
            val sign = if (item.type == "in") "+" else "-"
            val titleText = if (item.title.length > 35) item.title.take(32) + "..." else item.title
            canvas.drawText("${item.date} - $titleText (${item.sub})", 40f, y, itemPaint)
            canvas.drawText("$sign ${item.amount.formatIndianCurrency()}", 460f, y, itemPaint)
            y += 20f
        }

        pdfDocument.finishPage(page)

        val file = File(context.cacheDir, "Report_${System.currentTimeMillis()}.pdf")
        val outputStream = FileOutputStream(file)
        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
        outputStream.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share PDF Report"))
    } catch (e: Exception) {
        e.printStackTrace()
        Toast.makeText(context, "Failed to generate PDF: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
    }
}

fun parseDateToMillis(dateStr: String): Long {
    if (dateStr.isBlank()) return 0L
    val parts = dateStr.split("/", "-")
    return try {
        val cal = Calendar.getInstance()
        cal.clear()
        if (parts.size == 3) {
            if (parts[0].length == 2 && parts[2].length == 4) { // dd/MM/yyyy
                val day = parts[0].toInt()
                val month = parts[1].toInt() - 1
                val year = parts[2].toInt()
                cal.set(year, month, day)
            } else if (parts[0].length == 4) { // yyyy-MM-dd
                val year = parts[0].toInt()
                val month = parts[1].toInt() - 1
                val day = parts[2].toInt()
                cal.set(year, month, day)
            }
        }
        cal.timeInMillis
    } catch (e: Exception) {
        0L
    }
}

fun isDateInRange(itemDateStr: String, startStr: String, endStr: String): Boolean {
    val itemMillis = parseDateToMillis(itemDateStr)
    val startMillis = parseDateToMillis(startStr)
    val endMillis = parseDateToMillis(endStr)
    if (itemMillis == 0L || startMillis == 0L || endMillis == 0L) return true
    return itemMillis in startMillis..endMillis
}



