package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Work
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.FinanceRepository
import com.example.data.MarketplaceRepository
import com.example.data.UserRepository
import com.example.ui.components.AdViewerDialog
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AdsHubScreen
import com.example.ui.screens.EarnScreen
import com.example.ui.screens.JobsScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.CoinGold
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class NavDestination(
    val id: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun CoinTaskRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedCoinTaskShell(currentUserId = user.uid)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedCoinTaskShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val auth = Firebase.auth
                MainViewModel(
                    userRepo = UserRepository(db, auth),
                    marketRepo = MarketplaceRepository(db, auth),
                    financeRepo = FinanceRepository(db, auth),
                    auth = auth,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val config by viewModel.appConfig.collectAsStateWithLifecycle()
    val paymentMethods by viewModel.paymentMethods.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val activeAds by viewModel.activeAds.collectAsStateWithLifecycle()
    val myAds by viewModel.myAds.collectAsStateWithLifecycle()
    val activeJobs by viewModel.activeJobs.collectAsStateWithLifecycle()
    val myJobs by viewModel.myJobs.collectAsStateWithLifecycle()
    val mySubmissions by viewModel.mySubmissions.collectAsStateWithLifecycle()
    val ownerSubmissions by viewModel.ownerSubmissions.collectAsStateWithLifecycle()
    val myTopUps by viewModel.myTopUps.collectAsStateWithLifecycle()
    val myWithdraws by viewModel.myWithdraws.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val allAds by viewModel.allAds.collectAsStateWithLifecycle()
    val allJobs by viewModel.allJobs.collectAsStateWithLifecycle()
    val allSubmissions by viewModel.allSubmissions.collectAsStateWithLifecycle()
    val allTopUps by viewModel.allTopUps.collectAsStateWithLifecycle()
    val allWithdraws by viewModel.allWithdraws.collectAsStateWithLifecycle()
    val activeAdWatch by viewModel.activeAdWatch.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val destinations = remember(isAdmin) {
        buildList {
            add(NavDestination("earn", "আর্ন", Icons.Rounded.Home, Icons.Outlined.Home, "nav_earn"))
            add(NavDestination("ads", "অ্যাড হাব", Icons.Rounded.Campaign, Icons.Outlined.Campaign, "nav_ads"))
            add(NavDestination("jobs", "জবস", Icons.Rounded.Work, Icons.Outlined.WorkOutline, "nav_jobs"))
            add(NavDestination("wallet", "ওয়ালেট", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_wallet"))
            if (isAdmin) {
                add(NavDestination("admin", "এডমিন", Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin"))
            }
        }
    }

    var selectedRoute by remember { mutableStateOf("earn") }
    var walletInitialTab by remember { mutableIntStateOf(0) }
    var showEditProfile by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedRoute != "earn") {
        selectedRoute = "earn"
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = stringResource(R.string.cd_app_logo),
                                tint = CoinGold,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when (selectedRoute) {
                                    "ads" -> "অ্যাড হাব"
                                    "jobs" -> "মাইক্রো জবস"
                                    "wallet" -> "ওয়ালেট ও উইথড্র"
                                    "admin" -> "এডমিন প্যানেল"
                                    else -> "CoinTask"
                                },
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    },
                    actions = {
                        if (isAdmin && selectedRoute != "admin") {
                            IconButton(
                                onClick = { selectedRoute = "admin" },
                                modifier = Modifier.testTag("topbar_admin_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = stringResource(R.string.cd_admin_panel),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(
                            onClick = { showEditProfile = true },
                            modifier = Modifier.testTag("edit_profile_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "প্রোফাইল এডিট",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { signOut(credentialManager, scope) },
                            modifier = Modifier.testTag("sign_out_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = stringResource(R.string.cd_sign_out),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        destinations.forEach { dest ->
                            val selected = selectedRoute == dest.id
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedRoute = dest.id },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Spacer(Modifier.weight(0.2f))
                        destinations.forEach { dest ->
                            val selected = selectedRoute == dest.id
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedRoute = dest.id },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (selectedRoute) {
                        "ads" -> AdsHubScreen(
                            profile = profile,
                            config = config,
                            activeAds = activeAds,
                            myAds = myAds,
                            currentUserId = currentUserId,
                            onWatchUserAd = { viewModel.startUserAd(it) },
                            onCreateAd = { title, desc, url, reward, duration, views ->
                                viewModel.createAdCampaign(title, desc, url, reward, duration, views)
                            },
                            onToggleStatus = { ad, next -> viewModel.toggleAdStatus(ad, next) },
                            onDeleteAd = { viewModel.deleteAd(it) }
                        )
                        "jobs" -> JobsScreen(
                            profile = profile,
                            config = config,
                            activeJobs = activeJobs,
                            myJobs = myJobs,
                            mySubmissions = mySubmissions,
                            ownerSubmissions = ownerSubmissions,
                            currentUserId = currentUserId,
                            onCreateJob = { t, instr, proof, url, reward, slots ->
                                viewModel.createMicroJob(t, instr, proof, url, reward, slots)
                            },
                            onSubmitProof = { job, proof -> viewModel.submitJobProof(job, proof) },
                            onReviewSubmission = { sub, approve, note -> viewModel.reviewSubmission(sub, approve, note) },
                            onDeleteJob = { viewModel.deleteJob(it) }
                        )
                        "wallet" -> WalletScreen(
                            initialTab = walletInitialTab,
                            profile = profile,
                            config = config,
                            paymentMethods = paymentMethods,
                            transactions = transactions,
                            myTopUps = myTopUps,
                            myWithdraws = myWithdraws,
                            onExchangeCoins = { viewModel.exchangeCoins(it) },
                            onSubmitTopUp = { method, sender, txId, amount ->
                                viewModel.submitTopUp(method, sender, txId, amount)
                            },
                            onSubmitWithdraw = { method, acc, gross ->
                                viewModel.submitWithdraw(method, acc, gross)
                            },
                            onNotify = { viewModel.postMessage(it) }
                        )
                        "admin" -> if (isAdmin) {
                            AdminScreen(
                                config = config,
                                paymentMethods = paymentMethods,
                                users = allUsers,
                                withdraws = allWithdraws,
                                topUps = allTopUps,
                                ads = allAds,
                                jobs = allJobs,
                                submissions = allSubmissions,
                                onSaveConfig = { viewModel.saveAppConfig(it) },
                                onSavePaymentMethod = { viewModel.savePaymentMethod(it) },
                                onDeletePaymentMethod = { viewModel.deletePaymentMethod(it) },
                                onReviewWithdraw = { req, app, note -> viewModel.reviewWithdraw(req, app, note) },
                                onReviewTopUp = { req, app, note -> viewModel.reviewTopUp(req, app, note) },
                                onReviewSubmission = { sub, app, note -> viewModel.reviewSubmission(sub, app, note) },
                                onToggleBan = { u, b -> viewModel.toggleUserBan(u, b) },
                                onAdjustBalance = { u, cd, cashD, note -> viewModel.adjustUserBalance(u, cd, cashD, note) },
                                onDeleteAd = { viewModel.deleteAd(it) },
                                onDeleteJob = { viewModel.deleteJob(it) }
                            )
                        }
                        else -> EarnScreen(
                            profile = profile,
                            config = config,
                            activeAds = activeAds,
                            currentUserId = currentUserId,
                            onWatchAdsterraDirect = {
                                viewModel.startNetworkAd(
                                    networkLabel = "Adsterra",
                                    title = "ডিরেক্ট লিংক অ্যাড",
                                    url = config.adsterraDirectUrl,
                                    rewardCoins = config.adsterraRewardCoins
                                )
                            },
                            onWatchAdsterraBanner = {
                                viewModel.startNetworkAd(
                                    networkLabel = "Adsterra Banner",
                                    title = "অফার ও ব্যানার অ্যাড",
                                    url = config.adsterraBannerUrl,
                                    rewardCoins = config.adsterraRewardCoins
                                )
                            },
                            onWatchMonetag = {
                                viewModel.startNetworkAd(
                                    networkLabel = "Monetag",
                                    title = "স্মার্টলিংক অ্যাড",
                                    url = config.monetagSmartlinkUrl,
                                    rewardCoins = config.monetagRewardCoins
                                )
                            },
                            onWatchUserAd = { viewModel.startUserAd(it) },
                            onNavigateAds = { selectedRoute = "ads" },
                            onNavigateJobs = { selectedRoute = "jobs" },
                            onNavigateWalletExchange = {
                                walletInitialTab = 0
                                selectedRoute = "wallet"
                            },
                            onNavigateWalletTopUp = {
                                walletInitialTab = 1
                                selectedRoute = "wallet"
                            }
                        )
                    }
                }
            }
        }
    }

    activeAdWatch?.let { request ->
        AdViewerDialog(
            request = request,
            onDismiss = { viewModel.dismissAdWatch() },
            onClaim = { viewModel.claimActiveAdReward() }
        )
    }

    val currentProfile = profile
    val needsPhoneSetup = currentProfile != null && currentProfile.phoneNumber.isBlank()
    if (showEditProfile || needsPhoneSetup) {
        var nameInput by remember(currentProfile?.displayName, showEditProfile) {
            mutableStateOf(currentProfile?.displayName.orEmpty())
        }
        var phoneInput by remember(currentProfile?.phoneNumber, showEditProfile) {
            mutableStateOf(currentProfile?.phoneNumber.orEmpty())
        }
        AlertDialog(
            onDismissRequest = { if (!needsPhoneSetup) showEditProfile = false },
            title = {
                Text(if (needsPhoneSetup) "প্রোফাইল সম্পূর্ণ করুন" else "নাম ও নম্বর আপডেট")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "পেমেন্ট ও ভেরিফিকেশনের জন্য আপনার পূর্ণ নাম এবং মোবাইল নম্বর লিখুন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { if (it.length <= 80) nameInput = it },
                        label = { Text("আপনার পূর্ণ নাম") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                    )
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { if (it.length <= 25) phoneInput = it },
                        label = { Text("মোবাইল নম্বর (যেমন: 017XXXXXXXX)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_phone_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateProfileDetails(nameInput, phoneInput)
                        if (nameInput.trim().length >= 2 && UserRepository.PHONE_REGEX.matches(phoneInput.trim())) {
                            showEditProfile = false
                        }
                    },
                    modifier = Modifier.testTag("save_profile_btn")
                ) {
                    Text("সেভ করুন")
                }
            },
            dismissButton = {
                if (needsPhoneSetup) {
                    TextButton(onClick = { signOut(credentialManager, scope) }) {
                        Text("লগআউট")
                    }
                } else {
                    TextButton(onClick = { showEditProfile = false }) {
                        Text("বাতিল")
                    }
                }
            }
        )
    }
}
