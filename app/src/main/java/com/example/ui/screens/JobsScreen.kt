package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.JobSubmission
import com.example.data.MicroJob
import com.example.data.UserProfile
import com.example.data.formatMoney
import com.example.data.formatTimestamp
import com.example.ui.components.CoinBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.DangerRed
import com.example.ui.theme.SuccessGreen

@Composable
fun JobsScreen(
    profile: UserProfile?,
    config: AppConfig,
    activeJobs: List<MicroJob>,
    myJobs: List<MicroJob>,
    mySubmissions: List<JobSubmission>,
    ownerSubmissions: List<JobSubmission>,
    currentUserId: String,
    onCreateJob: (title: String, instructions: String, proofHint: String, targetUrl: String, rewardCoins: Long, totalSlots: Long) -> Unit,
    onSubmitProof: (MicroJob, String) -> Unit,
    onReviewSubmission: (JobSubmission, Boolean, String) -> Unit,
    onDeleteJob: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateJob by remember { mutableStateOf(false) }
    var selectedJobForProof by remember { mutableStateOf<MicroJob?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 3),
                    modifier = Modifier.testTag("jobs_tab_browse")
                ) { Text("কাজ করুন") }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 3),
                    modifier = Modifier.testTag("jobs_tab_mine")
                ) { Text("আমার জব") }
                SegmentedButton(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    shape = SegmentedButtonDefaults.itemShape(2, 3),
                    modifier = Modifier.testTag("jobs_tab_submissions")
                ) { Text("সাবমিশন") }
            }

            Spacer(Modifier.height(12.dp))

            when (selectedTab) {
                0 -> {
                    val availableJobs = activeJobs.filter { it.ownerId != currentUserId && it.completedSlots < it.totalSlots }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (availableJobs.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "এখন কোনো জব নেই",
                                    subtitle = "টপ-আপ বা কয়েন এক্সচেঞ্জ ব্যালেন্স দিয়ে নতুন মাইক্রো জব পোস্ট করুন।"
                                )
                            }
                        } else {
                            items(availableJobs, key = { it.id }) { job ->
                                BrowseJobCard(
                                    job = job,
                                    onApply = { selectedJobForProof = job }
                                )
                            }
                        }
                    }
                }
                1 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (myJobs.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "আপনি এখনো কোনো জব পোস্ট করেননি",
                                    subtitle = "নিচের '+ জব পোস্ট' বাটনে ট্যাপ করে আপনার কাজ পোস্ট করুন।"
                                )
                            }
                        } else {
                            items(myJobs, key = { it.id }) { job ->
                                MyJobCard(job = job, onDelete = { onDeleteJob(job.id) })
                            }
                        }

                        if (ownerSubmissions.isNotEmpty()) {
                            item {
                                Text(
                                    text = "আপনার জবের প্রুফ রিভিউ (${ownerSubmissions.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                            items(ownerSubmissions, key = { it.id }) { sub ->
                                SubmissionReviewCard(
                                    submission = sub,
                                    onApprove = { onReviewSubmission(sub, true, "সঠিক প্রুফ") },
                                    onReject = { onReviewSubmission(sub, false, "প্রুফ অসম্পূর্ণ") }
                                )
                            }
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (mySubmissions.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "কোনো জব সাবমিশন নেই",
                                    subtitle = "কাজ সম্পন্ন করে প্রুফ জমা দিলে এখানে স্ট্যাটাস দেখতে পাবেন।"
                                )
                            }
                        } else {
                            items(mySubmissions, key = { it.id }) { sub ->
                                MySubmissionCard(submission = sub)
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showCreateJob = true },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("জব পোস্ট") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
                .testTag("create_job_fab")
        )
    }

    if (showCreateJob) {
        CreateJobDialog(
            config = config,
            availableBalance = profile?.cashBalance ?: 0.0,
            onDismiss = { showCreateJob = false },
            onSubmit = { title, instr, proof, url, reward, slots ->
                showCreateJob = false
                onCreateJob(title, instr, proof, url, reward, slots)
                selectedTab = 1
            }
        )
    }

    selectedJobForProof?.let { job ->
        SubmitProofDialog(
            job = job,
            onDismiss = { selectedJobForProof = null },
            onSubmit = { proof ->
                selectedJobForProof = null
                onSubmitProof(job, proof)
                selectedTab = 2
            }
        )
    }
}

@Composable
private fun BrowseJobCard(job: MicroJob, onApply: () -> Unit) {
    val context = LocalContext.current
    val remaining = (job.totalSlots - job.completedSlots).coerceAtLeast(0L)
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = job.ownerName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                CoinBadge(coins = job.rewardCoins)
            }
            Spacer(Modifier.height(6.dp))
            Text(text = job.title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                text = job.instructions,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "প্রুফ: ${job.proofHint} • বাকি $remaining/${job.totalSlots} স্লট",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (job.targetUrl.startsWith("https://")) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(job.targetUrl)))
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("লিংক খুলুন")
                    }
                }
                Button(
                    onClick = onApply,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("প্রুফ জমা দিন")
                }
            }
        }
    }
}

@Composable
private fun MyJobCard(job: MicroJob, onDelete: () -> Unit) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(job.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "সম্পন্ন: ${job.completedSlots}/${job.totalSlots} • ${job.rewardCoins} কয়েন",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusPill(status = job.status)
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "জব ডিলিট", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun SubmissionReviewCard(
    submission: JobSubmission,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(submission.workerName, style = MaterialTheme.typography.titleSmall)
                StatusPill(status = submission.status)
            }
            Text(
                text = submission.jobTitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(6.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = submission.proofText,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(10.dp)
                )
            }
            if (submission.status == "PENDING") {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onApprove,
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("অনুমোদন")
                    }
                    OutlinedButton(
                        onClick = onReject,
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

@Composable
private fun MySubmissionCard(submission: JobSubmission) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(submission.jobTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                StatusPill(status = submission.status)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "প্রুফ: ${submission.proofText}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatTimestamp(submission.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                CoinBadge(coins = submission.rewardCoins)
            }
        }
    }
}

@Composable
private fun CreateJobDialog(
    config: AppConfig,
    availableBalance: Double,
    onDismiss: () -> Unit,
    onSubmit: (title: String, instr: String, proof: String, url: String, reward: Long, slots: Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }
    var proofHint by remember { mutableStateOf("আপনার ইউজারনেম বা স্ক্রিনশট লিংক") }
    var targetUrl by remember { mutableStateOf("") }
    var rewardStr by remember { mutableStateOf("50") }
    var slotsStr by remember { mutableStateOf("10") }

    val reward = rewardStr.toLongOrNull() ?: 0L
    val slots = slotsStr.toLongOrNull() ?: 0L
    val baseSlotCost = reward.toDouble() / config.coinsPerUnit.coerceAtLeast(1L).toDouble()
    val totalCost = baseSlotCost * (1.0 + config.jobPlatformFeePercent / 100.0) * slots
    val canAfford = totalCost <= availableBalance && reward > 0L && slots > 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন মাইক্রো জব পোস্ট করুন") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("জবের শিরোনাম") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("কাজের বিস্তারিত নির্দেশনা") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = proofHint,
                    onValueChange = { proofHint = it },
                    label = { Text("কী প্রুফ দিতে হবে") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetUrl,
                    onValueChange = { targetUrl = it },
                    label = { Text("লিংক (ঐচ্ছিক, https://...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rewardStr,
                        onValueChange = { rewardStr = it.filter(Char::isDigit) },
                        label = { Text("কয়েন/কাজ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = slotsStr,
                        onValueChange = { slotsStr = it.filter(Char::isDigit) },
                        label = { Text("মোট কর্মী") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (canAfford) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "মোট খরচ (${config.jobPlatformFeePercent}% ফি সহ): ${formatMoney(totalCost, config.currencySymbol)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (canAfford) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "ব্যালেন্স: ${formatMoney(availableBalance, config.currencySymbol)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (canAfford) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(title, instructions, proofHint, targetUrl, reward, slots) },
                enabled = title.trim().length >= 3 && instructions.trim().length >= 5 && canAfford
            ) { Text("পোস্ট করুন") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@Composable
private fun SubmitProofDialog(
    job: MicroJob,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var proof by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("প্রুফ জমা দিন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(job.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "নির্দেশনা: ${job.proofHint}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = proof,
                    onValueChange = { proof = it },
                    label = { Text("কাজের প্রুফ লিখুন") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(proof) },
                enabled = proof.trim().length >= 3
            ) { Text("জমা দিন") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}
