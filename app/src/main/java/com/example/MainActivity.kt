package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.AdminRepository
import com.example.data.MegaKMartRepository
import com.example.data.UiState
import com.example.data.model.Product
import com.example.data.model.UserProfile
import com.example.ui.components.FloatingSupportRail
import com.example.ui.components.MainTab
import com.example.ui.components.MegaBottomNavigationBar
import com.example.ui.components.MegaCard
import com.example.ui.components.MegaKMartLogoBadge
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AddMoneyScreen
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.MobileNumberOnboardingScreen
import com.example.ui.screens.NoticeScreen
import com.example.ui.screens.ReferralTeamScreen
import com.example.ui.screens.RewardsHubScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.WithdrawScreen
import com.example.ui.theme.MegaError
import com.example.ui.theme.MegaGreenPrimary
import com.example.ui.theme.MegaKMartTheme
import com.example.ui.theme.MegaTextSecondary
import com.example.ui.viewmodel.MegaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class SubScreen {
    NONE,
    ADD_MONEY,
    WITHDRAW,
    MY_TEAM,
    ADMIN
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MegaKMartTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            val context = LocalContext.current
            val appContext = context.applicationContext
            val viewModel: MegaViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val databaseId = appContext.getString(R.string.firestore_database_id)
                        val firestore = FirebaseFirestore.getInstance(databaseId)
                        MegaViewModel(
                            repo = MegaKMartRepository(firestore),
                            adminRepo = AdminRepository(firestore),
                            currentUserId = uid,
                            currentUserEmail = user.email ?: ""
                        )
                    }
                }
            )
            AuthenticatedMegaShell(viewModel = viewModel)
        }
    }
}

@Composable
private fun AuthenticatedMegaShell(viewModel: MegaViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val config by viewModel.appConfig.collectAsStateWithLifecycle()
    val vipPlans by viewModel.vipPlans.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val coupons by viewModel.coupons.collectAsStateWithLifecycle()
    val notices by viewModel.notices.collectAsStateWithLifecycle()
    val personalNotices by viewModel.personalNotices.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val withdrawals by viewModel.withdrawals.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val myTeam by viewModel.myTeam.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadNoticeCount.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val profileInitError by viewModel.profileInitError.collectAsStateWithLifecycle()

    // Admin streams
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val allWithdrawals by viewModel.allWithdrawals.collectAsStateWithLifecycle()
    val allOrders by viewModel.allOrders.collectAsStateWithLifecycle()
    val activityLogs by viewModel.activityLogs.collectAsStateWithLifecycle()
    val adminPasscodeHash by viewModel.adminPasscodeHash.collectAsStateWithLifecycle()
    val isAdminPasscodeUnlocked by viewModel.adminPasscodeUnlocked.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var shopSection by remember { mutableIntStateOf(0) }
    var subScreen by remember { mutableStateOf(SubScreen.NONE) }

    var showQuickBankBind by remember { mutableStateOf(false) }
    var showQuickPinSet by remember { mutableStateOf(false) }

    val showMessage: (String) -> Unit = { msg ->
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = subScreen != SubScreen.NONE) {
        subScreen = SubScreen.NONE
    }
    BackHandler(enabled = subScreen == SubScreen.NONE && currentTab != MainTab.HOME) {
        currentTab = MainTab.HOME
    }

    val performLogout: () -> Unit = {
        signOutUser(credentialManager, scope)
    }

    val products: List<Product> = when (val ps = productsState) {
        is UiState.Success -> ps.data
        else -> emptyList()
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (subScreen == SubScreen.NONE) {
                MegaBottomNavigationBar(
                    currentTab = currentTab,
                    unreadCount = unreadCount,
                    onTabSelected = { tab ->
                        if (tab == MainTab.SHOP) shopSection = 0
                        currentTab = tab
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .then(if (subScreen != SubScreen.NONE) Modifier.navigationBarsPadding() else Modifier)
        ) {
            when (val pState = profileState) {
                is UiState.Loading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        MegaKMartLogoBadge()
                        Spacer(modifier = Modifier.height(16.dp))
                        CircularProgressIndicator(color = MegaGreenPrimary)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Loading your MEGA K-MART profile...", style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                    }
                }

                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        MegaCard {
                            Text("Sync Error", style = MaterialTheme.typography.titleLarge, color = MegaError)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(pState.message, style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(onClick = performLogout) {
                                Text("Sign Out")
                            }
                        }
                    }
                }

                is UiState.Success -> {
                    val profile = pState.data
                    if (profile == null) {
                        val initErr = profileInitError
                        if (initErr != null) {
                            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                MegaCard {
                                    Text("Account Setup Error", style = MaterialTheme.typography.titleLarge, color = MegaError)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(initErr, style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = { viewModel.initializeProfile() },
                                        colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Retry Setup")
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    OutlinedButton(onClick = performLogout, modifier = Modifier.fillMaxWidth()) {
                                        Text("Sign Out")
                                    }
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(color = MegaGreenPrimary)
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Initializing account wallet & referral ID...", style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                            }
                        }
                    } else if (profile.blocked && !isAdmin) {
                        StatusLockView(
                            icon = Icons.Filled.Lock,
                            title = "Account Restricted",
                            subtitle = "Your MEGA K-MART account has been restricted by administration. Contact support (${config.supportEmail}) for review.",
                            onLogout = performLogout
                        )
                    } else if (config.maintenanceMode && !isAdmin) {
                        StatusLockView(
                            icon = Icons.Filled.Build,
                            title = "Scheduled Maintenance",
                            subtitle = "MEGA K-MART is upgrading services and will be back shortly. Support: ${config.supportEmail}",
                            onLogout = performLogout
                        )
                    } else if (profile.phone.isBlank()) {
                        MobileNumberOnboardingScreen(
                            profile = profile,
                            onSubmitPhone = { phone, invite -> viewModel.completePhoneSignup(profile, phone, invite) },
                            onLogout = performLogout
                        )
                    } else {
                        MainAuthenticatedContent(
                            profile = profile,
                            isAdmin = isAdmin,
                            subScreen = subScreen,
                            currentTab = currentTab,
                            shopSection = shopSection,
                            products = products,
                            vipPlans = vipPlans,
                            coupons = coupons,
                            notices = notices,
                            personalNotices = personalNotices,
                            transactions = transactions,
                            withdrawals = withdrawals,
                            orders = orders,
                            myTeam = myTeam,
                            cart = cart,
                            config = config,
                            allUsers = allUsers,
                            allTransactions = allTransactions,
                            allWithdrawals = allWithdrawals,
                            allOrders = allOrders,
                            activityLogs = activityLogs,
                            adminPasscodeHash = adminPasscodeHash,
                            isAdminPasscodeUnlocked = isAdminPasscodeUnlocked,
                            viewModel = viewModel,
                            onChangeTab = { tab -> currentTab = tab },
                            onChangeShopSection = { sec ->
                                shopSection = sec
                                currentTab = MainTab.SHOP
                                subScreen = SubScreen.NONE
                            },
                            onChangeSubScreen = { next -> subScreen = next },
                            onOpenQuickBankBind = { showQuickBankBind = true },
                            onOpenQuickPinSet = { showQuickPinSet = true },
                            onLogout = performLogout,
                            onMessage = showMessage
                        )

                        // Floating Side Quick-Support Rail matching reference screenshots
                        if (subScreen == SubScreen.ADD_MONEY || subScreen == SubScreen.WITHDRAW ||
                            (subScreen == SubScreen.NONE && (currentTab == MainTab.HOME || currentTab == MainTab.SHOP))
                        ) {
                            FloatingSupportRail(
                                onTelegramClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(config.telegramUrl)))
                                    }.onFailure { showMessage("Telegram: ${config.telegramUrl}") }
                                },
                                onTasksClick = {
                                    subScreen = SubScreen.NONE
                                    currentTab = MainTab.REWARDS
                                },
                                onSupportClick = {
                                    showMessage("Support: ${config.supportEmail} | ${config.telegramUrl}")
                                },
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 2.dp)
                            )
                        }

                        if (showQuickBankBind) {
                            QuickBankBindDialog(
                                profile = profile,
                                onDismiss = { showQuickBankBind = false },
                                onSave = { holder, acct, ifsc, upi ->
                                    viewModel.updateBankAndUpi(profile.userId, holder, acct, ifsc, upi)
                                    showQuickBankBind = false
                                }
                            )
                        }
                        if (showQuickPinSet) {
                            QuickPinSetDialog(
                                onDismiss = { showQuickPinSet = false },
                                onSave = { pin ->
                                    viewModel.setTransactionPassword(profile.userId, pin)
                                    showQuickPinSet = false
                                }
                            )
                        }
                    }
                }
            }

            if (isBusy) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                    color = MegaGreenPrimary
                )
            }
        }
    }
}

@Composable
private fun MainAuthenticatedContent(
    profile: UserProfile,
    isAdmin: Boolean,
    subScreen: SubScreen,
    currentTab: MainTab,
    shopSection: Int,
    products: List<Product>,
    vipPlans: List<com.example.data.model.VipPlan>,
    coupons: List<com.example.data.model.Coupon>,
    notices: List<com.example.data.model.Notice>,
    personalNotices: List<com.example.data.model.PersonalNotice>,
    transactions: List<com.example.data.model.WalletTransaction>,
    withdrawals: List<com.example.data.model.WithdrawalRequest>,
    orders: List<com.example.data.model.Order>,
    myTeam: List<com.example.data.model.ReferralRecord>,
    cart: List<com.example.data.model.CartItem>,
    config: com.example.data.model.AppConfig,
    allUsers: List<UserProfile>,
    allTransactions: List<com.example.data.model.WalletTransaction>,
    allWithdrawals: List<com.example.data.model.WithdrawalRequest>,
    allOrders: List<com.example.data.model.Order>,
    activityLogs: List<com.example.data.model.ActivityLog>,
    adminPasscodeHash: String,
    isAdminPasscodeUnlocked: Boolean,
    viewModel: MegaViewModel,
    onChangeTab: (MainTab) -> Unit,
    onChangeShopSection: (Int) -> Unit,
    onChangeSubScreen: (SubScreen) -> Unit,
    onOpenQuickBankBind: () -> Unit,
    onOpenQuickPinSet: () -> Unit,
    onLogout: () -> Unit,
    onMessage: (String) -> Unit
) {
    when (subScreen) {
        SubScreen.ADD_MONEY -> AddMoneyScreen(
            profile = profile,
            config = config,
            transactions = transactions,
            onBack = { onChangeSubScreen(SubScreen.NONE) },
            onSubmitTopUp = { amt, channel, utr -> viewModel.submitTopUp(profile, amt, channel, utr) },
            onMessage = onMessage
        )

        SubScreen.WITHDRAW -> WithdrawScreen(
            profile = profile,
            config = config,
            withdrawals = withdrawals,
            onBack = { onChangeSubScreen(SubScreen.NONE) },
            onBindBankCard = onOpenQuickBankBind,
            onSetTxPassword = onOpenQuickPinSet,
            onSubmitWithdraw = { amt, method, pin -> viewModel.submitWithdrawal(profile, amt, method, pin) }
        )

        SubScreen.MY_TEAM -> ReferralTeamScreen(
            profile = profile,
            config = config,
            team = myTeam,
            onBack = { onChangeSubScreen(SubScreen.NONE) },
            onApplyReferralCode = { code -> viewModel.applyReferralCode(profile, code) },
            onClaimCommissions = { viewModel.claimReferralCommissions(profile) },
            onMessage = onMessage
        )

        SubScreen.ADMIN -> AdminPanelScreen(
            isAdmin = isAdmin,
            adminEmail = profile.email,
            adminPasscodeHash = adminPasscodeHash,
            isPasscodeUnlocked = isAdminPasscodeUnlocked,
            users = allUsers,
            orders = allOrders,
            transactions = allTransactions,
            withdrawals = allWithdrawals,
            products = products,
            coupons = coupons,
            vipPlans = vipPlans,
            notices = notices,
            activityLogs = activityLogs,
            config = config,
            onBack = { onChangeSubScreen(SubScreen.NONE) },
            onClaimAdminPasscode = { p1, p2 -> viewModel.adminClaimPasscode(p1, p2) },
            onUnlockAdminPasscode = { p -> viewModel.adminUnlockWithPasscode(p) },
            onLockAdminPanel = { viewModel.adminLockPanel() },
            onReviewTopUp = { tx, ok, note -> viewModel.adminReviewTopUp(tx, ok, note) },
            onReviewWithdrawal = { wd, ok, note -> viewModel.adminReviewWithdrawal(wd, ok, note) },
            onUpdateOrderStatus = { ord, status -> viewModel.adminUpdateOrderStatus(ord, status) },
            onSaveProduct = { p -> viewModel.adminSaveProduct(p) },
            onDeleteProduct = { id -> viewModel.adminDeleteProduct(id) },
            onSaveCoupon = { c -> viewModel.adminSaveCoupon(c) },
            onDeleteCoupon = { id -> viewModel.adminDeleteCoupon(id) },
            onSaveVipPlan = { plan -> viewModel.adminSaveVipPlan(plan) },
            onPublishNotice = { title, body, cat -> viewModel.adminPublishNotice(title, body, cat) },
            onDeleteNotice = { id -> viewModel.adminDeleteNotice(id) },
            onSaveAppConfig = { cfg -> viewModel.adminSaveAppConfig(cfg) },
            onToggleUserBlock = { u -> viewModel.adminToggleUserBlock(u) },
            onAdjustUserBalance = { u, wD, rD, reason -> viewModel.adminAdjustUserBalance(u, wD, rD, reason) },
            onSeedDefaults = { viewModel.adminSeedCatalog() },
            onMessage = onMessage
        )

        SubScreen.NONE -> when (currentTab) {
            MainTab.HOME -> HomeDashboardScreen(
                profile = profile,
                config = config,
                featuredProducts = products.filter { it.featured }.ifEmpty { products },
                latestNotices = notices,
                cartCount = cart.sumOf { it.quantity },
                isAdmin = isAdmin,
                onAddMoney = { onChangeSubScreen(SubScreen.ADD_MONEY) },
                onWithdraw = { onChangeSubScreen(SubScreen.WITHDRAW) },
                onMyTeam = { onChangeSubScreen(SubScreen.MY_TEAM) },
                onOpenCart = { onChangeShopSection(0) },
                onOpenAdmin = { onChangeSubScreen(SubScreen.ADMIN) },
                onClaimCheckIn = { viewModel.claimDailyCheckIn(profile) },
                onClaimCashback = { viewModel.claimCashbackToRewards(profile) },
                onOpenLuckyDraw = { onChangeTab(MainTab.REWARDS) },
                onOpenTasks = { onChangeTab(MainTab.REWARDS) },
                onOpenShop = { onChangeShopSection(0) },
                onOpenNotices = { onChangeTab(MainTab.NOTICE) },
                onMessage = onMessage
            )

            MainTab.SHOP -> ShopScreen(
                profile = profile,
                config = config,
                products = products,
                vipPlans = vipPlans,
                coupons = coupons,
                orders = orders,
                cart = cart,
                initialSection = shopSection,
                onAddToCart = { p -> viewModel.addToCart(p) },
                onUpdateCartQty = { p, delta -> viewModel.updateCartQuantity(p, delta) },
                onCheckoutCart = { coupon, addr -> viewModel.placeCartOrder(profile, coupon, addr) },
                onBuyNowSingle = { prod, coupon, addr -> viewModel.buyNowSingle(profile, prod, coupon, addr) },
                onUpgradeVip = { plan -> viewModel.upgradeVip(profile, plan) },
                onSaveAddresses = { addrs -> viewModel.saveAddresses(profile.userId, addrs) },
                onAddMoney = { onChangeSubScreen(SubScreen.ADD_MONEY) }
            )

            MainTab.REWARDS -> RewardsHubScreen(
                profile = profile,
                config = config,
                tasks = viewModel.shoppingTasks,
                onClaimCheckIn = { viewModel.claimDailyCheckIn(profile) },
                onSpinWin = { amt, label -> viewModel.spinLuckyDraw(profile, amt, label) },
                onClaimTask = { task -> viewModel.claimTaskReward(profile, task) },
                onClaimCashback = { viewModel.claimCashbackToRewards(profile) },
                onOpenTeam = { onChangeSubScreen(SubScreen.MY_TEAM) },
                onWithdraw = { onChangeSubScreen(SubScreen.WITHDRAW) }
            )

            MainTab.NOTICE -> NoticeScreen(
                notices = notices,
                personalNotices = personalNotices,
                onMarkRead = { id -> viewModel.markPersonalNoticeRead(id) }
            )

            MainTab.ACCOUNT -> AccountScreen(
                profile = profile,
                vipPlans = vipPlans,
                transactions = transactions,
                config = config,
                isAdmin = isAdmin,
                onAddMoney = { onChangeSubScreen(SubScreen.ADD_MONEY) },
                onWithdraw = { onChangeSubScreen(SubScreen.WITHDRAW) },
                onOpenOrders = { onChangeShopSection(2) },
                onOpenTeam = { onChangeSubScreen(SubScreen.MY_TEAM) },
                onOpenVip = { onChangeShopSection(1) },
                onOpenAdmin = { onChangeSubScreen(SubScreen.ADMIN) },
                onUpdateBankUpi = { h, a, ifsc, upi -> viewModel.updateBankAndUpi(profile.userId, h, a, ifsc, upi) },
                onSetTxPin = { pin -> viewModel.setTransactionPassword(profile.userId, pin) },
                onUpdateProfile = { name, phone -> viewModel.updateProfileContact(profile.userId, name, phone) },
                onSaveAddresses = { addrs -> viewModel.saveAddresses(profile.userId, addrs) },
                onLogout = onLogout,
                onMessage = onMessage
            )
        }
    }
}

@Composable
private fun StatusLockView(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onLogout: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        MegaCard {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Icon(icon, contentDescription = null, tint = MegaError, modifier = Modifier.size(44.dp))
                Spacer(modifier = Modifier.height(10.dp))
                Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(6.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onLogout, colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary)) {
                    Text("Sign Out")
                }
            }
        }
    }
}

@Composable
private fun QuickBankBindDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var holder by remember { mutableStateOf(profile.bankHolderName.ifBlank { profile.displayName }) }
    var acct by remember { mutableStateOf(profile.bankAccountNumber) }
    var ifsc by remember { mutableStateOf(profile.bankIfsc) }
    var upi by remember { mutableStateOf(profile.upiId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bind Bank Card / UPI") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = holder, onValueChange = { holder = it }, label = { Text("Holder Name") }, singleLine = true)
                OutlinedTextField(value = acct, onValueChange = { acct = it }, label = { Text("Account Number") }, singleLine = true)
                OutlinedTextField(value = ifsc, onValueChange = { ifsc = it.uppercase() }, label = { Text("IFSC Code") }, singleLine = true)
                OutlinedTextField(value = upi, onValueChange = { upi = it }, label = { Text("UPI ID") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(holder, acct, ifsc, upi) },
                colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun QuickPinSetDialog(
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Transaction Password") },
        text = {
            OutlinedTextField(
                value = pin,
                onValueChange = { pin = it },
                label = { Text("4–32 char Transaction Password") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true
            )
        },
        confirmButton = {
            Button(onClick = { onSave(pin) }, colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary)) {
                Text("Save PIN")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
