package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.PaymentMethod
import com.example.data.TopUpRequest
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.data.WithdrawRequest
import com.example.data.formatMoney
import com.example.data.formatTimestamp
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricTile
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DangerRed
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SuccessGreen
import kotlin.math.roundToLong

@Composable
fun WalletScreen(
    initialTab: Int,
    profile: UserProfile?,
    config: AppConfig,
    paymentMethods: List<PaymentMethod>,
    transactions: List<WalletTransaction>,
    myTopUps: List<TopUpRequest>,
    myWithdraws: List<WithdrawRequest>,
    onExchangeCoins: (Long) -> Unit,
    onSubmitTopUp: (PaymentMethod, String, String, Double) -> Unit,
    onSubmitWithdraw: (PaymentMethod, String, Double) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    LaunchedEffect(initialTab) { selectedTab = initialTab.coerceIn(0, 3) }

    val sym = config.currencySymbol
    val coinBalance = profile?.coinBalance ?: 0L
    val cashBalance = profile?.cashBalance ?: 0.0

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        label = "অ্যাড / ক্যাশ ব্যালেন্স",
                        value = formatMoney(cashBalance, sym),
                        icon = Icons.Rounded.AccountBalanceWallet,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "কয়েন ব্যালেন্স",
                        value = "$coinBalance",
                        icon = Icons.Rounded.MonetizationOn,
                        accent = CoinGold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 4),
                        modifier = Modifier.testTag("wallet_tab_exchange")
                    ) { Text("এক্সচেঞ্জ", maxLines = 1) }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 4),
                        modifier = Modifier.testTag("wallet_tab_topup")
                    ) { Text("টপ-আপ", maxLines = 1) }
                    SegmentedButton(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        shape = SegmentedButtonDefaults.itemShape(2, 4),
                        modifier = Modifier.testTag("wallet_tab_withdraw")
                    ) { Text("উইথড্র", maxLines = 1) }
                    SegmentedButton(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        shape = SegmentedButtonDefaults.itemShape(3, 4),
                        modifier = Modifier.testTag("wallet_tab_history")
                    ) { Text("হিস্টোরি", maxLines = 1) }
                }
            }

            when (selectedTab) {
                0 -> item {
                    CoinExchangeCard(
                        coinBalance = coinBalance,
                        coinsPerUnit = config.coinsPerUnit,
                        symbol = sym,
                        onExchange = onExchangeCoins
                    )
                }
                1 -> item {
                    TopUpFormCard(
                        methods = paymentMethods.filter { it.enabled && it.supportsTopUp },
                        minTopUp = config.minTopUpAmount,
                        symbol = sym,
                        onCopy = { num -> onNotify("নম্বর কপি করা হয়েছে: $num") },
                        onSubmit = onSubmitTopUp
                    )
                }
                2 -> item {
                    WithdrawFormCard(
                        methods = paymentMethods.filter { it.enabled && it.supportsWithdraw },
                        cashBalance = cashBalance,
                        config = config,
                        onSubmit = onSubmitWithdraw
                    )
                }
                else -> {
                    if (myWithdraws.isNotEmpty()) {
                        item {
                            Text("উইথড্র রিকোয়েস্ট (${myWithdraws.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        items(myWithdraws, key = { "w_${it.id}" }) { w ->
                            WithdrawHistoryCard(w, sym)
                        }
                    }
                    if (myTopUps.isNotEmpty()) {
                        item {
                            Text("টপ-আপ রিকোয়েস্ট (${myTopUps.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        items(myTopUps, key = { "t_${it.id}" }) { t ->
                            TopUpHistoryCard(t, sym)
                        }
                    }
                    item {
                        Text("লেনদেন বিবরণী (${transactions.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    if (transactions.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "এখনো কোনো লেনদেন নেই",
                                subtitle = "অ্যাড দেখে, জব করে বা টপ-আপ করলে এখানে দেখাবে।",
                                showIllustration = false
                            )
                        }
                    } else {
                        items(transactions, key = { "tx_${it.id}" }) { tx ->
                            TransactionRowCard(tx, sym)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun CoinExchangeCard(
    coinBalance: Long,
    coinsPerUnit: Long,
    symbol: String,
    onExchange: (Long) -> Unit
) {
    var coinsInput by remember { mutableStateOf(coinsPerUnit.toString()) }
    val coinsToSpend = coinsInput.toLongOrNull() ?: 0L
    val safeRate = coinsPerUnit.coerceAtLeast(1L)
    val convertedCash = ((coinsToSpend.toDouble() / safeRate.toDouble()) * 100.0).roundToLong() / 100.0
    val valid = coinsToSpend >= safeRate && coinsToSpend <= coinBalance

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CurrencyExchange, contentDescription = null, tint = CoinGold)
                Spacer(Modifier.width(8.dp))
                Text("কয়েন ভাঙিয়ে ব্যালেন্স নিন", style = MaterialTheme.typography.titleLarge)
            }
            Text(
                text = "বর্তমান রেট: $safeRate কয়েন = ${formatMoney(1.0, symbol)}। এই ব্যালেন্স দিয়ে নিজের অ্যাড রান, জব পোস্ট অথবা উইথড্র করতে পারবেন।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = coinsInput,
                onValueChange = { coinsInput = it.filter(Char::isDigit) },
                label = { Text("কত কয়েন ভাঙাবেন?") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("exchange_coins_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(safeRate, safeRate * 5, coinBalance).distinct().filter { it > 0 }.forEach { preset ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { coinsInput = preset.toString() }
                    ) {
                        Text(
                            text = if (preset == coinBalance) "সব ($preset)" else "$preset",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("আপনি পাবেন", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        text = formatMoney(convertedCash, symbol),
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Button(
                onClick = { onExchange(coinsToSpend) },
                enabled = valid,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("exchange_submit_btn")
            ) {
                Text("এক্সচেঞ্জ সম্পন্ন করুন", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun TopUpFormCard(
    methods: List<PaymentMethod>,
    minTopUp: Double,
    symbol: String,
    onCopy: (String) -> Unit,
    onSubmit: (PaymentMethod, String, String, Double) -> Unit
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var selectedMethod by remember(methods) { mutableStateOf(methods.firstOrNull()) }
    var senderAccount by remember { mutableStateOf("") }
    var txId by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf(minTopUp.toLong().toString()) }

    val amount = amountStr.toDoubleOrNull() ?: 0.0

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("ব্যালেন্স টপ-আপ করুন", style = MaterialTheme.typography.titleLarge)
            if (methods.isEmpty()) {
                EmptyStateCard(
                    title = "কোনো টপ-আপ মেথড চালু নেই",
                    subtitle = "এডমিন প্যানেল থেকে bKash / Nagad / Rocket / USDT মেথড যোগ করুন।",
                    showIllustration = false
                )
            } else {
                Text("পেমেন্ট মেথড নির্বাচন করুন:", style = MaterialTheme.typography.labelMedium)
                methods.forEach { method ->
                    val isSelected = selectedMethod?.id == method.id
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedMethod = method }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${method.name} (${method.accountType})", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = method.accountNumber,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily)
                                )
                                if (method.instructions.isNotBlank()) {
                                    Text(method.instructions, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(method.accountNumber))
                                onCopy(method.accountNumber)
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "নম্বর কপি")
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("পরিমাণ (সর্বনিম্ন ${formatMoney(minTopUp, symbol)})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = senderAccount,
                    onValueChange = { senderAccount = it },
                    label = { Text("আপনার প্রেরক নম্বর / ওয়ালেট") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = txId,
                    onValueChange = { txId = it },
                    label = { Text("Transaction ID (TxID)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        selectedMethod?.let { m ->
                            onSubmit(m, senderAccount, txId, amount)
                            senderAccount = ""
                            txId = ""
                        }
                    },
                    enabled = selectedMethod != null && amount >= minTopUp && senderAccount.trim().length >= 3 && txId.trim().length >= 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("topup_submit_btn")
                ) {
                    Text("টপ-আপ রিকোয়েস্ট পাঠান", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun WithdrawFormCard(
    methods: List<PaymentMethod>,
    cashBalance: Double,
    config: AppConfig,
    onSubmit: (PaymentMethod, String, Double) -> Unit
) {
    val sym = config.currencySymbol
    var selectedMethod by remember(methods) { mutableStateOf(methods.firstOrNull()) }
    var accountNumber by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf(config.minWithdrawAmount.toLong().toString()) }

    val gross = amountStr.toDoubleOrNull() ?: 0.0
    val commPct = config.withdrawCommissionPercent.coerceIn(0.0, 50.0)
    val commAmt = ((gross * commPct / 100.0) * 100.0).roundToLong() / 100.0
    val netAmt = ((gross - commAmt) * 100.0).roundToLong() / 100.0
    val canSubmit = selectedMethod != null &&
        gross >= config.minWithdrawAmount &&
        gross <= cashBalance &&
        accountNumber.trim().length >= 4

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("উইথড্র রিকোয়েস্ট", style = MaterialTheme.typography.titleLarge)
            }
            if (methods.isEmpty()) {
                EmptyStateCard(
                    title = "কোনো উইথড্র মেথড চালু নেই",
                    subtitle = "এডমিন প্যানেল থেকে উইথড্র পেমেন্ট মেথড যুক্ত করুন।",
                    showIllustration = false
                )
            } else {
                Text("উইথড্র মেথড বেছে নিন:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    methods.forEach { method ->
                        val active = selectedMethod?.id == method.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedMethod = method }
                        ) {
                            Text(
                                text = method.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = accountNumber,
                    onValueChange = { accountNumber = it },
                    label = { Text("${selectedMethod?.name ?: ""} অ্যাকাউন্ট নম্বর") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("withdraw_account_input")
                )
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("পরিমাণ (সর্বনিম্ন ${formatMoney(config.minWithdrawAmount, sym)})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("withdraw_amount_input")
                )

                // Live Commission Breakdown
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BreakdownRow("উইথড্র পরিমাণ", formatMoney(gross, sym))
                        BreakdownRow("এডমিন কমিশন ($commPct%)", "-${formatMoney(commAmt, sym)}", DangerRed)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        BreakdownRow(
                            "আপনি পাবেন (নেট)",
                            formatMoney(netAmt.coerceAtLeast(0.0), sym),
                            SuccessGreen,
                            bold = true
                        )
                    }
                }

                Button(
                    onClick = {
                        selectedMethod?.let { m ->
                            onSubmit(m, accountNumber, gross)
                            accountNumber = ""
                        }
                    },
                    enabled = canSubmit,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("withdraw_submit_btn")
                ) {
                    Text("উইথড্র সাবমিট করুন", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun BreakdownRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = MonoFontFamily,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
            ),
            color = valueColor
        )
    }
}

@Composable
private fun WithdrawHistoryCard(w: WithdrawRequest, sym: String) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${w.methodName} • ${w.accountNumber}", style = MaterialTheme.typography.titleSmall)
                StatusPill(w.status)
            }
            Text(
                text = "মোট: ${formatMoney(w.grossAmount, sym)} • কমিশন: ${formatMoney(w.commissionAmount, sym)} (${w.commissionPercent}%) • নেট: ${formatMoney(w.netAmount, sym)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(formatTimestamp(w.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TopUpHistoryCard(t: TopUpRequest, sym: String) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("${t.methodName} • ${formatMoney(t.amount, sym)}", style = MaterialTheme.typography.titleSmall)
                Text("TxID: ${t.transactionId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatTimestamp(t.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            StatusPill(t.status)
        }
    }
}

@Composable
private fun TransactionRowCard(tx: WalletTransaction, sym: String) {
    val isPositive = tx.coinDelta > 0 || tx.cashDelta > 0
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background((if (isPositive) SuccessGreen else DangerRed).copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPositive) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = null,
                    tint = if (isPositive) SuccessGreen else DangerRed,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(tx.title, style = MaterialTheme.typography.bodyMedium)
                Text(formatTimestamp(tx.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = Alignment.End) {
                if (tx.coinDelta != 0L) {
                    Text(
                        text = "${if (tx.coinDelta > 0) "+" else ""}${tx.coinDelta} কয়েন",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                        color = if (tx.coinDelta > 0) SuccessGreen else DangerRed
                    )
                }
                if (tx.cashDelta != 0.0) {
                    Text(
                        text = "${if (tx.cashDelta > 0) "+" else "-"}${formatMoney(kotlin.math.abs(tx.cashDelta), sym)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                        color = if (tx.cashDelta > 0) SuccessGreen else DangerRed
                    )
                }
            }
        }
    }
}
