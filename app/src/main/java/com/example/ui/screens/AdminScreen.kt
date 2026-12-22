package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AdCampaign
import com.example.data.AppConfig
import com.example.data.JobSubmission
import com.example.data.MicroJob
import com.example.data.PaymentMethod
import com.example.data.TopUpRequest
import com.example.data.UserProfile
import com.example.data.WithdrawRequest
import com.example.data.formatMoney
import com.example.data.formatTimestamp
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricTile
import com.example.ui.components.StatusPill
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DangerRed
import com.example.ui.theme.SuccessGreen

@Composable
fun AdminScreen(
    config: AppConfig,
    paymentMethods: List<PaymentMethod>,
    users: List<UserProfile>,
    withdraws: List<WithdrawRequest>,
    topUps: List<TopUpRequest>,
    ads: List<AdCampaign>,
    jobs: List<MicroJob>,
    submissions: List<JobSubmission>,
    onSaveConfig: (AppConfig) -> Unit,
    onSavePaymentMethod: (PaymentMethod) -> Unit,
    onDeletePaymentMethod: (String) -> Unit,
    onReviewWithdraw: (WithdrawRequest, Boolean, String) -> Unit,
    onReviewTopUp: (TopUpRequest, Boolean, String) -> Unit,
    onReviewSubmission: (JobSubmission, Boolean, String) -> Unit,
    onToggleBan: (UserProfile, Boolean) -> Unit,
    onAdjustBalance: (UserProfile, Long, Double, String) -> Unit,
    onDeleteAd: (String) -> Unit,
    onDeleteJob: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("ওভারভিউ", "সেটআপ", "উইথড্র", "টপ-আপ", "পেমেন্ট", "ইউজার/কাজ")
    val sym = config.currencySymbol
    val totalCommission = withdraws.filter { it.status == "APPROVED" }.sumOf { it.commissionAmount }
    val pendingWithdraws = withdraws.count { it.status == "PENDING" }
    val pendingTopUps = topUps.count { it.status == "PENDING" }
    var adjustTarget by remember { mutableStateOf<UserProfile?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 12.dp
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                MetricTile("মোট ইউজার", "${users.size}", Icons.Rounded.Group, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                MetricTile("কমিশন আয়", formatMoney(totalCommission, sym), Icons.Rounded.AccountBalance, CoinGold, Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                MetricTile("পেন্ডিং উইথড্র", "$pendingWithdraws", Icons.Rounded.Payments, DangerRed, Modifier.weight(1f))
                                MetricTile("পেন্ডিং টপ-আপ", "$pendingTopUps", Icons.Rounded.AddCard, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                MetricTile("অ্যাড ক্যাম্পেইন", "${ads.size}", Icons.Rounded.Campaign, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                MetricTile("মাইক্রো জব", "${jobs.size}", Icons.Rounded.WorkOutline, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                            }
                        }
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "বর্তমান উইথড্র কমিশন: ${config.withdrawCommissionPercent}% • এক্সচেঞ্জ রেট: ${config.coinsPerUnit} কয়েন = ${formatMoney(1.0, sym)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                    1 -> item {
                        AdminAppSetupCard(
                            currentConfig = config,
                            onSaveConfig = onSaveConfig
                        )
                    }
                    2 -> {
                        if (withdraws.isEmpty()) {
                            item { EmptyStateCard("কোনো উইথড্র রিকোয়েস্ট নেই", "ইউজাররা উইথড্র পাঠালে এখানে দেখাবে।", false) }
                        } else {
                            items(withdraws, key = { it.id }) { req ->
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${req.userName} • ${req.methodName}", style = MaterialTheme.typography.titleSmall)
                                            StatusPill(req.status)
                                        }
                                        Text("নম্বর: ${req.accountNumber}", style = MaterialTheme.typography.labelSmall)
                                        Text(
                                            text = "মোট: ${formatMoney(req.grossAmount, sym)} | কমিশন (${req.commissionPercent}%): ${formatMoney(req.commissionAmount, sym)} | দিতে হবে: ${formatMoney(req.netAmount, sym)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(formatTimestamp(req.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (req.status == "PENDING") {
                                            Spacer(Modifier.height(6.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = { onReviewWithdraw(req, true, "পরিশোধ সম্পন্ন") },
                                                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) {
                                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("অনুমোদন")
                                                }
                                                OutlinedButton(
                                                    onClick = { onReviewWithdraw(req, false, "বাতিল ও রিফান্ড") },
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Close, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("বাতিল", color = DangerRed)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    3 -> {
                        if (topUps.isEmpty()) {
                            item { EmptyStateCard("কোনো টপ-আপ রিকোয়েস্ট নেই", "ইউজাররা টপ-আপ পাঠালে এখানে যাচাই করে অনুমোদন করুন।", false) }
                        } else {
                            items(topUps, key = { it.id }) { req ->
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${req.userName} • ${formatMoney(req.amount, sym)}", style = MaterialTheme.typography.titleSmall)
                                            StatusPill(req.status)
                                        }
                                        Text("মেথড: ${req.methodName} | প্রেরক: ${req.accountInfo}", style = MaterialTheme.typography.bodySmall)
                                        Text("TxID: ${req.transactionId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        if (req.status == "PENDING") {
                                            Spacer(Modifier.height(6.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = { onReviewTopUp(req, true, "ভেরিফাইড") },
                                                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) { Text("অনুমোদন") }
                                                OutlinedButton(
                                                    onClick = { onReviewTopUp(req, false, "TxID মেলেনি") },
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.weight(1f).height(48.dp)
                                                ) { Text("বাতিল", color = DangerRed) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    4 -> item {
                        AdminPaymentMethodsSection(
                            methods = paymentMethods,
                            onSaveMethod = onSavePaymentMethod,
                            onDeleteMethod = onDeletePaymentMethod
                        )
                    }
                    else -> {
                        item { Text("ইউজারসমূহ (${users.size})", style = MaterialTheme.typography.titleMedium) }
                        items(users, key = { "u_${it.id}" }) { u ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.displayName + if (u.banned) " (স্থগিত)" else "", style = MaterialTheme.typography.titleSmall)
                                        val contactLine = if (u.phoneNumber.isNotBlank()) "📞 ${u.phoneNumber} • ${u.email}" else u.email
                                        Text(contactLine, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("কয়েন: ${u.coinBalance} | ক্যাশ: ${formatMoney(u.cashBalance, sym)}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    TextButton(onClick = { adjustTarget = u }) { Text("ব্যালেন্স") }
                                    IconButton(onClick = { onToggleBan(u, !u.banned) }) {
                                        Icon(
                                            Icons.Rounded.Block,
                                            contentDescription = "সাসপেন্ড টগল",
                                            tint = if (u.banned) DangerRed else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (submissions.any { it.status == "PENDING" }) {
                            item { Text("পেন্ডিং জব সাবমিশন", style = MaterialTheme.typography.titleMedium) }
                            items(submissions.filter { it.status == "PENDING" }, key = { "s_${it.id}" }) { sub ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("${sub.workerName} -> ${sub.jobTitle} (+${sub.rewardCoins})", style = MaterialTheme.typography.titleSmall)
                                        Text("প্রুফ: ${sub.proofText}", style = MaterialTheme.typography.bodySmall)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { onReviewSubmission(sub, true, "এডমিন অনুমোদিত") }, modifier = Modifier.weight(1f).height(48.dp)) { Text("পে-আউট অনুমোদন") }
                                            OutlinedButton(onClick = { onReviewSubmission(sub, false, "বাতিল") }, modifier = Modifier.weight(1f).height(48.dp)) { Text("বাতিল", color = DangerRed) }
                                        }
                                    }
                                }
                            }
                        }

                        if (ads.isNotEmpty()) {
                            item { Text("অ্যাড ক্যাম্পেইনসমূহ (${ads.size})", style = MaterialTheme.typography.titleMedium) }
                            items(ads, key = { "ad_${it.id}" }) { ad ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(ad.title, style = MaterialTheme.typography.titleSmall)
                                            Text("${ad.completedViews}/${ad.totalViews} ভিউ • ${ad.status}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        IconButton(onClick = { onDeleteAd(ad.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "অ্যাড ডিলিট", tint = DangerRed)
                                        }
                                    }
                                }
                            }
                        }

                        if (jobs.isNotEmpty()) {
                            item { Text("জবসমূহ (${jobs.size})", style = MaterialTheme.typography.titleMedium) }
                            items(jobs, key = { "jb_${it.id}" }) { job ->
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(job.title, style = MaterialTheme.typography.titleSmall)
                                            Text("${job.completedSlots}/${job.totalSlots} স্লট • ${job.status}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        IconButton(onClick = { onDeleteJob(job.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "জব ডিলিট", tint = DangerRed)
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

    adjustTarget?.let { user ->
        var coinDeltaStr by remember { mutableStateOf("0") }
        var cashDeltaStr by remember { mutableStateOf("0") }
        var note by remember { mutableStateOf("এডমিন বোনাস") }
        AlertDialog(
            onDismissRequest = { adjustTarget = null },
            title = { Text("${user.displayName} - ব্যালেন্স সমন্বয়") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = coinDeltaStr,
                        onValueChange = { coinDeltaStr = it },
                        label = { Text("কয়েন পরিবর্তন (+/-)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = cashDeltaStr,
                        onValueChange = { cashDeltaStr = it },
                        label = { Text("ক্যাশ পরিবর্তন (+/-)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("নোট") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cd = coinDeltaStr.toLongOrNull() ?: 0L
                    val cashD = cashDeltaStr.toDoubleOrNull() ?: 0.0
                    adjustTarget = null
                    onAdjustBalance(user, cd, cashD, note)
                }) { Text("আপডেট") }
            },
            dismissButton = { TextButton(onClick = { adjustTarget = null }) { Text("বাতিল") } }
        )
    }
}
