package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.ui.components.FrostedGlassToastOverlay
import com.example.ui.components.MovableFab
import com.example.ui.components.WhatsAppIcon
import com.example.ui.dialogs.*
import com.example.ui.screens.*
import com.example.ui.theme.AppTypography
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import com.example.ui.theme.*
import com.example.ui.util.*
import com.example.ui.viewmodel.LedgerViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Dashboard : Screen("dashboard", "Home", Icons.Default.Home)
    object Parties : Screen("party", "Party", Icons.Default.People)
    object Expenses : Screen("expenses", "Expense", Icons.Default.AccountBalanceWallet)
    object Banking : Screen("banking", "Bank", Icons.Default.AccountBalance)
    object Report : Screen("report", "Report", Icons.Default.Assessment)

    // Sub-screens
    object PartyDetail : Screen("party_detail", "Party Detail", Icons.Default.Person)
    object ExpenseDetail : Screen("expense_detail", "Expense Detail", Icons.Default.AccountBalanceWallet)
    object BankDetail : Screen("bank_detail", "Bank Detail", Icons.Default.AccountBalance)
    object CashHistory : Screen("cash_history", "Cash History", Icons.Default.AttachMoney)
    object Settings : Screen("settings", "Settings", Icons.Default.Settings)
}

class MainActivity : ComponentActivity() {

    private val viewModel: LedgerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by viewModel.settings.collectAsState()
            val isDarkTheme = settings.theme == "dark"

            SmartLedgerTheme(darkTheme = isDarkTheme) {
                SmartLedgerApp(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartLedgerApp(viewModel: LedgerViewModel) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsState()
    val parties by viewModel.parties.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val banks by viewModel.banks.collectAsState()
    val expenses by viewModel.expenses.collectAsState()
    val whatsappTemplates by viewModel.whatsappTemplates.collectAsState()

    var currentScreen by remember { mutableStateOf<Screen>(Screen.Dashboard) }

    // Search query & filters
    var searchQuery by remember { mutableStateOf("") }
    var isSearchActive by remember { mutableStateOf(false) }
    var partyFilterType by remember { mutableStateOf<String?>(null) } // "RECEIVABLE" or "PAYABLE"

    // Hardware Mobile Back Handler for all sections
    BackHandler(enabled = true) {
        if (isSearchActive) {
            isSearchActive = false
            searchQuery = ""
        } else {
            when (currentScreen) {
                Screen.PartyDetail -> currentScreen = Screen.Parties
                Screen.ExpenseDetail -> currentScreen = Screen.Expenses
                Screen.BankDetail -> currentScreen = Screen.Banking
                Screen.CashHistory -> currentScreen = Screen.Banking
                Screen.Settings -> currentScreen = Screen.Dashboard
                Screen.Parties, Screen.Expenses, Screen.Banking, Screen.Report -> currentScreen = Screen.Dashboard
                Screen.Dashboard -> {
                    (context as? ComponentActivity)?.finish()
                }
            }
        }
    }

    // Sub-screen parameters
    var selectedPartyName by remember { mutableStateOf("") }
    var selectedCategoryName by remember { mutableStateOf("") }
    var selectedBankName by remember { mutableStateOf("") }

    // Dialog Visibility States
    var showTransactionDialog by remember { mutableStateOf(false) }
    var txnDialogType by remember { mutableStateOf("Pay In") }
    var txnDialogPrefillName by remember { mutableStateOf("") }
    var txnDialogPrefillAmount by remember { mutableStateOf(0.0) }
    var txnDialogIdToEdit by remember { mutableStateOf<Long?>(null) }
    var txnDialogInitialDate by remember { mutableStateOf<String?>(null) }
    var txnDialogInitialDesc by remember { mutableStateOf<String?>(null) }
    var txnDialogInitialMode by remember { mutableStateOf<String?>(null) }
    var txnDialogInitialBankName by remember { mutableStateOf<String?>(null) }

    var isAppUnlocked by remember { mutableStateOf(!settings.pinEnabled || settings.pin.isNullOrEmpty()) }

    // Synchronize lock state if PIN is disabled or enabled
    LaunchedEffect(settings.pinEnabled, settings.pin) {
        if (!settings.pinEnabled || settings.pin.isNullOrEmpty()) {
            isAppUnlocked = true
        }
    }

    if (!isAppUnlocked && settings.pinEnabled && !settings.pin.isNullOrEmpty()) {
        LockScreen(
            pinLength = settings.pin?.length ?: 4,
            onVerify = { enteredPin ->
                val isCorrect = viewModel.verifyPin(enteredPin)
                if (isCorrect) {
                    isAppUnlocked = true
                }
                isCorrect
            }
        )
    } else {

    var showAddPartyDialog by remember { mutableStateOf(false) }
    var addPartyIsCategory by remember { mutableStateOf(false) }
    var addPartyInitialName by remember { mutableStateOf("") }
    var addPartyInitialPhone by remember { mutableStateOf("") }
    var addPartyInitialImage by remember { mutableStateOf<String?>(null) }

    var showAddBankDialog by remember { mutableStateOf(false) }
    var addBankInitialName by remember { mutableStateOf("") }
    var addBankInitialType by remember { mutableStateOf("Savings") }
    var addBankInitialBalance by remember { mutableStateOf(0.0) }
    var addBankIsEdit by remember { mutableStateOf(false) }

    var showTransferDialog by remember { mutableStateOf(false) }
    var showAdjustCashDialog by remember { mutableStateOf(false) }
    var showBusinessProfileDialog by remember { mutableStateOf(false) }
    var showSetPinDialog by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }

    var showVerifyPinDialog by remember { mutableStateOf(false) }
    var verifyPinTitle by remember { mutableStateOf("Verify PIN") }
    var verifyPinCallback by remember { mutableStateOf<(() -> Unit)?>(null) }

    var showResetConfirmDialog by remember { mutableStateOf(false) }

    var showWhatsappReceiptDialog by remember { mutableStateOf(false) }
    var whatsappReceiptPartyName by remember { mutableStateOf("") }
    var whatsappReceiptPhone by remember { mutableStateOf("") }
    var whatsappReceiptType by remember { mutableStateOf("IN") }
    var whatsappReceiptAmount by remember { mutableStateOf(0.0) }

    var onRequestPdfExport by remember { mutableStateOf(false) }
    var onRequestWhatsappShare by remember { mutableStateOf(false) }

    var showConfirmDeleteDialog by remember { mutableStateOf(false) }
    var confirmDeleteTitle by remember { mutableStateOf("Confirm Delete") }
    var confirmDeleteMessage by remember { mutableStateOf("") }
    var confirmDeleteCallback by remember { mutableStateOf<(() -> Unit)?>(null) }

    var activeToast by remember { mutableStateOf<Pair<String, LedgerViewModel.ToastType>?>(null) }

    // Collect Toast Messages
    LaunchedEffect(Unit) {
        viewModel.toastMessage.collectLatest { pair ->
            activeToast = pair
        }
    }

    FrostedGlassToastOverlay(
        toastData = activeToast,
        onDismiss = { activeToast = null }
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.statusBarsPadding(),
            containerColor = Color(0xFFF8FAFC),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 3.dp,
                        ambientColor = Color(0x153B82F6),
                        spotColor = Color(0x201E40AF)
                    ),
                color = Color.Transparent
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xF5FFFFFF),
                                    Color(0xEEF0F7FF),
                                    Color(0xE6E8F1FD)
                                )
                            )
                        )
                ) {
                    TopAppBar(
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            titleContentColor = Color(0xFF0F172A),
                            actionIconContentColor = Color(0xFF0F172A)
                        ),
                title = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Section Title & Icon (always visible on top left)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            when (currentScreen) {
                                Screen.Dashboard -> {
                                    Icon(Icons.Default.Home, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(26.dp))
                                    Text(settings.businessName.ifEmpty { "SmartLedger" }, fontWeight = FontWeight.ExtraBold, fontSize = AppTypography.dialogTitleSize, color = Color(0xFF0F172A))
                                }
                                Screen.Parties -> {
                                    Icon(Icons.Default.People, contentDescription = null, tint = Color(0xFF2563EB))
                                    Text("Parties", fontWeight = FontWeight.ExtraBold, fontSize = AppTypography.dialogTitleSize, color = Color(0xFF0F172A))
                                }
                                Screen.Expenses -> {
                                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = Color(0xFF2563EB))
                                    Text("Expenses", fontWeight = FontWeight.ExtraBold, fontSize = AppTypography.dialogTitleSize, color = Color(0xFF0F172A))
                                }
                                Screen.Banking -> {
                                    Icon(Icons.Default.AccountBalance, contentDescription = null, tint = Color(0xFF2563EB))
                                    Text("Banking", fontWeight = FontWeight.ExtraBold, fontSize = AppTypography.dialogTitleSize, color = Color(0xFF0F172A))
                                }
                                Screen.Report -> {
                                    Icon(Icons.Default.Assessment, contentDescription = null, tint = Color(0xFF2563EB))
                                    Text("Reports", fontWeight = FontWeight.ExtraBold, fontSize = AppTypography.dialogTitleSize, color = Color(0xFF0F172A))
                                }
                                Screen.PartyDetail -> {
                                    val partyObj = parties.find { it.name == selectedPartyName }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (!partyObj?.image.isNullOrEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFE2E8F0)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Base64Image(
                                                    base64String = partyObj!!.image!!,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF1D4ED8)))),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = selectedPartyName.take(1).uppercase(),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = AppTypography.dialogTitleSize,
                                                    color = Color.White
                                                )
                                            }
                                        }

                                        Column {
                                            Text(
                                                text = selectedPartyName,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = AppTypography.dialogTitleSize,
                                                color = Color(0xFF0F172A),
                                                maxLines = 1,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                            )
                                            if (!partyObj?.phone.isNullOrEmpty()) {
                                                val cleanPhone = partyObj!!.phone!!.replace(Regex("\\D"), "")
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    modifier = Modifier.clickable {
                                                        if (cleanPhone.isNotEmpty()) {
                                                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone"))
                                                            context.startActivity(intent)
                                                        }
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Call,
                                                        contentDescription = "Call",
                                                        tint = Color(0xFF2563EB),
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Text(
                                                        text = partyObj!!.phone!!,
                                                        fontSize = AppTypography.cardSize,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Color(0xFF2563EB)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Screen.ExpenseDetail -> {
                                    val categoryObj = categories.find { it.name == selectedCategoryName }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (!categoryObj?.image.isNullOrEmpty()) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFE2E8F0)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Base64Image(
                                                    base64String = categoryObj!!.image!!,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFD97706)))),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.AccountBalanceWallet,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        Text(
                                            text = selectedCategoryName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = AppTypography.dialogTitleSize,
                                            color = Color(0xFF0F172A),
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Screen.BankDetail -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(Brush.linearGradient(listOf(Color(0xFF10B981), Color(0xFF059669)))),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AccountBalance,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        Text(
                                            text = selectedBankName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = AppTypography.dialogTitleSize,
                                            color = Color(0xFF0F172A),
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Screen.CashHistory -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFF6D28D9)))),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Payments,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        Text(
                                            text = "Cash\nAdjustment",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = AppTypography.dialogTitleSize,
                                            lineHeight = 18.sp,
                                            color = Color(0xFF0F172A)
                                        )
                                    }
                                }
                                Screen.Settings -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(Brush.linearGradient(listOf(Color(0xFF64748B), Color(0xFF334155)))),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Settings,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        Text(
                                            text = "Settings",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = AppTypography.dialogTitleSize,
                                            color = Color(0xFF0F172A)
                                        )
                                    }
                                }
                            }
                        }

                        // Animated Expanding Search Bar expanding horizontally between title and action buttons
                        if (currentScreen == Screen.Parties || currentScreen == Screen.Expenses) {
                            AnimatedVisibility(
                                visible = isSearchActive,
                                enter = expandHorizontally(
                                    expandFrom = Alignment.End,
                                    animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing)
                                ) + fadeIn(animationSpec = tween(durationMillis = 250)),
                                exit = shrinkHorizontally(
                                    shrinkTowards = Alignment.End,
                                    animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                                ) + fadeOut(animationSpec = tween(durationMillis = 200)),
                                modifier = Modifier.weight(1f).padding(start = 4.dp, end = 4.dp)
                            ) {
                                val interactionSource = remember { MutableInteractionSource() }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp),
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(
                                        fontSize = AppTypography.inputSize,
                                        fontWeight = FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    interactionSource = interactionSource,
                                    decorationBox = { innerTextField ->
                                        OutlinedTextFieldDefaults.DecorationBox(
                                            value = searchQuery,
                                            innerTextField = innerTextField,
                                            enabled = true,
                                            singleLine = true,
                                            visualTransformation = VisualTransformation.None,
                                            interactionSource = interactionSource,
                                            placeholder = {
                                                Text(
                                                    text = "Search...",
                                                    fontSize = AppTypography.inputSize,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                    maxLines = 1
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Default.Search,
                                                    contentDescription = null,
                                                    tint = PrimaryBlue,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            trailingIcon = {
                                                IconButton(
                                                    onClick = {
                                                        searchQuery = ""
                                                        isSearchActive = false
                                                    },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Close,
                                                        contentDescription = "Close Search",
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                            container = {
                                                OutlinedTextFieldDefaults.Container(
                                                    enabled = true,
                                                    isError = false,
                                                    interactionSource = interactionSource,
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedBorderColor = PrimaryBlue,
                                                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                                    ),
                                                    shape = RoundedCornerShape(22.dp)
                                                )
                                            }
                                        )
                                    }
                                )
                            }
                        }
                    }
                },
                actions = {
                    val topBarAmtFontSize = settings.topBarAmtFontSize()
                    if (!isSearchActive) {
                        if (currentScreen == Screen.PartyDetail) {
                            val partyBalance = viewModel.getPartyBalance(selectedPartyName)
                            val statusText = when {
                                partyBalance > 0 -> partyBalance.formatIndianCurrency()
                                partyBalance < 0 -> Math.abs(partyBalance).formatIndianCurrency()
                                else -> "Settled"
                            }
                            val labelText = when {
                                partyBalance > 0 -> "You'll Give"
                                partyBalance < 0 -> "You'll Get"
                                else -> "Balance"
                            }
                            val statusBg = when {
                                partyBalance > 0 -> IncomeGreenBg
                                partyBalance < 0 -> ExpenseRedBg
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                            val statusColor = when {
                                partyBalance > 0 -> IncomeGreen
                                partyBalance < 0 -> ExpenseRed
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }

                            Surface(
                                onClick = {
                                    if (partyBalance > 0) {
                                        txnDialogType = "Pay Out"
                                        txnDialogPrefillName = selectedPartyName
                                        txnDialogPrefillAmount = partyBalance
                                        showTransactionDialog = true
                                    } else if (partyBalance < 0) {
                                        txnDialogType = "Pay In"
                                        txnDialogPrefillName = selectedPartyName
                                        txnDialogPrefillAmount = Math.abs(partyBalance)
                                        showTransactionDialog = true
                                    }
                                },
                                color = statusBg.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.padding(end = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (partyBalance == 0.0) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = statusColor, modifier = Modifier.size(14.dp))
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                        Text(text = statusText, fontWeight = FontWeight.ExtraBold, fontSize = topBarAmtFontSize, color = statusColor, lineHeight = topBarAmtFontSize)
                                        Text(text = labelText, fontSize = AppTypography.metaSize, fontWeight = FontWeight.SemiBold, color = statusColor, lineHeight = 12.sp)
                                    }
                                }
                            }
                        }
                        if (currentScreen == Screen.ExpenseDetail) {
                            val totalSpent = expenses.filter { it.cat == selectedCategoryName }.sumOf { it.amt }
                            Surface(
                                color = ExpenseRedBg.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, ExpenseRed.copy(alpha = 0.35f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.padding(end = 12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(0.dp)
                                ) {
                                    Text(text = totalSpent.formatIndianCurrency(), fontWeight = FontWeight.ExtraBold, fontSize = topBarAmtFontSize, color = ExpenseRed, lineHeight = topBarAmtFontSize)
                                    Text(text = "Total Spent", fontSize = AppTypography.metaSize, fontWeight = FontWeight.SemiBold, color = ExpenseRed, lineHeight = 12.sp)
                                }
                            }
                        }
                        if (currentScreen == Screen.BankDetail) {
                            val bank = banks.find { it.name == selectedBankName }
                            val balance = bank?.balance ?: 0.0
                            val statusColor = if (balance >= 0) PrimaryBlue else ExpenseRed
                            val statusBg = if (balance >= 0) TransferBlueBg else ExpenseRedBg
                            Surface(
                                color = statusBg.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.padding(end = 12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(0.dp)
                                ) {
                                    Text(text = balance.formatIndianCurrency(), fontWeight = FontWeight.ExtraBold, fontSize = topBarAmtFontSize, color = statusColor, lineHeight = topBarAmtFontSize)
                                    Text(text = "Balance", fontSize = AppTypography.metaSize, fontWeight = FontWeight.SemiBold, color = statusColor, lineHeight = 12.sp)
                                }
                            }
                        }
                        if (currentScreen == Screen.CashHistory) {
                            val cashInHand = viewModel.getCashBalance()
                            val statusColor = if (cashInHand >= 0) IncomeGreen else ExpenseRed
                            val statusBg = if (cashInHand >= 0) IncomeGreenBg else ExpenseRedBg
                            Surface(
                                color = statusBg.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.padding(end = 12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(0.dp)
                                ) {
                                    Text(text = cashInHand.formatIndianCurrency(), fontWeight = FontWeight.ExtraBold, fontSize = topBarAmtFontSize, color = statusColor, lineHeight = topBarAmtFontSize)
                                    Text(text = "Cash In Hand", fontSize = AppTypography.metaSize, fontWeight = FontWeight.SemiBold, color = statusColor, lineHeight = 12.sp)
                                }
                            }
                        }
                        if (currentScreen == Screen.Parties || currentScreen == Screen.Expenses) {
                            IconButton(onClick = { isSearchActive = true }) {
                                Icon(Icons.Default.Search, contentDescription = "Search")
                            }
                        }
                        if (currentScreen == Screen.Dashboard) {
                            Surface(
                                onClick = { currentScreen = Screen.Settings },
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0x1F2563EB),
                                border = BorderStroke(1.dp, Color(0x403B82F6)),
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                Box(modifier = Modifier.padding(8.dp)) {
                                    Icon(
                                        Icons.Default.Settings,
                                        contentDescription = "Settings",
                                        tint = Color(0xFF2563EB),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        if (currentScreen == Screen.Report) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(end = 12.dp)
                            ) {
                                IconButton(
                                    onClick = { onRequestWhatsappShare = true },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    WhatsAppIcon(modifier = Modifier.size(32.dp))
                                }
                                IconButton(
                                    onClick = { onRequestPdfExport = true },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(PrimaryBlue.copy(alpha = 0.12f))
                                ) {
                                    Icon(
                                        Icons.Default.PictureAsPdf,
                                        contentDescription = "PDF",
                                        tint = PrimaryBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        if (currentScreen == Screen.Banking) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        addBankInitialName = ""
                                        addBankInitialType = "Savings"
                                        addBankInitialBalance = 0.0
                                        addBankIsEdit = false
                                        showAddBankDialog = true
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0x3310B981),
                                    border = BorderStroke(1.dp, Color(0x6634D399))
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            tint = Color(0xFF34D399),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Add",
                                            fontSize = AppTypography.metaSize,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF34D399)
                                        )
                                    }
                                }

                                Surface(
                                    onClick = {
                                        showTransferDialog = true
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0x33F59E0B),
                                    border = BorderStroke(1.dp, Color(0x66FBBF24))
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SwapHoriz,
                                            contentDescription = null,
                                            tint = Color(0xFFFBBF24),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Transfer",
                                            fontSize = AppTypography.metaSize,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFFBBF24)
                                        )
                                    }
                                }
                            }
                        }

                        if (currentScreen == Screen.Settings) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                IconButton(onClick = { viewModel.toggleTheme() }) {
                                    Icon(
                                        imageVector = if (settings.theme == "dark") Icons.Default.LightMode else Icons.Default.DarkMode,
                                        contentDescription = "Toggle Theme"
                                    )
                                }
                                IconButton(onClick = { currentScreen = Screen.Dashboard }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close Settings",
                                        tint = Color(0xFF0F172A)
                                    )
                                }
                            }
                        }
                    }
                }
            )
        }
    }
},
        bottomBar = {
            val mainScreens = listOf(Screen.Dashboard, Screen.Parties, Screen.Expenses, Screen.Banking, Screen.Report)
            val navScreens = mainScreens + listOf(Screen.PartyDetail, Screen.ExpenseDetail, Screen.BankDetail, Screen.CashHistory)
            if (currentScreen in navScreens) {
                GlassmorphicFluidNavigationBar(
                    mainScreens = mainScreens,
                    currentScreen = currentScreen,
                    onScreenSelected = { screen ->
                        searchQuery = ""
                        isSearchActive = false
                        partyFilterType = null
                        currentScreen = screen
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (currentScreen) {
                Screen.Dashboard -> {
                    DashboardScreen(
                        viewModel = viewModel,
                        onNavigateToPartyFilter = { filter ->
                            partyFilterType = filter
                            currentScreen = Screen.Parties
                        },
                        onOpenTransactionModal = { type ->
                            txnDialogType = type
                            txnDialogPrefillName = ""
                            txnDialogPrefillAmount = 0.0
                            txnDialogIdToEdit = null
                            txnDialogInitialDate = null
                            txnDialogInitialDesc = null
                            txnDialogInitialMode = null
                            txnDialogInitialBankName = null
                            showTransactionDialog = true
                        }
                    )
                }
                Screen.Parties -> {
                    PartiesScreen(
                        viewModel = viewModel,
                        searchQuery = searchQuery,
                        filterType = partyFilterType,
                        onSelectParty = { party ->
                            selectedPartyName = party.name
                            currentScreen = Screen.PartyDetail
                        },
                        onEditParty = { party ->
                            addPartyIsCategory = false
                            addPartyInitialName = party.name
                            addPartyInitialPhone = party.phone ?: ""
                            addPartyInitialImage = party.image
                            showAddPartyDialog = true
                        },
                        onDeleteParty = { party ->
                            confirmDeleteTitle = "Confirm Delete Party"
                            confirmDeleteMessage = "Are you sure you want to delete party '${party.name}'?"
                            confirmDeleteCallback = { viewModel.deleteParty(party.name) }
                            showConfirmDeleteDialog = true
                        },
                        onOpenAddPartyDialog = {
                            addPartyIsCategory = false
                            addPartyInitialName = ""
                            addPartyInitialPhone = ""
                            addPartyInitialImage = null
                            showAddPartyDialog = true
                        }
                    )
                }
                Screen.PartyDetail -> {
                    PartyDetailScreen(
                        partyName = selectedPartyName,
                        viewModel = viewModel,
                        onBack = { currentScreen = Screen.Parties },
                        onOpenTransactionModal = { type, name, amount ->
                            txnDialogType = type
                            txnDialogPrefillName = name
                            txnDialogPrefillAmount = amount
                            txnDialogIdToEdit = null
                            txnDialogInitialDate = null
                            txnDialogInitialDesc = null
                            txnDialogInitialMode = null
                            txnDialogInitialBankName = null
                            showTransactionDialog = true
                        },
                        onOpenWhatsappReceipt = { name, phone, type, amount ->
                            whatsappReceiptPartyName = name
                            whatsappReceiptPhone = phone
                            whatsappReceiptType = type
                            whatsappReceiptAmount = amount
                            showWhatsappReceiptDialog = true
                        },
                        onEditTransaction = { type, name, id, amount, date, desc, mode, bankName ->
                            txnDialogType = type
                            txnDialogPrefillName = name
                            txnDialogPrefillAmount = amount
                            txnDialogIdToEdit = id
                            txnDialogInitialDate = date
                            txnDialogInitialDesc = desc
                            txnDialogInitialMode = mode
                            txnDialogInitialBankName = bankName
                            showTransactionDialog = true
                        },
                        onDeleteTransaction = { type, id ->
                            confirmDeleteTitle = "Confirm Delete Transaction"
                            confirmDeleteMessage = "Are you sure you want to delete this transaction?"
                            confirmDeleteCallback = {
                                if (type == "Pay In") viewModel.deleteSale(id) else viewModel.deletePurchase(id)
                            }
                            showConfirmDeleteDialog = true
                        }
                    )
                }
                Screen.Expenses -> {
                    ExpensesScreen(
                        viewModel = viewModel,
                        searchQuery = searchQuery,
                        onSelectCategory = { cat ->
                            selectedCategoryName = cat.name
                            currentScreen = Screen.ExpenseDetail
                        },
                        onEditCategory = { cat ->
                            addPartyIsCategory = true
                            addPartyInitialName = cat.name
                            addPartyInitialPhone = ""
                            addPartyInitialImage = cat.image
                            showAddPartyDialog = true
                        },
                        onDeleteCategory = { cat ->
                            confirmDeleteTitle = "Confirm Delete Category"
                            confirmDeleteMessage = "Are you sure you want to delete category '${cat.name}'?"
                            confirmDeleteCallback = { viewModel.deleteCategory(cat.name) }
                            showConfirmDeleteDialog = true
                        },
                        onOpenAddCategoryDialog = {
                            addPartyIsCategory = true
                            addPartyInitialName = ""
                            addPartyInitialPhone = ""
                            addPartyInitialImage = null
                            showAddPartyDialog = true
                        }
                    )
                }
                Screen.ExpenseDetail -> {
                    ExpenseDetailScreen(
                        categoryName = selectedCategoryName,
                        viewModel = viewModel,
                        onBack = { currentScreen = Screen.Expenses },
                        onOpenAddExpenseModal = { catName ->
                            txnDialogType = "Expense"
                            txnDialogPrefillName = catName
                            txnDialogPrefillAmount = 0.0
                            txnDialogIdToEdit = null
                            txnDialogInitialDate = null
                            txnDialogInitialDesc = null
                            txnDialogInitialMode = null
                            txnDialogInitialBankName = null
                            showTransactionDialog = true
                        },
                        onEditExpense = { id, catName, amount, date, desc, mode, bankName ->
                            txnDialogType = "Expense"
                            txnDialogPrefillName = catName
                            txnDialogPrefillAmount = amount
                            txnDialogIdToEdit = id
                            txnDialogInitialDate = date
                            txnDialogInitialDesc = desc
                            txnDialogInitialMode = mode
                            txnDialogInitialBankName = bankName
                            showTransactionDialog = true
                        },
                        onDeleteExpense = { id ->
                            confirmDeleteTitle = "Confirm Delete Expense"
                            confirmDeleteMessage = "Are you sure you want to delete this expense?"
                            confirmDeleteCallback = { viewModel.deleteExpense(id) }
                            showConfirmDeleteDialog = true
                        }
                    )
                }
                Screen.Banking -> {
                    BankingScreen(
                        viewModel = viewModel,
                        onSelectBank = { b ->
                            selectedBankName = b.name
                            currentScreen = Screen.BankDetail
                        },
                        onOpenAddBank = {
                            addBankInitialName = ""
                            addBankInitialType = "Savings"
                            addBankInitialBalance = 0.0
                            addBankIsEdit = false
                            showAddBankDialog = true
                        },
                        onOpenEditBank = { b ->
                            addBankInitialName = b.name
                            addBankInitialType = b.accountType
                            addBankInitialBalance = b.balance
                            addBankIsEdit = true
                            showAddBankDialog = true
                        },
                        onDeleteBank = { b ->
                            confirmDeleteTitle = "Confirm Delete Bank"
                            confirmDeleteMessage = "Are you sure you want to delete bank '${b.name}'?"
                            confirmDeleteCallback = { viewModel.deleteBank(b.name) }
                            showConfirmDeleteDialog = true
                        },
                        onOpenTransfer = { showTransferDialog = true },
                        onNavigateToCashHistory = { currentScreen = Screen.CashHistory },
                        onOpenAdjustCashModal = { showAdjustCashDialog = true }
                    )
                }
                Screen.BankDetail -> {
                    BankDetailScreen(
                        bankName = selectedBankName,
                        viewModel = viewModel,
                        onBack = { currentScreen = Screen.Banking },
                        onDeleteSale = { id ->
                            confirmDeleteTitle = "Delete Sale"
                            confirmDeleteMessage = "Are you sure you want to delete this sale transaction?"
                            confirmDeleteCallback = { viewModel.deleteSale(id) }
                            showConfirmDeleteDialog = true
                        },
                        onDeletePurchase = { id ->
                            confirmDeleteTitle = "Delete Purchase"
                            confirmDeleteMessage = "Are you sure you want to delete this purchase transaction?"
                            confirmDeleteCallback = { viewModel.deletePurchase(id) }
                            showConfirmDeleteDialog = true
                        },
                        onDeleteExpense = { id ->
                            confirmDeleteTitle = "Delete Expense"
                            confirmDeleteMessage = "Are you sure you want to delete this expense?"
                            confirmDeleteCallback = { viewModel.deleteExpense(id) }
                            showConfirmDeleteDialog = true
                        },
                        onDeleteTransfer = { id ->
                            confirmDeleteTitle = "Delete Transfer"
                            confirmDeleteMessage = "Are you sure you want to delete this transfer?"
                            confirmDeleteCallback = { viewModel.deleteTransfer(id) }
                            showConfirmDeleteDialog = true
                        }
                    )
                }
                Screen.CashHistory -> {
                    CashHistoryScreen(
                        viewModel = viewModel,
                        onBack = { currentScreen = Screen.Banking },
                        onOpenAdjustCashModal = { showAdjustCashDialog = true },
                        onDeleteAdjustment = { id ->
                            confirmDeleteTitle = "Delete Cash Adjustment"
                            confirmDeleteMessage = "Are you sure you want to delete this cash adjustment?"
                            confirmDeleteCallback = { viewModel.deleteCashAdjustment(id) }
                            showConfirmDeleteDialog = true
                        }
                    )
                }
                Screen.Report -> {
                    ReportScreen(
                        viewModel = viewModel,
                        onRequestPdfExport = onRequestPdfExport,
                        onPdfExportDone = { onRequestPdfExport = false },
                        onRequestWhatsappShare = onRequestWhatsappShare,
                        onWhatsappShareDone = { onRequestWhatsappShare = false }
                    )
                }
                Screen.Settings -> {
                    SettingsScreen(
                        viewModel = viewModel,
                        onOpenBusinessProfile = { showBusinessProfileDialog = true },
                        onOpenSetPin = { showSetPinDialog = true },
                        onOpenChangePin = { showChangePinDialog = true },
                        onVerifyPinForAction = { callback ->
                            verifyPinTitle = "Enter PIN"
                            verifyPinCallback = callback
                            showVerifyPinDialog = true
                        },
                        onOpenResetModal = { showResetConfirmDialog = true }
                    )
                }
            }
        }
    }

    // Top Overlay Floating Action Button Layer (Floats OVER App Bar and Bottom Navigation Bar)
    when (currentScreen) {
        Screen.Parties -> {
            MovableFab(
                onClick = {
                    addPartyIsCategory = false
                    addPartyInitialName = ""
                    addPartyInitialPhone = ""
                    addPartyInitialImage = null
                    showAddPartyDialog = true
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 80.dp, end = 16.dp),
                containerColor = PrimaryBlue,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Party", modifier = Modifier.size(28.dp))
            }
        }
        Screen.Expenses -> {
            MovableFab(
                onClick = {
                    addPartyIsCategory = true
                    addPartyInitialName = ""
                    addPartyInitialPhone = ""
                    addPartyInitialImage = null
                    showAddPartyDialog = true
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 80.dp, end = 16.dp),
                containerColor = PrimaryBlue,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Category", modifier = Modifier.size(28.dp))
            }
        }
        Screen.ExpenseDetail -> {
            MovableFab(
                onClick = {
                    txnDialogType = "Expense"
                    txnDialogPrefillName = selectedCategoryName
                    txnDialogPrefillAmount = 0.0
                    txnDialogIdToEdit = null
                    txnDialogInitialDate = null
                    txnDialogInitialDesc = null
                    txnDialogInitialMode = null
                    txnDialogInitialBankName = null
                    showTransactionDialog = true
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 80.dp, end = 16.dp),
                containerColor = PrimaryBlue,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Expense", modifier = Modifier.size(28.dp))
            }
        }
        Screen.PartyDetail -> {
            var isFabExpanded by remember { mutableStateOf(false) }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 80.dp, end = 16.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isFabExpanded) {
                    SmallFloatingActionButton(
                        onClick = {
                            isFabExpanded = false
                            txnDialogType = "Pay In"
                            txnDialogPrefillName = selectedPartyName
                            txnDialogPrefillAmount = 0.0
                            txnDialogIdToEdit = null
                            txnDialogInitialDate = null
                            txnDialogInitialDesc = null
                            txnDialogInitialMode = null
                            txnDialogInitialBankName = null
                            showTransactionDialog = true
                        },
                        containerColor = IncomeGreen,
                        contentColor = Color.White
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Pay In", fontWeight = FontWeight.Bold, fontSize = AppTypography.metaSize)
                            Icon(Icons.Default.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }

                    SmallFloatingActionButton(
                        onClick = {
                            isFabExpanded = false
                            txnDialogType = "Pay Out"
                            txnDialogPrefillName = selectedPartyName
                            txnDialogPrefillAmount = 0.0
                            txnDialogIdToEdit = null
                            txnDialogInitialDate = null
                            txnDialogInitialDesc = null
                            txnDialogInitialMode = null
                            txnDialogInitialBankName = null
                            showTransactionDialog = true
                        },
                        containerColor = ExpenseRed,
                        contentColor = Color.White
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Pay Out", fontWeight = FontWeight.Bold, fontSize = AppTypography.metaSize)
                            Icon(Icons.Default.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                MovableFab(
                    onClick = { isFabExpanded = !isFabExpanded },
                    containerColor = PrimaryBlue,
                    contentColor = Color.White
                ) {
                    Icon(
                        imageVector = if (isFabExpanded) Icons.Default.Close else Icons.Default.Add,
                        contentDescription = "Expand FAB",
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
        else -> {}
    }
}

    // --- DIALOGS ---

    // 1. Transaction Dialog (Pay In / Pay Out / Expense)
    if (showTransactionDialog) {
        TransactionDialog(
            type = txnDialogType,
            prefillName = txnDialogPrefillName,
            prefillAmount = txnDialogPrefillAmount,
            idToEdit = txnDialogIdToEdit,
            initialDate = txnDialogInitialDate,
            initialDesc = txnDialogInitialDesc,
            initialMode = txnDialogInitialMode,
            initialBankName = txnDialogInitialBankName,
            banks = banks,
            partySuggestions = parties.map { it.name },
            categorySuggestions = categories.map { it.name },
            getBankBalance = { viewModel.getBankBalance(it) },
            getPartyBalance = { viewModel.getPartyBalance(it) },
            getCategoryExpenseTotal = { viewModel.getCategoryExpenseTotal(it) },
            onDismiss = { showTransactionDialog = false },
            onAddNewParty = {
                addPartyIsCategory = (txnDialogType == "Expense")
                addPartyInitialName = ""
                addPartyInitialPhone = ""
                addPartyInitialImage = null
                showAddPartyDialog = true
            },
            onSave = { name, date, desc, amount, mode, bankName, idToEdit ->
                val success = viewModel.saveTransaction(
                    type = txnDialogType,
                    partyOrCat = name,
                    date = date,
                    desc = desc,
                    amount = amount,
                    mode = mode,
                    bankName = bankName,
                    idToEdit = idToEdit
                )
                if (success) {
                    showTransactionDialog = false

                    // Trigger WhatsApp receipt if phone exists
                    val p = parties.find { it.name.trim().equals(name.trim(), ignoreCase = true) }
                    if (p != null && !p.phone.isNullOrBlank() && (txnDialogType == "Pay In" || txnDialogType == "Pay Out")) {
                        whatsappReceiptPartyName = p.name
                        whatsappReceiptPhone = p.phone
                        whatsappReceiptType = if (txnDialogType == "Pay In") "IN" else "OUT"
                        whatsappReceiptAmount = amount
                        showWhatsappReceiptDialog = true
                    }
                }
            }
        )
    }

    // 2. Add / Edit Party or Category Dialog
    if (showAddPartyDialog) {
        AddPartyDialog(
            isExpenseCategory = addPartyIsCategory,
            initialName = addPartyInitialName,
            initialPhone = addPartyInitialPhone,
            initialImage = addPartyInitialImage,
            existingSuggestions = if (addPartyIsCategory) categories.map { it.name } else parties.map { it.name },
            existingPartiesList = parties,
            getPartyBalance = { viewModel.getPartyBalance(it) },
            getCategoryExpenseTotal = { viewModel.getCategoryExpenseTotal(it) },
            onDismiss = { showAddPartyDialog = false },
            onSave = { name, phone, image ->
                val success = if (addPartyIsCategory) {
                    viewModel.saveCategory(name, image, addPartyInitialName.ifEmpty { null })
                } else {
                    viewModel.saveParty(name, phone, image, addPartyInitialName.ifEmpty { null })
                }
                if (success) {
                    showAddPartyDialog = false
                }
                success
            }
        )
    }

    // 3. Add / Edit Bank Dialog
    if (showAddBankDialog) {
        AddBankDialog(
            initialName = addBankInitialName,
            initialAccountType = addBankInitialType,
            initialBalance = addBankInitialBalance,
            isEdit = addBankIsEdit,
            onDismiss = { showAddBankDialog = false },
            onSave = { name, accountType, balance ->
                val success = viewModel.saveBank(name, accountType, balance, if (addBankIsEdit) addBankInitialName else null)
                if (success) {
                    showAddBankDialog = false
                }
                true
            }
        )
    }

    // 4. Transfer Money Dialog
    if (showTransferDialog) {
        TransferDialog(
            banks = banks,
            onDismiss = { showTransferDialog = false },
            onSave = { type, fromBank, toBank, amount, date, note ->
                val success = viewModel.saveTransfer(type, fromBank, toBank, amount, date, note)
                if (success) {
                    showTransferDialog = false
                }
            }
        )
    }

    // 5. Adjust Cash Dialog
    if (showAdjustCashDialog) {
        AdjustCashDialog(
            onDismiss = { showAdjustCashDialog = false },
            onSave = { type, amount, reason, date ->
                val success = viewModel.saveCashAdjustment(type, amount, reason, date)
                if (success) {
                    showAdjustCashDialog = false
                }
            }
        )
    }

    // 6. Business Profile Dialog
    if (showBusinessProfileDialog) {
        BusinessProfileDialog(
            initialName = settings.businessName,
            initialOwner = settings.ownerName,
            initialPhone = settings.phone,
            initialEmail = settings.email,
            initialAddress = settings.address,
            initialGst = settings.gst,
            onDismiss = { showBusinessProfileDialog = false },
            onSave = { name, owner, phone, email, address, gst ->
                val success = viewModel.saveBusinessProfile(name, owner, phone, email, address, gst)
                if (success) {
                    showBusinessProfileDialog = false
                }
            }
        )
    }

    // 7. Set PIN Dialog
    if (showSetPinDialog) {
        SetPinDialog(
            onDismiss = { showSetPinDialog = false },
            onSave = { pin ->
                val success = viewModel.setPin(pin)
                if (success) {
                    showSetPinDialog = false
                }
            }
        )
    }

    // 8. Change PIN Dialog
    if (showChangePinDialog) {
        SetPinDialog(
            onDismiss = { showChangePinDialog = false },
            onSave = { pin ->
                val success = viewModel.setPin(pin)
                if (success) {
                    showChangePinDialog = false
                }
            }
        )
    }

    // 9. Verify PIN Dialog
    if (showVerifyPinDialog) {
        VerifyPinDialog(
            title = verifyPinTitle,
            targetLength = settings.pin?.length ?: 4,
            onDismiss = { showVerifyPinDialog = false },
            onVerify = { enteredPin ->
                val isCorrect = viewModel.verifyPin(enteredPin)
                if (isCorrect) {
                    showVerifyPinDialog = false
                    verifyPinCallback?.invoke()
                }
                isCorrect
            }
        )
    }

    // 10. Reset Confirm Dialog
    if (showResetConfirmDialog) {
        ResetConfirmDialog(
            isPinSet = !settings.pin.isNullOrEmpty(),
            targetPinLength = settings.pin?.length ?: 4,
            onDismiss = { showResetConfirmDialog = false },
            onConfirm = { enteredPin ->
                if (!settings.pin.isNullOrEmpty()) {
                    val isCorrect = viewModel.verifyPin(enteredPin)
                    if (isCorrect) {
                        viewModel.resetAllData()
                        showResetConfirmDialog = false
                        currentScreen = Screen.Dashboard
                    }
                    isCorrect
                } else {
                    viewModel.resetAllData()
                    showResetConfirmDialog = false
                    currentScreen = Screen.Dashboard
                    true
                }
            }
        )
    }

    // 11. WhatsApp Receipt Dialog
    if (showWhatsappReceiptDialog) {
        WhatsappReceiptDialog(
            partyName = whatsappReceiptPartyName,
            phone = whatsappReceiptPhone,
            type = whatsappReceiptType,
            amount = whatsappReceiptAmount,
            businessName = settings.businessName,
            businessPhone = settings.phone,
            templates = whatsappTemplates,
            onAddTemplate = { viewModel.addWhatsappTemplate(it) },
            onDismiss = { showWhatsappReceiptDialog = false }
        )
    }

    // 12. Confirm Delete Dialog
    if (showConfirmDeleteDialog) {
        ConfirmDeleteDialog(
            title = confirmDeleteTitle,
            message = confirmDeleteMessage,
            isPinSet = !settings.pin.isNullOrEmpty(),
            targetPinLength = settings.pin?.length ?: 4,
            onDismiss = { showConfirmDeleteDialog = false },
            onConfirm = { enteredPin ->
                if (!settings.pin.isNullOrEmpty()) {
                    val isCorrect = viewModel.verifyPin(enteredPin)
                    if (isCorrect) {
                        confirmDeleteCallback?.invoke()
                        showConfirmDeleteDialog = false
                    }
                    isCorrect
                } else {
                    confirmDeleteCallback?.invoke()
                    showConfirmDeleteDialog = false
                    true
                }
            }
        )
    }
  }
}

@Composable
fun GlassmorphicFluidNavigationBar(
    mainScreens: List<Screen>,
    currentScreen: Screen,
    onScreenSelected: (Screen) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeScreen = when (currentScreen) {
        Screen.PartyDetail -> Screen.Parties
        Screen.ExpenseDetail -> Screen.Expenses
        Screen.BankDetail, Screen.CashHistory -> Screen.Banking
        else -> currentScreen
    }

    val selectedIndex = mainScreens.indexOfFirst { it.route == activeScreen.route }.coerceAtLeast(0)
    val totalCount = mainScreens.size

    var isDragging by remember { mutableStateOf(false) }
    var dragPositionPx by remember { mutableStateOf(0f) }

    Surface(
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 12.dp,
                    shape = RoundedCornerShape(26.dp),
                    ambientColor = Color(0x203B82F6),
                    spotColor = Color(0x301E40AF)
                )
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xF8FFFFFF),
                            Color(0xEDE0F2FE),
                            Color(0xE6DBEAFE),
                            Color(0xF0EFF6FF)
                        )
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.95f),
                            Color(0xFF60A5FA).copy(alpha = 0.55f),
                            Color(0xFFA855F7).copy(alpha = 0.45f),
                            Color.White.copy(alpha = 0.85f)
                        )
                    ),
                    shape = RoundedCornerShape(26.dp)
                )
                .padding(all = 4.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                val itemWidthDp = maxWidth / totalCount.coerceAtLeast(1)
                val itemWidthPx = constraints.maxWidth.toFloat() / totalCount.coerceAtLeast(1)

                val targetIndexFloat = if (isDragging) {
                    ((dragPositionPx - (itemWidthPx / 2f)) / itemWidthPx).coerceIn(0f, (totalCount - 1).toFloat())
                } else {
                    selectedIndex.toFloat()
                }

                // Smooth fluid animated index
                val animIndex by animateFloatAsState(
                    targetValue = targetIndexFloat,
                    animationSpec = spring(
                        dampingRatio = if (isDragging) Spring.DampingRatioNoBouncy else 0.72f,
                        stiffness = if (isDragging) Spring.StiffnessHigh else Spring.StiffnessMediumLow
                    ),
                    label = "nav_bubble_index"
                )

                val velocityDelta = kotlin.math.abs(targetIndexFloat - animIndex)
                val stretchScaleX by animateFloatAsState(
                    targetValue = if (isDragging) 1.15f + (velocityDelta * 0.12f) else 1.0f + (velocityDelta * 0.15f),
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
                    label = "stretch_scale_x"
                )
                val stretchScaleY by animateFloatAsState(
                    targetValue = if (isDragging) 0.92f - (velocityDelta * 0.06f) else 1.0f - (velocityDelta * 0.08f),
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
                    label = "stretch_scale_y"
                )

                // 1. Fluid Glassmorphic Bubble (Animated & draggable)
                Box(
                    modifier = Modifier
                        .offset(x = itemWidthDp * animIndex)
                        .width(itemWidthDp)
                        .fillMaxHeight()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = stretchScaleX
                                scaleY = stretchScaleY
                            }
                            .shadow(
                                elevation = 6.dp,
                                shape = RoundedCornerShape(20.dp),
                                ambientColor = Color(0x352563EB),
                                spotColor = Color(0x503B82F6)
                            )
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFF2563EB).copy(alpha = 0.28f),
                                        Color(0xFF38BDF8).copy(alpha = 0.20f),
                                        Color(0xFF8B5CF6).copy(alpha = 0.12f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .border(
                                width = 1.4.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.95f),
                                        Color(0xFF38BDF8).copy(alpha = 0.75f),
                                        Color(0xFFC084FC).copy(alpha = 0.55f),
                                        Color.White.copy(alpha = 0.70f)
                                    )
                                ),
                                shape = RoundedCornerShape(20.dp)
                            )
                    ) {
                        // Glossy specular highlight
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .height(2.dp)
                                .align(Alignment.TopCenter)
                                .padding(top = 2.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.9f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                    }
                }

                // 2. Interactive Navigation items (Visual layout)
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    mainScreens.forEachIndexed { idx, screen ->
                        val isSelected = activeScreen.route == screen.route

                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.20f else 1.0f,
                            animationSpec = spring(
                                dampingRatio = 0.65f,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "icon_scale_$idx"
                        )

                        val textScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.08f else 1.0f,
                            animationSpec = spring(
                                dampingRatio = 0.65f,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "text_scale_$idx"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(vertical = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = screen.icon,
                                contentDescription = screen.title,
                                tint = if (isSelected) Color(0xFF1D4ED8) else Color(0xFF64748B),
                                modifier = Modifier
                                    .size(20.dp)
                                    .scale(iconScale)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = screen.title,
                                fontSize = AppTypography.navSize,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color(0xFF1D4ED8) else Color(0xFF64748B),
                                maxLines = 1,
                                modifier = Modifier.scale(textScale)
                            )
                        }
                    }
                }

                // Transparent top overlay capturing drag and tap gestures directly
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(totalCount) {
                            detectTapGestures { offset ->
                                if (itemWidthPx > 0f) {
                                    val idx = (offset.x / itemWidthPx).toInt().coerceIn(0, totalCount - 1)
                                    onScreenSelected(mainScreens[idx])
                                }
                            }
                        }
                        .pointerInput(totalCount) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    isDragging = true
                                    dragPositionPx = offset.x
                                },
                                onDragEnd = {
                                    isDragging = false
                                    if (itemWidthPx > 0f) {
                                        val idx = (dragPositionPx / itemWidthPx).toInt().coerceIn(0, totalCount - 1)
                                        onScreenSelected(mainScreens[idx])
                                    }
                                },
                                onDragCancel = {
                                    isDragging = false
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragPositionPx += dragAmount.x
                                    if (itemWidthPx > 0f) {
                                        val idx = (dragPositionPx / itemWidthPx).toInt().coerceIn(0, totalCount - 1)
                                        if (mainScreens[idx].route != activeScreen.route) {
                                            onScreenSelected(mainScreens[idx])
                                        }
                                    }
                                }
                            )
                        }
                )
            }
        }
    }
}
