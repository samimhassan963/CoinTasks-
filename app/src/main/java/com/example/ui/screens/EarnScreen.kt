package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdCampaign
import com.example.data.AppConfig
import com.example.data.UserProfile
import com.example.data.formatMoney
import com.example.ui.components.CoinBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DeepEmerald
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RichTeal

@Composable
fun EarnScreen(
    profile: UserProfile?,
    config: AppConfig,
    activeAds: List<AdCampaign>,
    currentUserId: String,
    onWatchAdsterraDirect: () -> Unit,
    onWatchAdsterraBanner: () -> Unit,
    onWatchMonetag: () -> Unit,
    onWatchUserAd: (AdCampaign) -> Unit,
    onNavigateAds: () -> Unit,
    onNavigateJobs: () -> Unit,
    onNavigateWalletExchange: () -> Unit,
    onNavigateWalletTopUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val watchedToday = profile?.effectiveAdsToday() ?: 0L
    val dailyLimit = config.dailyAdLimit.coerceAtLeast(1L)
    val dailyProgress = (watchedToday.toFloat() / dailyLimit.toFloat()).coerceIn(0f, 1f)
    val coinBalance = profile?.coinBalance ?: 0L
    val cashBalance = profile?.cashBalance ?: 0.0
    val symbol = config.currencySymbol
    val communityAds = activeAds.filter { it.ownerId != currentUserId && it.completedViews < it.totalViews }.take(4)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Maintenance Alert
            if (config.maintenanceMode) {
                item {
                    Surface(
                        color = DangerRed.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = DangerRed)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "অ্যাপটি এখন মেইনটেন্যান্স মোডে আছে। কিছুক্ষণ পরে চেষ্টা করুন।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DangerRed
                            )
                        }
                    }
                }
            }

            // Hero Balance Card with bundled banner art
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(R.drawable.img_hero_rewards),
                            contentDescription = stringResource(R.string.cd_hero_banner),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            DeepEmerald.copy(alpha = 0.92f),
                                            RichTeal.copy(alpha = 0.72f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Column(modifier = Modifier.padding(20.dp)) {
                            val greetSuffix = if (!profile?.phoneNumber.isNullOrBlank()) " • ${profile?.phoneNumber}" else ""
                            Text(
                                text = "হ্যালো, ${profile?.displayName ?: "বন্ধু"}$greetSuffix",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column {
                                    Text(
                                        text = "কয়েন ব্যালেন্স",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.75f)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.MonetizationOn,
                                            contentDescription = null,
                                            tint = CoinGold,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "$coinBalance",
                                            style = MaterialTheme.typography.displaySmall.copy(
                                                fontFamily = MonoFontFamily
                                            ),
                                            color = Color.White
                                        )
                                    }
                                }
                                Surface(
                                    color = Color.White.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        Text(
                                            text = "অ্যাড / ক্যাশ ব্যালেন্স",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.82f)
                                        )
                                        Text(
                                            text = formatMoney(cashBalance, symbol),
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = MonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = CoinGold
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "আজকের অ্যাড টার্গেট",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = "$watchedToday / $dailyLimit",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = CoinGold
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { dailyProgress },
                                color = CoinGold,
                                trackColor = Color.White.copy(alpha = 0.25f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(99.dp))
                            )
                        }
                    }
                }
            }

            // Admin Notice Banner
            item {
                AnimatedVisibility(visible = config.noticeText.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = config.noticeText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            // Quick Actions Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        label = "কয়েন ভাঙান",
                        icon = Icons.Rounded.CurrencyExchange,
                        accent = MaterialTheme.colorScheme.secondary,
                        onClick = onNavigateWalletExchange,
                        testTag = "quick_exchange_btn",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        label = "টপ-আপ",
                        icon = Icons.Rounded.AddCard,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = onNavigateWalletTopUp,
                        testTag = "quick_topup_btn",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        label = "অ্যাড রান",
                        icon = Icons.Rounded.Campaign,
                        accent = MaterialTheme.colorScheme.tertiary,
                        onClick = onNavigateAds,
                        testTag = "quick_run_ad_btn",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        label = "জব পোস্ট",
                        icon = Icons.Rounded.WorkOutline,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = onNavigateJobs,
                        testTag = "quick_post_job_btn",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Official Ad Networks Section (Adsterra & Monetag)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Adsterra ও Monetag রিওয়ার্ড অ্যাড",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "অফিশিয়াল অ্যাড দেখে প্রতিদিন ${config.dailyAdLimit} বার পর্যন্ত কয়েন অর্জন করুন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                SponsoredAdCard(
                    networkName = "Adsterra Network",
                    title = "Adsterra ডিরেক্ট লিংক অ্যাড",
                    subtitle = "${config.adDurationSeconds} সেকেন্ড দেখে কয়েন ক্লেইম করুন",
                    rewardCoins = config.adsterraRewardCoins,
                    isConfigured = config.adsterraDirectUrl.startsWith("https://"),
                    onClick = onWatchAdsterraDirect,
                    testTag = "watch_adsterra_direct_btn"
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CompactNetworkCard(
                        networkName = "Adsterra",
                        title = "ব্যানার ও অফার",
                        rewardCoins = config.adsterraRewardCoins,
                        icon = Icons.Rounded.Public,
                        accent = MaterialTheme.colorScheme.primary,
                        isConfigured = config.adsterraBannerUrl.startsWith("https://"),
                        onClick = onWatchAdsterraBanner,
                        testTag = "watch_adsterra_banner_btn",
                        modifier = Modifier.weight(1f)
                    )
                    CompactNetworkCard(
                        networkName = "Monetag",
                        title = "স্মার্টলিংক অ্যাড",
                        rewardCoins = config.monetagRewardCoins,
                        icon = Icons.Rounded.RocketLaunch,
                        accent = MaterialTheme.colorScheme.tertiary,
                        isConfigured = config.monetagSmartlinkUrl.startsWith("https://"),
                        onClick = onWatchMonetag,
                        testTag = "watch_monetag_btn",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Community User Ads Preview
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "অন্যান্য ইউজারদের অ্যাড",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = onNavigateAds) {
                        Text("সব দেখুন")
                    }
                }
            }

            if (communityAds.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "এখন কোনো ইউজার অ্যাড নেই",
                        subtitle = "কয়েন ভাঙিয়ে বা টপ-আপ করে প্রথম অ্যাডটি আপনিই রান করুন!",
                        showIllustration = false
                    )
                }
            } else {
                items(communityAds, key = { it.id }) { ad ->
                    CommunityAdPreviewCard(
                        campaign = ad,
                        onWatch = { onWatchUserAd(ad) }
                    )
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .height(78.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SponsoredAdCard(
    networkName: String,
    title: String,
    subtitle: String,
    rewardCoins: Long,
    isConfigured: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(R.drawable.img_ad_sponsor),
                contentDescription = stringResource(R.string.cd_ad_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color(0xFF07121E).copy(alpha = 0.65f))
            )
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = CoinGold.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = networkName,
                            style = MaterialTheme.typography.labelMedium,
                            color = CoinGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    CoinBadge(coins = rewardCoins)
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isConfigured) subtitle else "এডমিন প্যানেল থেকে Adsterra URL সেট করুন",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoinGold,
                        contentColor = Color(0xFF1E1400)
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag(testTag)
                ) {
                    Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("অ্যাড দেখুন", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun CompactNetworkCard(
    networkName: String,
    title: String,
    rewardCoins: Long,
    icon: ImageVector,
    accent: Color,
    isConfigured: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.14f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    }
                }
                CoinBadge(coins = rewardCoins)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = networkName,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (isConfigured) "দেখতে ট্যাপ করুন" else "লিংক সেটআপ বাকি",
                style = MaterialTheme.typography.bodySmall,
                color = if (isConfigured) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun CommunityAdPreviewCard(
    campaign: AdCampaign,
    onWatch: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onWatch)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = campaign.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${campaign.durationSeconds}s • বাকি ${campaign.totalViews - campaign.completedViews} ভিউ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            CoinBadge(coins = campaign.rewardCoins)
        }
    }
}
