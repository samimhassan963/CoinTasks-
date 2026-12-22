package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.PaymentMethod
import com.example.ui.components.EmptyStateCard

@Composable
fun AdminAppSetupCard(
    currentConfig: AppConfig,
    onSaveConfig: (AppConfig) -> Unit
) {
    var adsterraDirect by remember(currentConfig) { mutableStateOf(currentConfig.adsterraDirectUrl) }
    var adsterraBanner by remember(currentConfig) { mutableStateOf(currentConfig.adsterraBannerUrl) }
    var monetagUrl by remember(currentConfig) { mutableStateOf(currentConfig.monetagSmartlinkUrl) }
    var monetagZone by remember(currentConfig) { mutableStateOf(currentConfig.monetagZoneId) }
    var adsterraReward by remember(currentConfig) { mutableStateOf(currentConfig.adsterraRewardCoins.toString()) }
    var monetagReward by remember(currentConfig) { mutableStateOf(currentConfig.monetagRewardCoins.toString()) }
    var adDuration by remember(currentConfig) { mutableStateOf(currentConfig.adDurationSeconds.toString()) }
    var dailyLimit by remember(currentConfig) { mutableStateOf(currentConfig.dailyAdLimit.toString()) }
    var coinsPerUnit by remember(currentConfig) { mutableStateOf(currentConfig.coinsPerUnit.toString()) }
    var currencySymbol by remember(currentConfig) { mutableStateOf(currentConfig.currencySymbol) }
    var minWithdraw by remember(currentConfig) { mutableStateOf(currentConfig.minWithdrawAmount.toString()) }
    var withdrawComm by remember(currentConfig) { mutableStateOf(currentConfig.withdrawCommissionPercent.toString()) }
    var minTopUp by remember(currentConfig) { mutableStateOf(currentConfig.minTopUpAmount.toString()) }
    var costPerView by remember(currentConfig) { mutableStateOf(currentConfig.costPerAdView.toString()) }
    var jobFee by remember(currentConfig) { mutableStateOf(currentConfig.jobPlatformFeePercent.toString()) }
    var noticeText by remember(currentConfig) { mutableStateOf(currentConfig.noticeText) }
    var maintenance by remember(currentConfig) { mutableStateOf(currentConfig.maintenanceMode) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Adsterra ও Monetag সেটআপ", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = adsterraDirect,
                onValueChange = { adsterraDirect = it },
                label = { Text("Adsterra Direct Link (https://...)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = adsterraBanner,
                onValueChange = { adsterraBanner = it },
                label = { Text("Adsterra Banner / Offer URL (https://...)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = monetagUrl,
                onValueChange = { monetagUrl = it },
                label = { Text("Monetag Smartlink URL (https://...)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = monetagZone,
                onValueChange = { monetagZone = it },
                label = { Text("Monetag Zone ID (ঐচ্ছিক রেফারেন্স)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = adsterraReward,
                    onValueChange = { adsterraReward = it.filter(Char::isDigit) },
                    label = { Text("Adsterra কয়েন") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = monetagReward,
                    onValueChange = { monetagReward = it.filter(Char::isDigit) },
                    label = { Text("Monetag কয়েন") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = adDuration,
                    onValueChange = { adDuration = it.filter(Char::isDigit) },
                    label = { Text("সময় (সেকেন্ড)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = dailyLimit,
                    onValueChange = { dailyLimit = it.filter(Char::isDigit) },
                    label = { Text("দৈনিক লিমিট") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(6.dp))
            Text("উইথড্র কমিশন, রেট ও ফি সেটআপ", style = MaterialTheme.typography.titleMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = currencySymbol,
                    onValueChange = { currencySymbol = it },
                    label = { Text("কারেন্সি (৳ / $)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = coinsPerUnit,
                    onValueChange = { coinsPerUnit = it.filter(Char::isDigit) },
                    label = { Text("কয়েন / ১ ইউনিট") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = minWithdraw,
                    onValueChange = { minWithdraw = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("সর্বনিম্ন উইথড্র") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = withdrawComm,
                    onValueChange = { withdrawComm = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("উইথড্র কমিশন %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("admin_commission_input")
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = minTopUp,
                    onValueChange = { minTopUp = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("সর্বনিম্ন টপ-আপ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = costPerView,
                    onValueChange = { costPerView = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("অ্যাড খরচ/ভিউ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = jobFee,
                onValueChange = { jobFee = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("জব প্ল্যাটফর্ম ফি %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = noticeText,
                onValueChange = { noticeText = it },
                label = { Text("হোম নোটিশ / ঘোষণা") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("মেইনটেন্যান্স মোড", style = MaterialTheme.typography.titleSmall)
                Switch(checked = maintenance, onCheckedChange = { maintenance = it })
            }
            Button(
                onClick = {
                    onSaveConfig(
                        currentConfig.copy(
                            adsterraDirectUrl = adsterraDirect.trim(),
                            adsterraBannerUrl = adsterraBanner.trim(),
                            monetagSmartlinkUrl = monetagUrl.trim(),
                            monetagZoneId = monetagZone.trim(),
                            adsterraRewardCoins = adsterraReward.toLongOrNull() ?: 20L,
                            monetagRewardCoins = monetagReward.toLongOrNull() ?: 25L,
                            adDurationSeconds = adDuration.toLongOrNull() ?: 15L,
                            dailyAdLimit = dailyLimit.toLongOrNull() ?: 25L,
                            coinsPerUnit = coinsPerUnit.toLongOrNull() ?: 100L,
                            currencySymbol = currencySymbol.trim().ifBlank { "৳" },
                            minWithdrawAmount = minWithdraw.toDoubleOrNull() ?: 50.0,
                            withdrawCommissionPercent = withdrawComm.toDoubleOrNull() ?: 10.0,
                            minTopUpAmount = minTopUp.toDoubleOrNull() ?: 20.0,
                            costPerAdView = costPerView.toDoubleOrNull() ?: 0.5,
                            jobPlatformFeePercent = jobFee.toDoubleOrNull() ?: 10.0,
                            noticeText = noticeText.trim(),
                            maintenanceMode = maintenance
                        )
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("admin_save_config_btn")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("সেটআপ সংরক্ষণ করুন")
            }
        }
    }
}

@Composable
fun AdminPaymentMethodsSection(
    methods: List<PaymentMethod>,
    onSaveMethod: (PaymentMethod) -> Unit,
    onDeleteMethod: (String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("পেমেন্ট মেথডসমূহ (${methods.size})", style = MaterialTheme.typography.titleMedium)
            Button(
                onClick = { showAddDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("নতুন যোগ")
            }
        }
        if (methods.isEmpty()) {
            EmptyStateCard(
                title = "কোনো পেমেন্ট মেথড নেই",
                subtitle = "bKash, Nagad, Rocket বা USDT যোগ করুন যাতে ইউজাররা টপ-আপ ও উইথড্র করতে পারে।",
                showIllustration = false
            )
        } else {
            methods.forEach { method ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${method.name} (${method.accountType})", style = MaterialTheme.typography.titleSmall)
                            Text(method.accountNumber, style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = buildString {
                                    if (method.supportsTopUp) append("টপ-আপ ")
                                    if (method.supportsWithdraw) append("• উইথড্র")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = method.enabled,
                            onCheckedChange = { onSaveMethod(method.copy(enabled = it)) }
                        )
                        IconButton(onClick = { onDeleteMethod(method.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("bKash") }
        var number by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("PERSONAL") }
        var instructions by remember { mutableStateOf("Send Money করে Transaction ID দিন") }
        var topUp by remember { mutableStateOf(true) }
        var withdraw by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("নতুন পেমেন্ট মেথড") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("মেথডের নাম (bKash/Nagad/USDT)") }, singleLine = true)
                    OutlinedTextField(value = number, onValueChange = { number = it }, label = { Text("অ্যাকাউন্ট / ওয়ালেট নম্বর") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("PERSONAL", "AGENT", "MERCHANT", "CRYPTO").forEach { t ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (type == t) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                onClick = { type = t }
                            ) {
                                Text(
                                    text = t.take(4),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (type == t) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("নির্দেশনা") }, maxLines = 2)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("টপ-আপ সমর্থিত")
                        Switch(checked = topUp, onCheckedChange = { topUp = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("উইথড্র সমর্থিত")
                        Switch(checked = withdraw, onCheckedChange = { withdraw = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAddDialog = false
                        onSaveMethod(
                            PaymentMethod(
                                name = name,
                                accountNumber = number,
                                accountType = type,
                                instructions = instructions,
                                supportsTopUp = topUp,
                                supportsWithdraw = withdraw,
                                enabled = true
                            )
                        )
                    },
                    enabled = name.trim().length >= 2 && number.trim().length >= 3
                ) { Text("সংরক্ষণ") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("বাতিল") } }
        )
    }
}
