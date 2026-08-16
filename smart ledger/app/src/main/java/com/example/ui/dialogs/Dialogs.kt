package com.example.ui.dialogs

import com.example.data.model.PartyEntity

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.components.StyledDropdownMenu
import com.example.ui.components.StyledMenuItem
import com.example.ui.components.StyledMenuDivider
import com.example.ui.theme.AppTypography
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.util.formatIndianCurrency
import com.example.ui.util.IndianAmountVisualTransformation
import com.example.ui.components.WhatsAppIcon
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.BankEntity
import com.example.data.model.WhatsappTemplateEntity
import com.example.ui.theme.*
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.*

// Scale bitmap to a safe dimension (max 600px) to prevent OOM / TransactionTooLarge crashes
fun scaleBitmap(bitmap: Bitmap, maxDimension: Int = 600): Bitmap {
    val width = bitmap.width
    val height = bitmap.height
    if (width <= maxDimension && height <= maxDimension) return bitmap
    val ratio = width.toFloat() / height.toFloat()
    val newWidth: Int
    val newHeight: Int
    if (width > height) {
        newWidth = maxDimension
        newHeight = (maxDimension / ratio).toInt().coerceAtLeast(1)
    } else {
        newHeight = maxDimension
        newWidth = (maxDimension * ratio).toInt().coerceAtLeast(1)
    }
    return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
}

// Decode Uri with inSampleSize scaling for memory-safe image loading from gallery
fun decodeAndScaleUri(context: android.content.Context, uri: Uri, maxDimension: Int = 600): Bitmap? {
    return try {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
        var sampleSize = 1
        var w = options.outWidth
        var h = options.outHeight
        while (w / 2 >= maxDimension || h / 2 >= maxDimension) {
            w /= 2
            h /= 2
            sampleSize *= 2
        }
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        }
    } catch (e: Throwable) {
        e.printStackTrace()
        null
    }
}

// Helper function to decode Base64 image string to ImageBitmap with crash protection
@Composable
fun Base64Image(
    base64String: String?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Crop
) {
    if (base64String.isNullOrBlank()) return
    val imageBitmap = remember(base64String) {
        try {
            val cleanString = if (base64String.contains(",")) base64String.substringAfter(",") else base64String
            val decodedBytes = Base64.decode(cleanString, Base64.DEFAULT)
            val options = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val bitmap = BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size, options)
            bitmap?.asImageBitmap()
        } catch (e: Throwable) {
            e.printStackTrace()
            null
        }
    }
    imageBitmap?.let {
        Image(
            bitmap = it,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    }
}

// Decode Base64 String to Bitmap
fun decodeBase64ToBitmap(base64String: String?): Bitmap? {
    if (base64String.isNullOrBlank()) return null
    return try {
        val cleanString = if (base64String.contains(",")) base64String.substringAfter(",") else base64String
        val decodedBytes = Base64.decode(cleanString, Base64.DEFAULT)
        val options = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size, options)
    } catch (e: Throwable) {
        e.printStackTrace()
        null
    }
}

// Convert Bitmap to Base64 String with compression and safe memory handling
fun bitmapToBase64(bitmap: Bitmap): String {
    return try {
        val scaled = scaleBitmap(bitmap, 600)
        val byteArrayOutputStream = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 70, byteArrayOutputStream)
        val byteArray = byteArrayOutputStream.toByteArray()
        Base64.encodeToString(byteArray, Base64.NO_WRAP)
    } catch (e: Throwable) {
        e.printStackTrace()
        ""
    }
}

fun capitalizeWords(input: String): String {
    if (input.isEmpty()) return ""
    return input.split(" ").joinToString(" ") { word ->
        if (word.isNotEmpty()) {
            word.substring(0, 1).uppercase(Locale.getDefault()) + word.substring(1)
        } else ""
    }
}

fun formatToDdMmYyyy(rawDate: String?): String {
    if (rawDate.isNullOrBlank()) {
        return SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
    }
    if (rawDate.contains("/") && rawDate.split("/").size == 3) {
        return rawDate
    }
    return try {
        val sdfIn = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val dateObj = sdfIn.parse(rawDate)
        if (dateObj != null) {
            SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(dateObj)
        } else rawDate
    } catch (e: Exception) {
        rawDate
    }
}

fun showDatePickerDialog(
    context: android.content.Context,
    currentDateStr: String,
    onDateSelected: (String) -> Unit
) {
    val calendar = Calendar.getInstance()
    val currentParts = currentDateStr.split("/", "-")
    var year = calendar.get(Calendar.YEAR)
    var month = calendar.get(Calendar.MONTH)
    var day = calendar.get(Calendar.DAY_OF_MONTH)

    if (currentParts.size == 3) {
        if (currentParts[0].length == 2 && currentParts[2].length == 4) { // dd/MM/yyyy
            val d = currentParts[0].toIntOrNull()
            val m = currentParts[1].toIntOrNull()
            val y = currentParts[2].toIntOrNull()
            if (d != null && m != null && y != null && m in 1..12) {
                day = d
                month = m - 1
                year = y
            }
        } else if (currentParts[0].length == 4) { // yyyy-MM-dd
            val y = currentParts[0].toIntOrNull()
            val m = currentParts[1].toIntOrNull()
            val d = currentParts[2].toIntOrNull()
            if (d != null && m != null && y != null && m in 1..12) {
                day = d
                month = m - 1
                year = y
            }
        }
    }

    android.app.DatePickerDialog(context, { _, y, m, d ->
        val formatted = String.format(Locale.getDefault(), "%02d/%02d/%04d", d, m + 1, y)
        onDateSelected(formatted)
    }, year, month, day).show()
}

// --- TRANSACTION DIALOG (Pay In / Pay Out / Expense) ---
@Composable
fun TransactionDialog(
    type: String, // "Pay In", "Pay Out", "Expense"
    prefillName: String = "",
    prefillAmount: Double = 0.0,
    idToEdit: Long? = null,
    initialDate: String? = null,
    initialDesc: String? = null,
    initialMode: String? = null,
    initialBankName: String? = null,
    banks: List<BankEntity>,
    partySuggestions: List<String>,
    categorySuggestions: List<String>,
    getBankBalance: (String) -> Double,
    getPartyBalance: (String) -> Double,
    getCategoryExpenseTotal: (String) -> Double = { 0.0 },
    onDismiss: () -> Unit,
    onAddNewParty: (() -> Unit)? = null,
    onSave: (name: String, date: String, desc: String, amount: Double, mode: String, bankName: String?, idToEdit: Long?) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(prefillName) }
    var date by remember {
        mutableStateOf(formatToDdMmYyyy(initialDate))
    }
    var desc by remember { mutableStateOf(initialDesc ?: "") }
    var showNoteField by remember { mutableStateOf(initialDesc?.isNotEmpty() == true) }
    var amountText by remember { mutableStateOf(if (prefillAmount > 0) prefillAmount.toInt().toString() else "") }
    var payMode by remember { mutableStateOf(initialMode ?: "Cash") }
    var selectedBank by remember { mutableStateOf(initialBankName ?: (banks.firstOrNull()?.name ?: "")) }
    var isSuggestionsExpanded by remember { mutableStateOf(false) }

    val isExpense = type == "Expense"
    val suggestions = if (isExpense) categorySuggestions else partySuggestions
    val filteredSuggestions = remember(name, suggestions) {
        if (name.isBlank()) suggestions
        else suggestions.filter { it.contains(name, ignoreCase = true) }
    }

    val typeThemeColor = when (type) {
        "Pay In" -> IncomeGreen
        "Pay Out" -> ExpenseRed
        "Expense" -> ExpenseRed
        else -> PrimaryBlue
    }
    val typeBgColor = typeThemeColor.copy(alpha = 0.12f)
    val typeBorderColor = typeThemeColor.copy(alpha = 0.30f)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 6.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(typeThemeColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (type) {
                                    "Pay In" -> Icons.Default.ArrowDownward
                                    "Pay Out" -> Icons.Default.ArrowUpward
                                    else -> Icons.Default.ReceiptLong
                                },
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = type,
                                fontSize = AppTypography.dialogTitleSize,
                                fontWeight = FontWeight.ExtraBold,
                                color = typeThemeColor
                            )
                            Text(
                                text = if (isExpense) "Expense Entry" else "$type Entry",
                                fontSize = AppTypography.metaSize,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Real-time Party Balance Preview
                    if (!isExpense && name.isNotBlank() && suggestions.contains(name)) {
                        val currentBalance = getPartyBalance(name)
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        val previewBalance = when (type) {
                            "Pay In" -> currentBalance + amt
                            "Pay Out" -> currentBalance - amt
                            else -> currentBalance
                        }
                        val (label, text, color) = when {
                            previewBalance > 0 -> Triple("You'll Give", previewBalance.formatIndianCurrency(), IncomeGreen)
                            previewBalance < 0 -> Triple("You'll Get", Math.abs(previewBalance).formatIndianCurrency(), ExpenseRed)
                            else -> Triple("Balance", "Settled", MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Surface(
                            color = color.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (previewBalance == 0.0) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(0.dp)
                                ) {
                                    Text(
                                        text = text,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = color,
                                        lineHeight = 16.sp
                                    )
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = color,
                                        lineHeight = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Name input with autocomplete dropdown
                Box {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = capitalizeWords(it)
                            if (it.isNotBlank()) {
                                val matches = suggestions.any { s -> s.contains(it, ignoreCase = true) }
                                isSuggestionsExpanded = matches
                            } else {
                                isSuggestionsExpanded = false
                            }
                        },
                        label = { Text(if (isExpense) "Category Name*" else "Party Name*") },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
                        leadingIcon = {
                            Icon(
                                imageVector = if (isExpense) Icons.Default.Category else Icons.Default.Person,
                                contentDescription = null,
                                tint = typeThemeColor
                            )
                        },
                        trailingIcon = {
                            if (prefillName.isEmpty()) {
                                IconButton(onClick = { isSuggestionsExpanded = !isSuggestionsExpanded }) {
                                    Icon(
                                        imageVector = if (isSuggestionsExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                        contentDescription = "Toggle Suggestions",
                                        tint = typeThemeColor
                                    )
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        readOnly = prefillName.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (isSuggestionsExpanded && prefillName.isEmpty()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 68.dp),
                            shape = RoundedCornerShape(12.dp),
                            shadowElevation = 8.dp,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, typeThemeColor.copy(alpha = 0.3f))
                        ) {
                            Column {
                                // Header Row: Showing Parties | + Add New Party | Close
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(typeThemeColor.copy(alpha = 0.08f))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isExpense) "Showing Categories (${filteredSuggestions.size})" else "Showing Parties (${filteredSuggestions.size})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = typeThemeColor
                                    )
                                    if (onAddNewParty != null) {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable {
                                                    isSuggestionsExpanded = false
                                                    onAddNewParty()
                                                }
                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = null,
                                                tint = PrimaryBlue,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = if (isExpense) "Add New Category" else "Add New Party",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = PrimaryBlue
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = typeThemeColor.copy(alpha = 0.2f))

                                // Suggestions list
                                if (filteredSuggestions.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier.heightIn(max = 200.dp).verticalScroll(rememberScrollState())
                                    ) {
                                        filteredSuggestions.forEach { item ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        name = item
                                                        isSuggestionsExpanded = false
                                                    }
                                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = item,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                if (!isExpense) {
                                                    val bal = getPartyBalance(item)
                                                    if (bal != 0.0) {
                                                        Text(
                                                            text = if (bal > 0) "Give ₹${bal.toInt()}" else "Get ₹${Math.abs(bal.toInt())}",
                                                            fontSize = AppTypography.sectionSize,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (bal > 0) IncomeGreen else ExpenseRed
                                                        )
                                                    }
                                                } else {
                                                    val catTotal = getCategoryExpenseTotal(item)
                                                    if (catTotal > 0.0) {
                                                        Text(
                                                            text = "-${catTotal.formatIndianCurrency()}",
                                                            fontSize = AppTypography.sectionSize,
                                                            fontWeight = FontWeight.Bold,
                                                            color = ExpenseRed
                                                        )
                                                    }
                                                }
                                            }
                                            HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 1.dp)
                                        }
                                    }
                                } else {
                                    Text(
                                        text = if (isExpense) "No category found" else "No party found",
                                        modifier = Modifier.padding(14.dp),
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Date & Note Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { input -> if (input.all { it.isDigit() || it == '/' || it == '-' }) date = input },
                        label = { Text("Date (DD/MM/YYYY)*", fontSize = 12.sp) },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        trailingIcon = {
                            IconButton(onClick = { showDatePickerDialog(context, date) { date = it } }) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = "Pick Date",
                                    tint = typeThemeColor
                                )
                            }
                        }
                    )
                    IconButton(
                        onClick = { showNoteField = !showNoteField },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = if (showNoteField) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = "Add Note",
                            tint = if (showNoteField) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Note Field
                if (showNoteField) {
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = capitalizeWords(it) },
                        label = { Text("Note / Remarks") },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                // Amount & Pay Mode
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                        placeholder = { Text("0.0") },
                        visualTransformation = IndianAmountVisualTransformation(),
                        label = { Text("Amount (₹)*", fontWeight = FontWeight.Bold, color = typeThemeColor, fontSize = 12.sp) },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = AppTypography.inputSize, fontWeight = FontWeight.Bold, color = typeThemeColor),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedBorderColor = typeThemeColor,
                            unfocusedBorderColor = typeThemeColor.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    var expandedMode by remember { mutableStateOf(false) }
                    var modeBoxSize by remember { mutableStateOf(Size.Zero) }
                    val density = LocalDensity.current
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { coordinates -> modeBoxSize = coordinates.size.toSize() }
                    ) {
                        OutlinedTextField(
                            value = payMode,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Pay Mode*", fontSize = 12.sp) },
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
                            trailingIcon = {
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { expandedMode = true }
                        )
                        StyledDropdownMenu(
                            expanded = expandedMode,
                            onDismissRequest = { expandedMode = false },
                            modifier = Modifier.width(with(density) { modeBoxSize.width.toDp() })
                        ) {
                            StyledMenuItem(
                                text = "Cash",
                                onClick = { payMode = "Cash"; expandedMode = false },
                                icon = Icons.Default.Payments
                            )
                            StyledMenuDivider()
                            StyledMenuItem(
                                text = "Bank",
                                onClick = { payMode = "Bank"; expandedMode = false },
                                icon = Icons.Default.AccountBalance
                            )
                        }
                    }
                }

                // Bank Selector
                if (payMode == "Bank") {
                    var expandedBank by remember { mutableStateOf(false) }
                    var bankBoxSize by remember { mutableStateOf(Size.Zero) }
                    val density = LocalDensity.current
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coordinates -> bankBoxSize = coordinates.size.toSize() }
                    ) {
                        OutlinedTextField(
                            value = selectedBank,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Select Bank*", fontSize = 12.sp) },
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
                            trailingIcon = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(end = 6.dp)
                                ) {
                                    if (selectedBank.isNotEmpty()) {
                                        val bBal = getBankBalance(selectedBank)
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = PrimaryBlue.copy(alpha = 0.12f),
                                            border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.35f))
                                        ) {
                                            Text(
                                                text = "Bal: ₹${bBal.toInt()}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (bBal >= 0) PrimaryBlue else ExpenseRed,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { expandedBank = true }
                        )
                        StyledDropdownMenu(
                            expanded = expandedBank,
                            onDismissRequest = { expandedBank = false },
                            modifier = Modifier.width(with(density) { bankBoxSize.width.toDp() })
                        ) {
                            banks.forEachIndexed { index, b ->
                                if (index > 0) {
                                    StyledMenuDivider()
                                }
                                StyledMenuItem(
                                    text = "${b.name} (Bal: ₹${getBankBalance(b.name).toInt()})",
                                    onClick = { selectedBank = b.name; expandedBank = false },
                                    icon = Icons.Default.AccountBalance
                                )
                            }
                        }
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val amt = amountText.replace(",", "").toDoubleOrNull() ?: 0.0
                            onSave(name, date, desc, amt, payMode, if (payMode == "Bank") selectedBank else null, idToEdit)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

// --- ADD / EDIT PARTY OR CATEGORY DIALOG ---
@Composable
fun AddPartyDialog(
    isExpenseCategory: Boolean = false,
    initialName: String = "",
    initialPhone: String = "",
    initialImage: String? = null,
    existingSuggestions: List<String> = emptyList(),
    existingPartiesList: List<PartyEntity> = emptyList(),
    getPartyBalance: (String) -> Double = { 0.0 },
    getCategoryExpenseTotal: (String) -> Double = { 0.0 },
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String?, image: String?) -> Boolean
) {
    var name by remember { mutableStateOf(initialName) }
    var phone by remember { mutableStateOf(initialPhone) }
    var imageData by remember { mutableStateOf(initialImage) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var isSuggestionsExpanded by remember { mutableStateOf(false) }

    val filteredSuggestions = remember(name, existingSuggestions) {
        if (name.isBlank()) existingSuggestions
        else existingSuggestions.filter { it.contains(name, ignoreCase = true) }
    }

    val context = LocalContext.current
    var imageToCrop by remember { mutableStateOf<Bitmap?>(null) }

    // Image Picker launchers
    val galleryLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            try {
                val bitmap = decodeAndScaleUri(context, it, maxDimension = 1200)
                bitmap?.let { b -> imageToCrop = b }
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
        bitmap?.let { b -> imageToCrop = b }
    }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val contactUri: Uri? = result.data?.data
            if (contactUri != null) {
                try {
                    val projection = arrayOf(
                        ContactsContract.CommonDataKinds.Phone.NUMBER,
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
                    )
                    context.contentResolver.query(contactUri, projection, null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                            val nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)

                            val rawNumber = if (numberIndex >= 0) cursor.getString(numberIndex) else ""
                            val pickedName = if (nameIndex >= 0) cursor.getString(nameIndex) else ""

                            val digitsOnly = rawNumber.filter { it.isDigit() }
                            val cleanPhone = if (digitsOnly.length > 10) digitsOnly.takeLast(10) else digitsOnly

                            if (cleanPhone.isNotEmpty()) {
                                phone = cleanPhone
                            }
                            if (!pickedName.isNullOrBlank()) {
                                name = capitalizeWords(pickedName)
                            }
                        }
                    }
                } catch (e: Throwable) {
                    e.printStackTrace()
                }
            }
        }
    }

    var showImageSourceSheet by remember { mutableStateOf(false) }
    var showFullPreview by remember { mutableStateOf(false) }

    if (showFullPreview && !imageData.isNullOrEmpty()) {
        ImageViewerDialog(base64String = imageData!!, onDismiss = { showFullPreview = false })
    }

    if (imageToCrop != null) {
        ImageCropDialog(
            sourceBitmap = imageToCrop!!,
            onDismiss = { imageToCrop = null },
            onCropSuccess = { croppedBitmap ->
                imageData = bitmapToBase64(croppedBitmap)
                imageToCrop = null
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 6.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header with Image Avatar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initialName.isEmpty()) {
                            if (isExpenseCategory) "Add Category" else "Add Party"
                        } else {
                            if (isExpenseCategory) "Edit Category" else "Edit Party"
                        },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )

                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { showImageSourceSheet = true },
                        contentAlignment = Alignment.Center
                    ) {
                        if (imageData.isNullOrEmpty()) {
                            Icon(
                                imageVector = if (isExpenseCategory) Icons.Default.AccountBalanceWallet else Icons.Default.Person,
                                contentDescription = null,
                                tint = PrimaryBlue,
                                modifier = Modifier.size(32.dp)
                            )
                        } else {
                            Base64Image(base64String = imageData, modifier = Modifier.fillMaxSize())
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = capitalizeWords(it)
                            if (nameError != null && it.isNotBlank()) nameError = null
                            if (it.isNotBlank()) {
                                val matches = existingSuggestions.any { s -> s.contains(it, ignoreCase = true) }
                                isSuggestionsExpanded = matches
                            } else {
                                isSuggestionsExpanded = false
                            }
                        },
                        label = { Text(if (isExpenseCategory) "Category Name*" else "Party Name*") },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
                        leadingIcon = {
                            Icon(
                                imageVector = if (isExpenseCategory) Icons.Default.Category else Icons.Default.Person,
                                contentDescription = null,
                                tint = PrimaryBlue
                            )
                        },
                        trailingIcon = {
                            if (existingSuggestions.isNotEmpty()) {
                                IconButton(onClick = { isSuggestionsExpanded = !isSuggestionsExpanded }) {
                                    Icon(
                                        imageVector = if (isSuggestionsExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                        contentDescription = "Toggle Suggestions",
                                        tint = PrimaryBlue
                                    )
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = nameError != null,
                        supportingText = if (nameError != null) {
                            { Text(nameError!!, color = ExpenseRed, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        } else null,
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (isSuggestionsExpanded && filteredSuggestions.isNotEmpty()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 68.dp),
                            shape = RoundedCornerShape(12.dp),
                            shadowElevation = 8.dp,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.3f))
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(PrimaryBlue.copy(alpha = 0.08f))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isExpenseCategory) "Existing Categories (${filteredSuggestions.size})" else "Existing Parties (${filteredSuggestions.size})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryBlue
                                    )
                                    IconButton(
                                        onClick = { isSuggestionsExpanded = false },
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Close", tint = PrimaryBlue, modifier = Modifier.size(16.dp))
                                    }
                                }
                                HorizontalDivider(color = PrimaryBlue.copy(alpha = 0.2f))

                                Column(
                                    modifier = Modifier
                                        .heightIn(max = 180.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    filteredSuggestions.forEach { suggestionName ->
                                        val matchingParty = existingPartiesList.find { it.name.equals(suggestionName, ignoreCase = true) }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    name = suggestionName
                                                    if (matchingParty != null) {
                                                        if (!matchingParty.phone.isNullOrEmpty()) phone = matchingParty.phone
                                                        if (!matchingParty.image.isNullOrEmpty()) imageData = matchingParty.image
                                                    }
                                                    isSuggestionsExpanded = false
                                                }
                                                .padding(horizontal = 14.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isExpenseCategory) Icons.Default.Category else Icons.Default.Person,
                                                    contentDescription = null,
                                                    tint = PrimaryBlue,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = suggestionName,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            if (isExpenseCategory) {
                                                val totalSpent = getCategoryExpenseTotal(suggestionName)
                                                Text(
                                                    text = if (totalSpent > 0) "-${totalSpent.formatIndianCurrency()}" else "₹0",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (totalSpent > 0) ExpenseRed else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            } else {
                                                val partyBal = getPartyBalance(suggestionName)
                                                val isReceivable = partyBal < 0
                                                val isPayable = partyBal > 0
                                                val (balText, balColor) = when {
                                                    isReceivable -> Pair("-${Math.abs(partyBal).formatIndianCurrency()}", ExpenseRed)
                                                    isPayable -> Pair("+${partyBal.formatIndianCurrency()}", IncomeGreen)
                                                    else -> Pair("₹0", MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                Text(
                                                    text = balText,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = balColor
                                                )
                                            }
                                        }
                                        HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 1.dp)
                                    }
                                }
                            }
                        }
                    }
                }

                if (!isExpenseCategory) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        TextButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
                                contactPickerLauncher.launch(intent)
                            },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Contacts,
                                    contentDescription = null,
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Pick from Contacts",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryBlue
                                )
                            }
                        }

                        OutlinedTextField(
                            value = phone,
                            onValueChange = { input ->
                                val digits = input.filter { char -> char.isDigit() }.take(10)
                                phone = digits
                                if (phoneError != null && (digits.isEmpty() || digits.length == 10)) {
                                    phoneError = null
                                }
                            },
                            label = { Text("Contact Number (10 digits)") },
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Phone,
                                    contentDescription = null,
                                    tint = PrimaryBlue
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            isError = phoneError != null,
                            supportingText = if (phoneError != null) {
                                { Text(phoneError!!, color = ExpenseRed, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                            } else null,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            var valid = true
                            if (name.isBlank()) {
                                nameError = if (isExpenseCategory) "Category name required" else "Party name required"
                                valid = false
                            } else {
                                nameError = null
                            }
                            val digitsOnly = phone.filter { it.isDigit() }
                            if (!isExpenseCategory && digitsOnly.isNotEmpty() && digitsOnly.length != 10) {
                                phoneError = "Phone number must be exactly 10 digits"
                                valid = false
                            } else {
                                phoneError = null
                            }
                            if (valid) {
                                val saved = onSave(name, phone, imageData)
                                if (!saved) {
                                    nameError = if (isExpenseCategory) "Category '$name' already exists!" else "Party '$name' already exists!"
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }

    if (showImageSourceSheet) {
        Dialog(
            onDismissRequest = { showImageSourceSheet = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .wrapContentHeight(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(PrimaryBlue.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.AddAPhoto,
                                    contentDescription = null,
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = "Select Image Source",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = { showImageSourceSheet = false },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Option Cards Row (Gallery & Camera)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Gallery Option Card
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    showImageSourceSheet = false
                                    galleryLauncher.launch("image/*")
                                },
                            color = PrimaryBlue.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(PrimaryBlue),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.PhotoLibrary,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Text(
                                    text = "Gallery",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Camera Option Card
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    showImageSourceSheet = false
                                    cameraLauncher.launch(null)
                                },
                            color = PrimaryBlue.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(PrimaryBlue),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.PhotoCamera,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Text(
                                    text = "Camera",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Preview, Crop and Remove Buttons if Image exists
                    if (!imageData.isNullOrEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Preview Button
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        showImageSourceSheet = false
                                        showFullPreview = true
                                    },
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        Icons.Default.Visibility,
                                        contentDescription = null,
                                        tint = PrimaryBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Preview",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = PrimaryBlue
                                    )
                                }
                            }

                            // Crop / Edit Button
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        showImageSourceSheet = false
                                        val existingBitmap = decodeBase64ToBitmap(imageData)
                                        if (existingBitmap != null) {
                                            imageToCrop = existingBitmap
                                        }
                                    },
                                color = Color(0xFF0EA5E9).copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, Color(0xFF0EA5E9).copy(alpha = 0.25f)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        Icons.Default.Crop,
                                        contentDescription = null,
                                        tint = Color(0xFF0284C7),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Crop",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color(0xFF0284C7)
                                    )
                                }
                            }

                            // Remove Button
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        imageData = null
                                        showImageSourceSheet = false
                                    },
                                color = ExpenseRed.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, ExpenseRed.copy(alpha = 0.25f)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = ExpenseRed,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Remove",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = ExpenseRed
                                    )
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showImageSourceSheet = false },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancel", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// --- ADD / EDIT BANK DIALOG ---
@Composable
fun AddBankDialog(
    initialName: String = "",
    initialAccountType: String = "Savings",
    initialBalance: Double = 0.0,
    isEdit: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (name: String, accountType: String, balance: Double) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var accountType by remember { mutableStateOf(if (initialAccountType.isEmpty()) "Savings" else initialAccountType) }
    var customType by remember { mutableStateOf(if (initialAccountType !in listOf("Savings", "Current")) initialAccountType else "") }
    var balanceText by remember {
        mutableStateOf(
            if (!isEdit || initialBalance == 0.0) ""
            else if (initialBalance % 1.0 == 0.0) initialBalance.toLong().toString()
            else initialBalance.toString()
        )
    }

    var expandedType by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 6.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isEdit) "Adjust / Edit Bank" else "Add New Bank",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = capitalizeWords(it) },
                    label = { Text("Bank Name*") },
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
                    enabled = true,
                    leadingIcon = {
                        Icon(Icons.Default.AccountBalance, contentDescription = null, tint = PrimaryBlue)
                    },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                var typeBoxSize by remember { mutableStateOf(Size.Zero) }
                val typeDensity = LocalDensity.current
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coordinates -> typeBoxSize = coordinates.size.toSize() }
                ) {
                    OutlinedTextField(
                        value = accountType,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Account Type*") },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
                        trailingIcon = {
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { expandedType = true }
                    )
                    StyledDropdownMenu(
                        expanded = expandedType,
                        onDismissRequest = { expandedType = false },
                        modifier = Modifier.width(with(typeDensity) { typeBoxSize.width.toDp() })
                    ) {
                        listOf("Savings", "Current", "Other").forEachIndexed { index, type ->
                            if (index > 0) {
                                StyledMenuDivider()
                            }
                            StyledMenuItem(
                                text = type,
                                onClick = { accountType = type; expandedType = false },
                                icon = Icons.Default.AccountBalance
                            )
                        }
                    }
                }

                if (accountType == "Other") {
                    OutlinedTextField(
                        value = customType,
                        onValueChange = { customType = capitalizeWords(it) },
                        label = { Text("Enter Account Type*") },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { balanceText = it.filter { c -> c.isDigit() || c == '.' } },
                    placeholder = { Text("0.0") },
                    visualTransformation = IndianAmountVisualTransformation(),
                    label = { Text("Opening / Adjust Balance (₹)", fontWeight = FontWeight.SemiBold) },
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedBorderColor = PrimaryBlue,
                        unfocusedBorderColor = PrimaryBlue.copy(alpha = 0.5f)
                    ),
                    enabled = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val finalType = if (accountType == "Other") customType else accountType
                            val bal = balanceText.replace(",", "").toDoubleOrNull() ?: 0.0
                            onSave(name, finalType, bal)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

// --- TRANSFER MONEY DIALOG ---
@Composable
fun TransferDialog(
    banks: List<BankEntity>,
    onDismiss: () -> Unit,
    onSave: (type: String, fromBank: String?, toBank: String?, amount: Double, date: String, note: String) -> Unit
) {
    val context = LocalContext.current
    var transferType by remember { mutableStateOf("cashToBank") } // "cashToBank", "bankToCash", "bankToBank"
    var fromBank by remember { mutableStateOf(banks.firstOrNull()?.name ?: "") }
    var toBank by remember { mutableStateOf(banks.firstOrNull()?.name ?: "") }
    var amountText by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())) }
    var note by remember { mutableStateOf("") }
    var showNote by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 6.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val tDensity = LocalDensity.current

                Text(
                    text = "Transfer Money",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                // Transfer Type and Amount Fields (Side-by-Side)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    var expandedType by remember { mutableStateOf(false) }
                    var tTypeBoxSize by remember { mutableStateOf(Size.Zero) }
                    Box(
                        modifier = Modifier
                            .weight(1.05f)
                            .onGloballyPositioned { coordinates -> tTypeBoxSize = coordinates.size.toSize() }
                    ) {
                        OutlinedTextField(
                            value = when (transferType) {
                                "cashToBank" -> "Cash to Bank"
                                "bankToCash" -> "Bank to Cash"
                                else -> "Bank to Bank"
                            },
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            label = { Text("Transfer Type", fontSize = 11.sp, maxLines = 1) },
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = AppTypography.inputSize, fontWeight = FontWeight.Normal),
                            trailingIcon = {
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { expandedType = true }
                        )
                        StyledDropdownMenu(
                            expanded = expandedType,
                            onDismissRequest = { expandedType = false },
                            modifier = Modifier.width(with(tDensity) { tTypeBoxSize.width.toDp() })
                        ) {
                            StyledMenuItem(text = "Cash to Bank", onClick = { transferType = "cashToBank"; expandedType = false }, icon = Icons.Default.SwapHoriz)
                            StyledMenuDivider()
                            StyledMenuItem(text = "Bank to Cash", onClick = { transferType = "bankToCash"; expandedType = false }, icon = Icons.Default.SwapHoriz)
                            StyledMenuDivider()
                            StyledMenuItem(text = "Bank to Bank", onClick = { transferType = "bankToBank"; expandedType = false }, icon = Icons.Default.SwapHoriz)
                        }
                    }

                    // Amount Field
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                        placeholder = { Text("0.0") },
                        visualTransformation = IndianAmountVisualTransformation(),
                        label = { Text("Amount (₹)*", fontWeight = FontWeight.SemiBold, fontSize = 11.sp, maxLines = 1) },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedBorderColor = PrimaryBlue,
                            unfocusedBorderColor = PrimaryBlue.copy(alpha = 0.5f)
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.95f),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                if (transferType == "bankToBank") {
                    var expandedFrom by remember { mutableStateOf(false) }
                    var fromBoxSize by remember { mutableStateOf(Size.Zero) }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coordinates -> fromBoxSize = coordinates.size.toSize() }
                    ) {
                        OutlinedTextField(
                            value = fromBank,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("From Bank") },
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
                            trailingIcon = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(end = 6.dp)
                                ) {
                                    val bankObj = banks.find { it.name == fromBank }
                                    if (bankObj != null) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = PrimaryBlue.copy(alpha = 0.12f),
                                            border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.35f))
                                        ) {
                                            Text(
                                                text = "Bal: ${bankObj.balance.formatIndianCurrency()}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (bankObj.balance >= 0) PrimaryBlue else ExpenseRed,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    Icon(Icons.Default.ArrowDropDown, null)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { expandedFrom = true }
                        )
                        StyledDropdownMenu(
                            expanded = expandedFrom,
                            onDismissRequest = { expandedFrom = false },
                            modifier = Modifier.width(with(tDensity) { fromBoxSize.width.toDp() })
                        ) {
                            val availableFromBanks = banks.filter { if (transferType == "bankToBank" && toBank.isNotBlank()) it.name != toBank else true }
                            availableFromBanks.forEachIndexed { index, b ->
                                if (index > 0) {
                                    StyledMenuDivider()
                                }
                                BankDropdownMenuItem(
                                    bankName = b.name,
                                    accountType = b.accountType.ifBlank { "Account" },
                                    balance = b.balance,
                                    onClick = {
                                        fromBank = b.name
                                        if (toBank == b.name && transferType == "bankToBank") toBank = ""
                                        expandedFrom = false
                                    }
                                )
                            }
                        }
                    }
                }

                if (transferType != "bankToCash") {
                    var expandedTo by remember { mutableStateOf(false) }
                    var toBoxSize by remember { mutableStateOf(Size.Zero) }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coordinates -> toBoxSize = coordinates.size.toSize() }
                    ) {
                        OutlinedTextField(
                            value = toBank,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("To Bank") },
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
                            trailingIcon = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(end = 6.dp)
                                ) {
                                    val bankObj = banks.find { it.name == toBank }
                                    if (bankObj != null) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = PrimaryBlue.copy(alpha = 0.12f),
                                            border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.35f))
                                        ) {
                                            Text(
                                                text = "Bal: ${bankObj.balance.formatIndianCurrency()}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (bankObj.balance >= 0) PrimaryBlue else ExpenseRed,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    Icon(Icons.Default.ArrowDropDown, null)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { expandedTo = true }
                        )
                        StyledDropdownMenu(
                            expanded = expandedTo,
                            onDismissRequest = { expandedTo = false },
                            modifier = Modifier.width(with(tDensity) { toBoxSize.width.toDp() })
                        ) {
                            val availableToBanks = banks.filter { if (transferType == "bankToBank" && fromBank.isNotBlank()) it.name != fromBank else true }
                            availableToBanks.forEachIndexed { index, b ->
                                if (index > 0) {
                                    StyledMenuDivider()
                                }
                                BankDropdownMenuItem(
                                    bankName = b.name,
                                    accountType = b.accountType.ifBlank { "Account" },
                                    balance = b.balance,
                                    onClick = {
                                        toBank = b.name
                                        expandedTo = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    var expandedFrom by remember { mutableStateOf(false) }
                    var fromBoxSize by remember { mutableStateOf(Size.Zero) }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coordinates -> fromBoxSize = coordinates.size.toSize() }
                    ) {
                        OutlinedTextField(
                            value = fromBank,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("From Bank") },
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
                            trailingIcon = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(end = 6.dp)
                                ) {
                                    val bankObj = banks.find { it.name == fromBank }
                                    if (bankObj != null) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = PrimaryBlue.copy(alpha = 0.12f),
                                            border = BorderStroke(1.dp, PrimaryBlue.copy(alpha = 0.35f))
                                        ) {
                                            Text(
                                                text = "Bal: ${bankObj.balance.formatIndianCurrency()}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (bankObj.balance >= 0) PrimaryBlue else ExpenseRed,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    Icon(Icons.Default.ArrowDropDown, null)
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .clickable { expandedFrom = true }
                        )
                        StyledDropdownMenu(
                            expanded = expandedFrom,
                            onDismissRequest = { expandedFrom = false },
                            modifier = Modifier.width(with(tDensity) { fromBoxSize.width.toDp() })
                        ) {
                            banks.forEachIndexed { index, b ->
                                if (index > 0) {
                                    StyledMenuDivider()
                                }
                                BankDropdownMenuItem(
                                    bankName = b.name,
                                    accountType = b.accountType.ifBlank { "Account" },
                                    balance = b.balance,
                                    onClick = {
                                        fromBank = b.name
                                        expandedFrom = false
                                    }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { input -> if (input.all { it.isDigit() || it == '/' || it == '-' }) date = input },
                        label = { Text("Date (DD/MM/YYYY)*", fontSize = 11.sp) },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = AppTypography.inputSize, fontWeight = FontWeight.Normal),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        trailingIcon = {
                            IconButton(onClick = { showDatePickerDialog(context, date) { date = it } }) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = "Pick Date",
                                    tint = PrimaryBlue
                                )
                            }
                        }
                    )

                    IconButton(
                        onClick = { showNote = !showNote },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = if (showNote) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = "Toggle Note",
                            tint = if (showNote) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (showNote) {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = capitalizeWords(it) },
                        label = { Text("Note") },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val amt = amountText.replace(",", "").toDoubleOrNull() ?: 0.0
                            onSave(transferType, fromBank, toBank, amt, date, note)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

// --- ADJUST CASH DIALOG ---
@Composable
fun AdjustCashDialog(
    onDismiss: () -> Unit,
    onSave: (type: String, amount: Double, reason: String, date: String) -> Unit
) {
    val context = LocalContext.current
    var type by remember { mutableStateOf("ADD") } // "ADD" or "REMOVE"
    var amountText by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 6.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Adjust Cash", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)

                // Toggle ADD / REMOVE
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(4.dp)
                ) {
                    Button(
                        onClick = { type = "ADD" },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (type == "ADD") IncomeGreen else Color.Transparent,
                            contentColor = if (type == "ADD") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("ADD")
                    }
                    Button(
                        onClick = { type = "REMOVE" },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (type == "REMOVE") ExpenseRed else Color.Transparent,
                            contentColor = if (type == "REMOVE") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("REMOVE")
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                    placeholder = { Text("0.0") },
                    visualTransformation = IndianAmountVisualTransformation(),
                    label = { Text("Amount (₹)*", fontWeight = FontWeight.SemiBold) },
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = AppTypography.inputSize, fontWeight = FontWeight.Bold),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedBorderColor = PrimaryBlue,
                        unfocusedBorderColor = PrimaryBlue.copy(alpha = 0.5f)
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = capitalizeWords(it) },
                    label = { Text("Reason*") },
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = date,
                    onValueChange = { input -> if (input.all { it.isDigit() || it == '/' || it == '-' }) date = input },
                    label = { Text("Date (DD/MM/YYYY)*", fontSize = 12.sp) },
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = {
                        IconButton(onClick = { showDatePickerDialog(context, date) { date = it } }) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = "Pick Date",
                                tint = PrimaryBlue
                            )
                        }
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val amt = amountText.replace(",", "").toDoubleOrNull() ?: 0.0
                            onSave(type, amt, reason, date)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

// --- BUSINESS PROFILE DIALOG ---
@Composable
fun BusinessProfileDialog(
    initialName: String,
    initialOwner: String,
    initialPhone: String,
    initialEmail: String,
    initialAddress: String,
    initialGst: String,
    onDismiss: () -> Unit,
    onSave: (name: String, owner: String, phone: String, email: String, address: String, gst: String) -> Unit
) {
    var businessName by remember { mutableStateOf(initialName) }
    var ownerName by remember { mutableStateOf(initialOwner) }
    var phone by remember { mutableStateOf(initialPhone) }
    var email by remember { mutableStateOf(initialEmail) }
    var address by remember { mutableStateOf(initialAddress) }
    var gst by remember { mutableStateOf(initialGst) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 6.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Business Profile", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)

                OutlinedTextField(
                    value = businessName,
                    onValueChange = { businessName = it },
                    label = { Text("Business Name", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
                    leadingIcon = { Icon(Icons.Default.Store, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = ownerName,
                    onValueChange = { ownerName = it },
                    label = { Text("Owner Name", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { c -> c.isDigit() }.take(10) },
                    label = { Text("Phone (10 digits)", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
                    leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Address", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
                    leadingIcon = { Icon(Icons.Default.Home, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = gst,
                    onValueChange = { gst = it },
                    label = { Text("GSTIN", fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Normal),
                    leadingIcon = { Icon(Icons.Default.ReceiptLong, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = { onSave(businessName, ownerName, phone, email, address, gst) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }
}

// --- PIN DOTS INDICATOR ---
@Composable
fun PinDotsIndicator(
    length: Int,
    filledCount: Int,
    isError: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until length) {
            val isFilled = i < filledCount
            Box(
                modifier = Modifier
                    .size(if (length == 8) 14.dp else 18.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isError -> ExpenseRed
                            isFilled -> PrimaryBlue
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    )
            )
        }
    }
}

// --- NUMERIC KEYPAD COMPONENT ---
@Composable
fun NumericKeypad(
    onDigitClick: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("C", "0", "⌫")
        )

        for (row in rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (key in row) {
                    Surface(
                        onClick = {
                            when (key) {
                                "C" -> onClear()
                                "⌫" -> onBackspace()
                                else -> onDigitClick(key)
                            }
                        },
                        shape = CircleShape,
                        color = when (key) {
                            "C", "⌫" -> MaterialTheme.colorScheme.surfaceVariant
                            else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        },
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(60.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (key == "⌫") {
                                Icon(
                                    Icons.Default.Backspace,
                                    contentDescription = "Backspace",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Text(
                                    text = key,
                                    fontSize = AppTypography.keypadDigitSize,
                                    fontWeight = FontWeight.Bold,
                                    color = if (key == "C") ExpenseRed else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- ANIMATED ERROR MESSAGE & SHAKE HELPER ---
@Composable
fun AnimatedErrorMessage(
    errorMessage: String,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = errorMessage.isNotEmpty(),
        enter = fadeIn() + expandVertically() + slideInVertically { -it / 2 },
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        Surface(
            color = ExpenseRed.copy(alpha = 0.12f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = ExpenseRed,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = errorMessage,
                    color = ExpenseRed,
                    fontSize = AppTypography.cardSize,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun rememberShakeController(): ShakeController {
    val shakeOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    return remember(shakeOffset, scope) {
        ShakeController(shakeOffset, scope)
    }
}

class ShakeController(
    val animatable: Animatable<Float, AnimationVector1D>,
    private val scope: CoroutineScope
) {
    fun shake() {
        scope.launch {
            animatable.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 400
                    0f at 0
                    (-24f) at 50
                    24f at 100
                    (-18f) at 150
                    18f at 200
                    (-12f) at 250
                    12f at 300
                    (-6f) at 350
                    0f at 400
                }
            )
        }
    }
}

// --- SET PIN DIALOG (WITH 4 OR 8 DIGIT CHOICE) ---
@Composable
fun SetPinDialog(
    onDismiss: () -> Unit,
    onSave: (pin: String) -> Unit
) {
    var selectedLength by remember { mutableIntStateOf(4) } // 4 or 8
    var step by remember { mutableIntStateOf(1) } // 1: Enter PIN, 2: Confirm PIN
    var firstPin by remember { mutableStateOf("") }
    var currentPinBuffer by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    val shakeController = rememberShakeController()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .offset(x = shakeController.animatable.value.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (step == 1) "Create Security PIN" else "Confirm Security PIN",
                    fontSize = AppTypography.dialogTitleSize,
                    fontWeight = FontWeight.Bold
                )

                if (step == 1) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = selectedLength == 4,
                            onClick = {
                                selectedLength = 4
                                currentPinBuffer = ""
                                errorMessage = ""
                            },
                            label = { Text("4-Digit PIN", fontSize = AppTypography.metaSize, fontWeight = FontWeight.SemiBold) }
                        )
                        FilterChip(
                            selected = selectedLength == 8,
                            onClick = {
                                selectedLength = 8
                                currentPinBuffer = ""
                                errorMessage = ""
                            },
                            label = { Text("8-Digit PIN", fontSize = AppTypography.metaSize, fontWeight = FontWeight.SemiBold) }
                        )
                    }
                } else {
                    Text(
                        text = "Re-enter your $selectedLength-digit PIN to confirm",
                        fontSize = AppTypography.metaSize,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AnimatedErrorMessage(errorMessage = errorMessage)

                PinDotsIndicator(
                    length = selectedLength,
                    filledCount = currentPinBuffer.length,
                    isError = errorMessage.isNotEmpty(),
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                NumericKeypad(
                    onDigitClick = { digit ->
                        if (currentPinBuffer.length < selectedLength) {
                            errorMessage = ""
                            val updated = currentPinBuffer + digit
                            currentPinBuffer = updated
                            if (updated.length == selectedLength) {
                                if (step == 1) {
                                    firstPin = updated
                                    currentPinBuffer = ""
                                    step = 2
                                } else {
                                    if (updated == firstPin) {
                                        onSave(updated)
                                    } else {
                                        errorMessage = "PINs do not match. Try again."
                                        currentPinBuffer = ""
                                        shakeController.shake()
                                        step = 1
                                        firstPin = ""
                                    }
                                }
                            }
                        }
                    },
                    onBackspace = {
                        if (currentPinBuffer.isNotEmpty()) {
                            currentPinBuffer = currentPinBuffer.dropLast(1)
                            errorMessage = ""
                        }
                    },
                    onClear = {
                        currentPinBuffer = ""
                        errorMessage = ""
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", fontSize = AppTypography.cardSize, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// --- VERIFY PIN DIALOG ---
@Composable
fun VerifyPinDialog(
    title: String = "Verify Security PIN",
    targetLength: Int = 4,
    onDismiss: () -> Unit,
    onVerify: (pin: String) -> Boolean
) {
    var pinBuffer by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    val shakeController = rememberShakeController()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .offset(x = shakeController.animatable.value.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = title,
                    fontSize = AppTypography.dialogTitleSize,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Enter $targetLength-digit PIN to proceed",
                    fontSize = AppTypography.metaSize,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                AnimatedErrorMessage(errorMessage = errorMessage)

                PinDotsIndicator(
                    length = targetLength,
                    filledCount = pinBuffer.length,
                    isError = errorMessage.isNotEmpty(),
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                NumericKeypad(
                    onDigitClick = { digit ->
                        if (pinBuffer.length < targetLength) {
                            errorMessage = ""
                            val updated = pinBuffer + digit
                            pinBuffer = updated
                            if (updated.length == targetLength) {
                                val isCorrect = onVerify(updated)
                                if (!isCorrect) {
                                    errorMessage = "Incorrect Password / PIN"
                                    pinBuffer = ""
                                    shakeController.shake()
                                }
                            }
                        }
                    },
                    onBackspace = {
                        if (pinBuffer.isNotEmpty()) {
                            pinBuffer = pinBuffer.dropLast(1)
                            errorMessage = ""
                        }
                    },
                    onClear = {
                        pinBuffer = ""
                        errorMessage = ""
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", fontSize = AppTypography.cardSize, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// --- LOCK SCREEN ---
@Composable
fun LockScreen(
    pinLength: Int = 4,
    onVerify: (enteredPin: String) -> Boolean
) {
    var pinBuffer by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    val shakeController = rememberShakeController()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(PrimaryBlue.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = null,
                    tint = PrimaryBlue,
                    modifier = Modifier.size(36.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "SmartLedger Locked",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = AppTypography.dialogTitleSize)
                )
                Text(
                    text = "Enter $pinLength-digit PIN to unlock",
                    fontSize = AppTypography.cardSize,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedErrorMessage(errorMessage = errorMessage)

            PinDotsIndicator(
                length = pinLength,
                filledCount = pinBuffer.length,
                isError = errorMessage.isNotEmpty(),
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .offset(x = shakeController.animatable.value.dp)
            )

            NumericKeypad(
                onDigitClick = { digit ->
                    if (pinBuffer.length < pinLength) {
                        errorMessage = ""
                        val updated = pinBuffer + digit
                        pinBuffer = updated
                        if (updated.length == pinLength) {
                            val isCorrect = onVerify(updated)
                            if (!isCorrect) {
                                errorMessage = "Incorrect Password / PIN"
                                pinBuffer = ""
                                shakeController.shake()
                            }
                        }
                    }
                },
                onBackspace = {
                    if (pinBuffer.isNotEmpty()) {
                        pinBuffer = pinBuffer.dropLast(1)
                        errorMessage = ""
                    }
                },
                onClear = {
                    pinBuffer = ""
                    errorMessage = ""
                }
            )
        }
    }
}

// --- RESET CONFIRM DIALOG ---
@Composable
fun ResetConfirmDialog(
    isPinSet: Boolean = false,
    targetPinLength: Int = 4,
    onDismiss: () -> Unit,
    onConfirm: (enteredPin: String) -> Boolean
) {
    var confirmText by remember { mutableStateOf("") }
    var pinBuffer by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    val shakeController = rememberShakeController()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .offset(x = shakeController.animatable.value.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 14.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Reset All Data",
                    fontSize = AppTypography.dialogTitleSize,
                    fontWeight = FontWeight.Bold,
                    color = ExpenseRed
                )

                Text(
                    text = "This will permanently delete all your transactions, parties, expenses, and settings. This action cannot be undone.",
                    fontSize = AppTypography.cardSize,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                AnimatedErrorMessage(errorMessage = errorMessage)

                Text("Type \"RESET\" to confirm:", fontWeight = FontWeight.Bold, fontSize = AppTypography.cardSize, modifier = Modifier.fillMaxWidth())

                OutlinedTextField(
                    value = confirmText,
                    onValueChange = {
                        confirmText = it
                        errorMessage = ""
                    },
                    label = { Text("RESET") },
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = AppTypography.inputSize, fontWeight = FontWeight.Bold),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                if (isPinSet) {
                    Text("Enter Security PIN / Password:", fontWeight = FontWeight.Bold, fontSize = AppTypography.cardSize, modifier = Modifier.fillMaxWidth())

                    PinDotsIndicator(
                        length = targetPinLength,
                        filledCount = pinBuffer.length,
                        isError = errorMessage.isNotEmpty(),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    NumericKeypad(
                        onDigitClick = { digit ->
                            if (pinBuffer.length < targetPinLength) {
                                errorMessage = ""
                                val updated = pinBuffer + digit
                                pinBuffer = updated
                            }
                        },
                        onBackspace = {
                            if (pinBuffer.isNotEmpty()) {
                                pinBuffer = pinBuffer.dropLast(1)
                                errorMessage = ""
                            }
                        },
                        onClear = {
                            pinBuffer = ""
                            errorMessage = ""
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                        Text("Cancel", fontSize = AppTypography.cardSize, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            if (confirmText != "RESET") {
                                errorMessage = "Please type RESET"
                                shakeController.shake()
                            } else if (isPinSet && pinBuffer.length < targetPinLength) {
                                errorMessage = "Please enter complete PIN"
                                shakeController.shake()
                            } else {
                                val isSuccess = onConfirm(pinBuffer)
                                if (!isSuccess) {
                                    errorMessage = "Incorrect Password / PIN"
                                    pinBuffer = ""
                                    shakeController.shake()
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                    ) {
                        Text("Reset Everything", fontSize = AppTypography.cardSize, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// --- CONFIRM DELETE DIALOG WITH NUMERIC KEYPAD VERIFICATION ---
@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    isPinSet: Boolean,
    targetPinLength: Int = 4,
    onDismiss: () -> Unit,
    onConfirm: (enteredPin: String) -> Boolean
) {
    var pinBuffer by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    val shakeController = rememberShakeController()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .offset(x = shakeController.animatable.value.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 14.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.Default.DeleteForever,
                        contentDescription = null,
                        tint = ExpenseRed
                    )
                    Text(
                        text = title,
                        fontSize = AppTypography.dialogTitleSize,
                        fontWeight = FontWeight.Bold,
                        color = ExpenseRed
                    )
                }

                Text(
                    text = message,
                    fontSize = AppTypography.cardSize,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )

                AnimatedErrorMessage(errorMessage = errorMessage)

                if (isPinSet) {
                    Text(
                        text = "Enter $targetPinLength-digit PIN to confirm deletion:*",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = AppTypography.cardSize,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    )

                    PinDotsIndicator(
                        length = targetPinLength,
                        filledCount = pinBuffer.length,
                        isError = errorMessage.isNotEmpty(),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    NumericKeypad(
                        onDigitClick = { digit ->
                            if (pinBuffer.length < targetPinLength) {
                                errorMessage = ""
                                val updated = pinBuffer + digit
                                pinBuffer = updated
                                if (updated.length == targetPinLength) {
                                    val isSuccess = onConfirm(updated)
                                    if (!isSuccess) {
                                        errorMessage = "Incorrect Password / PIN"
                                        pinBuffer = ""
                                        shakeController.shake()
                                    }
                                }
                            }
                        },
                        onBackspace = {
                            if (pinBuffer.isNotEmpty()) {
                                pinBuffer = pinBuffer.dropLast(1)
                                errorMessage = ""
                            }
                        },
                        onClear = {
                            pinBuffer = ""
                            errorMessage = ""
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Cancel", fontSize = AppTypography.cardSize, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Cancel", fontSize = AppTypography.cardSize, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { onConfirm("") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ExpenseRed)
                        ) {
                            Text("Delete", fontSize = AppTypography.cardSize, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// --- WHATSAPP TEMPLATES MODEL & DEFAULTS ---
private data class WhatsappTemplateItem(
    val id: Long = 0,
    val lang: String, // "Hindi", "English", "Hinglish", "Custom"
    val title: String,
    val text: String,
    val isCustom: Boolean = false
)

private val DEFAULT_WHATSAPP_TEMPLATES = listOf(
    // --- HINDI (5 TEMPLATES) ---
    WhatsappTemplateItem(
        lang = "Hindi",
        title = "1. भुगतान रसीद (Payment Receipt)",
        text = "नमस्ते {party} जी! {business} (मो: {phone}) से आपका ₹{amount} का भुगतान सफलतापूर्वक प्राप्त हो गया है। धन्यवाद! - {business}"
    ),
    WhatsappTemplateItem(
        lang = "Hindi",
        title = "2. भुगतान रिमाइंडर (Payment Reminder)",
        text = "नमस्ते {party} जी! {business} (संपर्क: {phone}) की ओर से सूचित किया जाता है कि आपका ₹{amount} का शेष भुगतान बकाया है। कृपया शीघ्र भुगतान करें। - {business}"
    ),
    WhatsappTemplateItem(
        lang = "Hindi",
        title = "3. बिल सूचना (Invoice Notice)",
        text = "प्रिय {party} जी, {business} (मो: {phone}) का नया बिल ₹{amount} तैयार है। विवरण जानने या भुगतान हेतु संपर्क करें। धन्यवाद! - {business}"
    ),
    WhatsappTemplateItem(
        lang = "Hindi",
        title = "4. खाता विवरण (Account Summary)",
        text = "नमस्ते {party} जी! {business} (फोन: {phone}) के खाते अनुसार आपका कुल बकाया ₹{amount} है। शुभ दिन! - {business}"
    ),
    WhatsappTemplateItem(
        lang = "Hindi",
        title = "5. अति आवश्यक सूचना (Urgent Due Notice)",
        text = "आदरणीय {party} जी, {business} (मो: {phone}) का ₹{amount} का भुगतान अति आवश्यक रूप से अपेक्षित है। कृपया आज ही चुकता करें। धन्यवाद! - {business}"
    ),

    // --- ENGLISH (5 TEMPLATES) ---
    WhatsappTemplateItem(
        lang = "English",
        title = "1. Payment Received",
        text = "Dear {party}, We have received your payment of ₹{amount} at {business} (Mob: {phone}). Thank you for your business! - {business}"
    ),
    WhatsappTemplateItem(
        lang = "English",
        title = "2. Payment Reminder",
        text = "Hello {party}, This is a friendly reminder from {business} (Contact: {phone}) regarding your pending balance of ₹{amount}. Kindly settle it soon."
    ),
    WhatsappTemplateItem(
        lang = "English",
        title = "3. Invoice Notification",
        text = "Hi {party}, Your invoice of ₹{amount} from {business} (Phone: {phone}) is generated. Feel free to contact us for any queries. Thank you!"
    ),
    WhatsappTemplateItem(
        lang = "English",
        title = "4. Account Statement",
        text = "Dear {party}, As per records at {business} (Call: {phone}), your outstanding balance is ₹{amount}. Thank you!"
    ),
    WhatsappTemplateItem(
        lang = "English",
        title = "5. Urgent Due Alert",
        text = "Dear {party}, Greetings from {business} (Mob: {phone})! An urgent payment of ₹{amount} is due on your account. Please arrange transfer today."
    ),

    // --- HINGLISH (5 TEMPLATES) ---
    WhatsappTemplateItem(
        lang = "Hinglish",
        title = "1. Payment Receipt",
        text = "Namaste {party} ji! {business} (Mob: {phone}) par aapka ₹{amount} ka payment receive ho gaya hai. Thank you so much! - {business}"
    ),
    WhatsappTemplateItem(
        lang = "Hinglish",
        title = "2. Friendly Due Reminder",
        text = "Hello {party} ji, {business} (Contact: {phone}) se aapka ₹{amount} ka pending amount due hai. Please ise clear kar dein. Thanks!"
    ),
    WhatsappTemplateItem(
        lang = "Hinglish",
        title = "3. Bill Summary",
        text = "Hi {party} ji, {business} (Phone: {phone}) ka naya bill ₹{amount} ka ready hai. Koi bhi query ho toh hamein call karein. Thank you!"
    ),
    WhatsappTemplateItem(
        lang = "Hinglish",
        title = "4. Payment Followup",
        text = "Dear {party} ji, {business} (Mob: {phone}) ki taraf se reminder - aapka ₹{amount} balance baki hai. Kindly pay at your convenience."
    ),
    WhatsappTemplateItem(
        lang = "Hinglish",
        title = "5. Quick Balance Notice",
        text = "Namaste {party} ji, {business} (Call: {phone}) se aapka total due balance ₹{amount} hai. Payment ke liye dhanyawad!"
    )
)

// --- WHATSAPP RECEIPT DIALOG ---
@Composable
fun WhatsappReceiptDialog(
    partyName: String,
    phone: String,
    type: String,
    amount: Double,
    businessName: String,
    businessPhone: String = "",
    templates: List<WhatsappTemplateEntity> = emptyList(),
    onAddTemplate: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val formattedAmount = "₹${amount.toInt()}"
    val shopName = if (businessName.isNotBlank()) businessName else "My Shop"
    val shopPhone = if (businessPhone.isNotBlank()) businessPhone else if (phone.isNotBlank()) phone else "Mobile"

    val defaultMessage = if (type == "IN") {
        "Namaste $partyName ji! $shopName (Mo: $shopPhone) se aapka $formattedAmount ka payment receive ho gaya hai. Thank you!"
    } else {
        "Namaste $partyName ji! $shopName (Mo: $shopPhone) ki taraf se $formattedAmount ka payment sent. Thank you!"
    }

    var message by remember { mutableStateOf(defaultMessage) }
    var selectedTemplateText by remember { mutableStateOf("") }
    var expandedTemplate by remember { mutableStateOf(false) }
    var selectedLanguageTab by remember { mutableStateOf("All") }
    var showAddTemplateDialog by remember { mutableStateOf(false) }

    val allTemplates = remember(templates) {
        val customList = templates.mapIndexed { index, entity ->
            WhatsappTemplateItem(
                id = entity.id,
                lang = "Custom",
                title = "Custom Template #${index + 1}",
                text = entity.text,
                isCustom = true
            )
        }
        DEFAULT_WHATSAPP_TEMPLATES + customList
    }

    val filteredTemplates = remember(allTemplates, selectedLanguageTab) {
        if (selectedLanguageTab == "All") allTemplates
        else allTemplates.filter { it.lang.equals(selectedLanguageTab, ignoreCase = true) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 6.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WhatsAppIcon(modifier = Modifier.size(22.dp))
                    Text("Send WhatsApp Message", fontSize = AppTypography.dialogTitleSize, fontWeight = FontWeight.Bold)
                }

                // Dropdown Menu Box for Template Selection
                var tmplBoxSize by remember { mutableStateOf(Size.Zero) }
                val tmplDensity = LocalDensity.current
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coordinates -> tmplBoxSize = coordinates.size.toSize() }
                ) {
                    OutlinedTextField(
                        value = if (selectedTemplateText.isNotEmpty()) selectedTemplateText else "Select Template (Hindi / English / Hinglish)",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Use Template") },
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontSize = AppTypography.inputSize,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selectedTemplateText.isNotEmpty()) Color(0xFF0F172A) else Color.Gray
                        ),
                        trailingIcon = { Icon(Icons.Default.ArrowDropDown, null, tint = PrimaryBlue) },
                        leadingIcon = { Icon(Icons.Default.Chat, null, tint = PrimaryBlue, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    // Full Box Clickable Overlay
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { expandedTemplate = true }
                    )

                    StyledDropdownMenu(
                        expanded = expandedTemplate,
                        onDismissRequest = { expandedTemplate = false },
                        modifier = Modifier.width(with(tmplDensity) { tmplBoxSize.width.toDp() })
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Header Row: Left "Show Templates", Right "+ Add New Template" Link Button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Tune, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Show Templates",
                                        fontSize = AppTypography.cardSize,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                }

                                Surface(
                                    onClick = {
                                        expandedTemplate = false
                                        showAddTemplateDialog = true
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = PrimaryBlue.copy(alpha = 0.12f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = "Add New",
                                            fontSize = AppTypography.metaSize,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryBlue
                                        )
                                    }
                                }
                            }

                            // Language Category Filter Tabs (Hindi, English, Hinglish, Custom)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("All", "Hindi", "English", "Hinglish", "Custom").forEach { lang ->
                                    val isSel = selectedLanguageTab == lang
                                    val count = when (lang) {
                                        "Hindi" -> 5
                                        "English" -> 5
                                        "Hinglish" -> 5
                                        "Custom" -> templates.size
                                        else -> 15 + templates.size
                                    }
                                    FilterChip(
                                        selected = isSel,
                                        onClick = { selectedLanguageTab = lang },
                                        label = { Text("$lang ($count)", fontSize = AppTypography.metaSize, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium) },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PrimaryBlue,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }

                            HorizontalDivider(color = Color(0x1F94A3B8), thickness = 1.dp)
                        }

                        // List of Templates
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            if (filteredTemplates.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("No templates found in $selectedLanguageTab", fontSize = AppTypography.metaSize, color = Color.Gray)
                                }
                            } else {
                                filteredTemplates.forEach { item ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                selectedTemplateText = item.title
                                                var text = item.text
                                                text = text.replace("{party}", partyName)
                                                text = text.replace("{amount}", formattedAmount)
                                                text = text.replace("{business}", shopName)
                                                text = text.replace("{phone}", shopPhone)
                                                message = text
                                                expandedTemplate = false
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = item.title,
                                                fontSize = AppTypography.cardSize,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF0F172A)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = when(item.lang) {
                                                    "Hindi" -> Color(0xFFFFEDD5)
                                                    "English" -> Color(0xFFE0F2FE)
                                                    "Hinglish" -> Color(0xFFFCE7F3)
                                                    else -> Color(0xFFDCFCE7)
                                                }
                                            ) {
                                                Text(
                                                    text = item.lang,
                                                    fontSize = AppTypography.metaSize,
                                                    fontWeight = FontWeight.Bold,
                                                    color = when(item.lang) {
                                                        "Hindi" -> Color(0xFFC2410C)
                                                        "English" -> Color(0xFF0369A1)
                                                        "Hinglish" -> Color(0xFFBE185D)
                                                        else -> Color(0xFF15803D)
                                                    },
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = item.text,
                                            fontSize = AppTypography.metaSize,
                                            color = Color(0xFF475569),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    HorizontalDivider(color = Color(0x1094A3B8), thickness = 1.dp)
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Message Preview") },
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = AppTypography.inputSize, fontWeight = FontWeight.Normal),
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                        Text("Cancel", fontSize = AppTypography.cardSize, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            val cleanPhone = phone.replace(Regex("\\D"), "")
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                data = Uri.parse("https://wa.me/91$cleanPhone?text=${Uri.encode(message)}")
                            }
                            context.startActivity(intent)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WhatsAppIcon(modifier = Modifier.size(18.dp))
                            Text("Send WhatsApp", fontSize = AppTypography.cardSize, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // --- ADD NEW CUSTOM TEMPLATE DIALOG ---
    if (showAddTemplateDialog) {
        var newTemplateText by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showAddTemplateDialog = false }) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(6.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = PrimaryBlue)
                        Text("Add New Custom Template", fontSize = AppTypography.dialogTitleSize, fontWeight = FontWeight.Bold)
                    }

                    Text(
                        "Type message and insert dynamic placeholders below:",
                        fontSize = AppTypography.metaSize,
                        color = Color.Gray
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "{party}" to "Party Name",
                            "{amount}" to "Amount",
                            "{business}" to "Shop Name",
                            "{phone}" to "Mobile"
                        ).forEach { (tag, tagLabel) ->
                            SuggestionChip(
                                onClick = { newTemplateText += " $tag" },
                                label = { Text("+ $tagLabel", fontSize = AppTypography.metaSize, fontWeight = FontWeight.Bold) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = newTemplateText,
                        onValueChange = { newTemplateText = it },
                        label = { Text("Template Text") },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = AppTypography.inputSize, fontWeight = FontWeight.Normal),
                        placeholder = { Text("Namaste {party} ji! {business} se aapka ₹{amount} bill ready hai. Contact {phone}") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showAddTemplateDialog = false },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Cancel", fontSize = AppTypography.cardSize, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                if (newTemplateText.isNotBlank()) {
                                    onAddTemplate?.invoke(newTemplateText.trim())
                                    selectedTemplateText = "Custom Template"
                                    var text = newTemplateText.trim()
                                    text = text.replace("{party}", partyName)
                                    text = text.replace("{amount}", formattedAmount)
                                    text = text.replace("{business}", shopName)
                                    text = text.replace("{phone}", shopPhone)
                                    message = text
                                    showAddTemplateDialog = false
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                        ) {
                            Text("Save & Use", fontSize = AppTypography.cardSize, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// --- IMAGE VIEWER DIALOG ---
@Composable
fun ImageViewerDialog(
    base64String: String,
    title: String = "Photo",
    partyName: String = "",
    onDismiss: () -> Unit,
    onEditImage: ((newBase64: String) -> Unit)? = null,
    onDeleteImage: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var currentImage by remember(base64String) { mutableStateOf(base64String) }
    var imageToCrop by remember { mutableStateOf<Bitmap?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            try {
                val bitmap = decodeAndScaleUri(context, it, maxDimension = 1200)
                bitmap?.let { b -> imageToCrop = b }
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(contract = ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
        bitmap?.let { b -> imageToCrop = b }
    }

    if (imageToCrop != null) {
        ImageCropDialog(
            sourceBitmap = imageToCrop!!,
            onDismiss = { imageToCrop = null },
            onCropSuccess = { croppedBitmap ->
                val newBase64 = bitmapToBase64(croppedBitmap)
                currentImage = newBase64
                imageToCrop = null
                onEditImage?.invoke(newBase64)
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF50B0F19))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top App Bar in Image Viewer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        colors = IconButtonDefaults.iconButtonColors(containerColor = Color.White.copy(alpha = 0.15f))
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (partyName.isNotBlank()) partyName else title,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = AppTypography.dialogTitleSize,
                            maxLines = 1
                        )
                        if (partyName.isNotBlank()) {
                            Text(
                                text = "Profile Photo",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = AppTypography.metaSize
                            )
                        }
                    }

                    if (onDeleteImage != null && currentImage.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                onDeleteImage.invoke()
                                currentImage = ""
                                onDismiss()
                            },
                            colors = IconButtonDefaults.iconButtonColors(containerColor = ExpenseRed.copy(alpha = 0.2f))
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Photo", tint = ExpenseRed)
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }

                // Middle: Photo or Initials Avatar
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (currentImage.isNotEmpty()) {
                        Base64Image(
                            base64String = currentImage,
                            modifier = Modifier
                                .fillMaxWidth(0.96f)
                                .fillMaxHeight(0.85f)
                                .clip(RoundedCornerShape(20.dp))
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(130.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.1f))
                                    .border(2.dp, Color.White.copy(alpha = 0.2f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (partyName.isNotBlank()) {
                                    Text(
                                        text = partyName.take(1).uppercase(),
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 48.sp
                                    )
                                } else {
                                    Icon(
                                        Icons.Default.Person,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.6f),
                                        modifier = Modifier.size(64.dp)
                                    )
                                }
                            }
                            Text(
                                text = "No photo set yet",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = AppTypography.cardSize,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Bottom: Action Card (Edit / Camera / Gallery)
                if (onEditImage != null) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                        border = BorderStroke(1.dp, Color(0xFF334155))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (currentImage.isEmpty()) "Add Profile Photo" else "Edit / Change Photo",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = AppTypography.cardSize,
                                modifier = Modifier.padding(start = 2.dp)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Camera Button
                                Button(
                                    onClick = { cameraLauncher.launch(null) },
                                    modifier = Modifier.weight(1f).height(46.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                                ) {
                                    Icon(
                                        Icons.Default.PhotoCamera,
                                        contentDescription = "Camera",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "Camera",
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        fontSize = AppTypography.cardSize
                                    )
                                }

                                // Gallery Button
                                Button(
                                    onClick = { galleryLauncher.launch("image/*") },
                                    modifier = Modifier.weight(1f).height(46.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB).copy(alpha = 0.25f)),
                                    border = BorderStroke(1.dp, PrimaryBlue)
                                ) {
                                    Icon(
                                        Icons.Default.PhotoLibrary,
                                        contentDescription = "Gallery",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "Gallery",
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        fontSize = AppTypography.cardSize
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

@Composable
fun BankDropdownMenuItem(
    bankName: String,
    accountType: String,
    balance: Double,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp)),
        color = Color.White
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = bankName,
                    fontSize = AppTypography.cardSize,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )
                if (accountType.isNotBlank()) {
                    Text(
                        text = accountType,
                        fontSize = AppTypography.metaSize,
                        color = Color(0xFF64748B)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = balance.formatIndianCurrency(),
                fontSize = AppTypography.sectionSize,
                fontWeight = FontWeight.ExtraBold,
                color = if (balance >= 0) PrimaryBlue else ExpenseRed
            )
        }
    }
}
