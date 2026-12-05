package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.PendingSignupStore
import com.example.data.AdminRepository
import com.example.data.MegaKMartRepository
import com.example.data.UiState
import com.example.data.model.ActivityLog
import com.example.data.model.AppConfig
import com.example.data.model.CartItem
import com.example.data.model.Coupon
import com.example.data.model.Notice
import com.example.data.model.Order
import com.example.data.model.PersonalNotice
import com.example.data.model.Product
import com.example.data.model.ReferralRecord
import com.example.data.model.ShoppingTask
import com.example.data.model.UserProfile
import com.example.data.model.VipPlan
import com.example.data.model.WalletTransaction
import com.example.data.model.WithdrawalRequest
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.CancellationException

@OptIn(ExperimentalCoroutinesApi::class)
class MegaViewModel(
    private val repo: MegaKMartRepository,
    private val adminRepo: AdminRepository,
    private val currentUserId: String,
    private val currentUserEmail: String
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _profileInitError = MutableStateFlow<String?>(null)
    val profileInitError: StateFlow<String?> = _profileInitError.asStateFlow()

    private fun <T> Flow<T>.toUiState(tag: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(tag, "Stream error", root)
                emit(UiState.Error(root.message ?: "Unable to sync data"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repo.observeUserProfile(currentUserId).toUiState("ProfileVM")

    val isAdmin: StateFlow<Boolean> =
        repo.observeIsAdminDoc(currentUserId)
            .catch { emit(false) }
            .map { hasDoc ->
                hasDoc || currentUserEmail.equals("samanoai06@gmail.com", ignoreCase = true)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = currentUserEmail.equals("samanoai06@gmail.com", ignoreCase = true)
            )

    val appConfig: StateFlow<AppConfig> =
        repo.observeAppConfig()
            .catch { emit(AppConfig()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppConfig())

    val vipPlans: StateFlow<List<VipPlan>> =
        repo.observeVipPlans()
            .map { list -> list.ifEmpty { AdminRepository.defaultVipPlans() } }
            .catch { emit(AdminRepository.defaultVipPlans()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AdminRepository.defaultVipPlans())

    val productsState: StateFlow<UiState<List<Product>>> =
        repo.observeProducts()
            .map { list -> list.ifEmpty { AdminRepository.defaultProducts() } }
            .toUiState("ProductsVM")

    val coupons: StateFlow<List<Coupon>> =
        repo.observeCoupons()
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notices: StateFlow<List<Notice>> =
        repo.observeNotices()
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val personalNotices: StateFlow<List<PersonalNotice>> =
        repo.observePersonalNotices(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val transactions: StateFlow<List<WalletTransaction>> =
        repo.observeUserTransactions(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val withdrawals: StateFlow<List<WithdrawalRequest>> =
        repo.observeUserWithdrawals(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val orders: StateFlow<List<Order>> =
        repo.observeUserOrders(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myTeam: StateFlow<List<ReferralRecord>> =
        repo.observeMyTeam(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Admin Streams (only attached when isAdmin == true)
    val allUsers: StateFlow<List<UserProfile>> = isAdmin.flatMapLatest { admin ->
        if (admin) adminRepo.observeAllUsers().catch { emit(emptyList()) } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allTransactions: StateFlow<List<WalletTransaction>> = isAdmin.flatMapLatest { admin ->
        if (admin) adminRepo.observeAllTransactions().catch { emit(emptyList()) } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allWithdrawals: StateFlow<List<WithdrawalRequest>> = isAdmin.flatMapLatest { admin ->
        if (admin) adminRepo.observeAllWithdrawals().catch { emit(emptyList()) } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allOrders: StateFlow<List<Order>> = isAdmin.flatMapLatest { admin ->
        if (admin) adminRepo.observeAllOrders().catch { emit(emptyList()) } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activityLogs: StateFlow<List<ActivityLog>> = isAdmin.flatMapLatest { admin ->
        if (admin) adminRepo.observeActivityLogs().catch { emit(emptyList()) } else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminPasscodeHash: StateFlow<String> = isAdmin.flatMapLatest { admin ->
        if (admin) repo.observeAdminPasscodeHash(currentUserId).catch { emit("") } else flowOf("")
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "")

    private val _adminPasscodeUnlocked = MutableStateFlow(false)
    val adminPasscodeUnlocked: StateFlow<Boolean> = _adminPasscodeUnlocked.asStateFlow()

    val unreadNoticeCount: StateFlow<Int> = combine(personalNotices, notices) { personal, _ ->
        personal.count { !it.read }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val shoppingTasks: List<ShoppingTask> = listOf(
        ShoppingTask(
            id = "task_bind_payout",
            title = "Bind Bank Card or UPI",
            subtitle = "Link a verified payout method in Account",
            rewardAmount = 25.0,
            isEligible = { it.bankAccountNumber.isNotBlank() || it.upiId.isNotBlank() }
        ),
        ShoppingTask(
            id = "task_first_order",
            title = "Complete First Purchase",
            subtitle = "Place at least ₹290 in eligible shopping orders",
            rewardAmount = 50.0,
            isEligible = { it.totalSpent >= 290.0 }
        ),
        ShoppingTask(
            id = "task_vip_member",
            title = "Activate VIP 1+ Membership",
            subtitle = "Upgrade to VIP 1 or above for extra cashback",
            rewardAmount = 75.0,
            isEligible = { it.vipLevel >= 1L }
        ),
        ShoppingTask(
            id = "task_checkin_3",
            title = "3-Day Check-In Streak",
            subtitle = "Check in 3 days to unlock loyalty bonus",
            rewardAmount = 40.0,
            isEligible = { it.checkInStreak >= 3L }
        )
    )

    init {
        initializeProfile()
    }

    fun initializeProfile() {
        viewModelScope.launch {
            _profileInitError.value = null
            val user = Firebase.auth.currentUser
            if (user != null && user.uid == currentUserId) {
                val res = repo.ensureUserProfile(
                    user = user,
                    initialPhone = PendingSignupStore.pendingPhone,
                    initialReferralCode = PendingSignupStore.pendingReferralCode
                )
                res.onSuccess {
                    PendingSignupStore.clear()
                    if (currentUserEmail.equals("samanoai06@gmail.com", ignoreCase = true)) {
                        adminRepo.seedDefaultsIfNeeded()
                    }
                }.onFailure { err ->
                    _profileInitError.value = err.message ?: "Unable to initialize user profile. Tap Retry."
                }
            }
        }
    }

    fun completePhoneSignup(profile: UserProfile, rawPhone: String, referralCode: String) =
        runAction("Mobile number verified and saved!") {
            repo.completePhoneSignup(profile, rawPhone, referralCode)
        }

    private fun runAction(successMessage: String? = null, block: suspend () -> Result<Any>) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.onSuccess {
                if (!successMessage.isNullOrBlank()) _events.tryEmit(successMessage)
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Operation failed")
            }
        }
    }

    // --- CART ---
    fun addToCart(product: Product) {
        if (product.stock <= 0L) {
            _events.tryEmit("Out of stock")
            return
        }
        val current = _cart.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == product.id && it.product.name == product.name }
        if (idx >= 0) {
            val existing = current[idx]
            if (existing.quantity < product.stock) {
                current[idx] = existing.copy(quantity = existing.quantity + 1)
                _events.tryEmit("${product.name} quantity updated")
            } else {
                _events.tryEmit("Maximum available stock reached")
            }
        } else {
            current.add(CartItem(product, 1))
            _events.tryEmit("Added ${product.name} to cart")
        }
        _cart.value = current
    }

    fun updateCartQuantity(product: Product, delta: Int) {
        val current = _cart.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == product.id && it.product.name == product.name }
        if (idx >= 0) {
            val nextQty = current[idx].quantity + delta
            if (nextQty <= 0) current.removeAt(idx)
            else if (nextQty <= product.stock) current[idx] = current[idx].copy(quantity = nextQty)
        }
        _cart.value = current
    }

    fun clearCart() {
        _cart.value = emptyList()
    }

    // --- CUSTOMER ACTIONS ---
    fun claimDailyCheckIn(profile: UserProfile) =
        runAction {
            repo.claimDailyCheckIn(profile, appConfig.value).also { res ->
                res.onSuccess { amt -> _events.tryEmit("Check-in complete! +₹${"%.2f".format(amt)} added to Rewards.") }
            }
        }

    fun spinLuckyDraw(profile: UserProfile, prizeAmount: Double, prizeLabel: String) =
        runAction {
            repo.spinLuckyDraw(profile, prizeAmount, prizeLabel).also { res ->
                res.onSuccess { amt ->
                    if (amt > 0) _events.tryEmit("Lucky Draw Won: $prizeLabel (+₹${"%.2f".format(amt)})!")
                    else _events.tryEmit("Result: $prizeLabel — try again tomorrow!")
                }
            }
        }

    fun claimTaskReward(profile: UserProfile, task: ShoppingTask) =
        runAction("Task reward ₹${"%.2f".format(task.rewardAmount)} credited!") {
            repo.claimTaskReward(profile, task.id, task.rewardAmount, task.title)
        }

    fun applyReferralCode(profile: UserProfile, code: String) =
        runAction("Referral code linked successfully!") {
            repo.applyReferralCode(profile, code)
        }

    fun submitTopUp(profile: UserProfile, amount: Double, channel: String, utr: String) =
        runAction("Top-up request submitted for verification!") {
            repo.submitWalletTopUp(profile, amount, channel, utr, appConfig.value)
        }

    fun placeCartOrder(profile: UserProfile, coupon: Coupon?, address: String, onSuccess: () -> Unit = {}) {
        val items = _cart.value
        val plan = vipPlans.value.firstOrNull { it.level == profile.vipLevel }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.placeOrder(profile, items, coupon, address, plan, appConfig.value)
            _isBusy.value = false
            res.onSuccess {
                _cart.value = emptyList()
                _events.tryEmit("Order placed! Cashback credited to your Cashback Balance.")
                onSuccess()
            }.onFailure {
                _events.tryEmit(it.message ?: "Checkout failed")
            }
        }
    }

    fun buyNowSingle(profile: UserProfile, product: Product, coupon: Coupon?, address: String, onSuccess: () -> Unit = {}) {
        val plan = vipPlans.value.firstOrNull { it.level == profile.vipLevel }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repo.placeOrder(profile, listOf(CartItem(product, 1)), coupon, address, plan, appConfig.value)
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit("Express order placed! Cashback credited.")
                onSuccess()
            }.onFailure {
                _events.tryEmit(it.message ?: "Express checkout failed")
            }
        }
    }

    fun upgradeVip(profile: UserProfile, targetPlan: VipPlan) =
        runAction("Upgraded to ${targetPlan.name}!") {
            repo.upgradeVip(profile, targetPlan, appConfig.value)
        }

    fun claimCashbackToRewards(profile: UserProfile) =
        runAction("Cashback transferred to withdrawable Rewards Balance!") {
            repo.claimCashbackToRewards(profile)
        }

    fun claimReferralCommissions(profile: UserProfile) =
        runAction("Eligible team commissions moved to Rewards Balance!") {
            repo.claimReferralCommissions(profile, myTeam.value)
        }

    fun updateBankAndUpi(uid: String, holder: String, account: String, ifsc: String, upi: String) =
        runAction("Payout details saved!") {
            repo.updateBankAndUpi(uid, holder, account, ifsc, upi)
        }

    fun setTransactionPassword(uid: String, pin: String) =
        runAction("Transaction password updated!") {
            repo.setTransactionPassword(uid, pin)
        }

    fun updateProfileContact(uid: String, name: String, phone: String) =
        runAction("Profile updated!") {
            repo.updateProfileContact(uid, name, phone)
        }

    fun saveAddresses(uid: String, addresses: List<String>) =
        runAction("Delivery addresses updated!") {
            repo.saveAddresses(uid, addresses)
        }

    fun submitWithdrawal(profile: UserProfile, amount: Double, method: String, txPin: String) =
        runAction("Withdrawal request submitted for admin approval!") {
            repo.submitWithdrawal(profile, amount, method, txPin, appConfig.value)
        }

    fun markPersonalNoticeRead(noticeId: String) {
        viewModelScope.launch { repo.markPersonalNoticeRead(currentUserId, noticeId) }
    }

    // --- ADMIN ACTIONS ---
    fun adminReviewTopUp(tx: WalletTransaction, approve: Boolean, note: String) =
        runAction(if (approve) "Top-up approved & wallet credited!" else "Top-up rejected.") {
            adminRepo.reviewTopUp(tx, approve, note)
        }

    fun adminReviewWithdrawal(wd: WithdrawalRequest, approve: Boolean, note: String) =
        runAction(if (approve) "Withdrawal approved!" else "Withdrawal rejected & refunded.") {
            adminRepo.reviewWithdrawal(wd, approve, note)
        }

    fun adminUpdateOrderStatus(order: Order, status: String) =
        runAction("Order updated to $status") {
            adminRepo.updateOrderStatus(order, status)
        }

    fun adminSaveProduct(product: Product) =
        runAction("Product saved!") {
            adminRepo.saveProduct(product)
        }

    fun adminDeleteProduct(productId: String) =
        runAction("Product deleted") {
            adminRepo.deleteProduct(productId)
        }

    fun adminSaveVipPlan(plan: VipPlan) =
        runAction("${plan.name} rules saved!") {
            adminRepo.saveVipPlan(plan)
        }

    fun adminSaveCoupon(coupon: Coupon) =
        runAction("Coupon ${coupon.code} saved!") {
            adminRepo.saveCoupon(coupon)
        }

    fun adminDeleteCoupon(couponId: String) =
        runAction("Coupon removed") {
            adminRepo.deleteCoupon(couponId)
        }

    fun adminSaveAppConfig(config: AppConfig) =
        runAction("Platform settings saved!") {
            adminRepo.saveAppConfig(config)
        }

    fun adminToggleUserBlock(user: UserProfile) =
        runAction(if (!user.blocked) "Account blocked" else "Account unblocked") {
            adminRepo.toggleUserBlock(user.userId, !user.blocked)
        }

    fun adminAdjustUserBalance(user: UserProfile, walletDelta: Double, rewardsDelta: Double, reason: String) =
        runAction("User balance updated!") {
            adminRepo.adjustUserBalance(user, walletDelta, rewardsDelta, reason)
        }

    fun adminPublishNotice(title: String, body: String, category: String) =
        runAction("Announcement published!") {
            adminRepo.publishNotice(title, body, category)
        }

    fun adminDeleteNotice(noticeId: String) =
        runAction("Announcement removed") {
            adminRepo.deleteNotice(noticeId)
        }

    fun adminSeedCatalog() =
        runAction("Default catalog & VIP tiers synced!") {
            adminRepo.seedDefaultsIfNeeded()
        }

    fun adminClaimPasscode(passcode: String, confirm: String) {
        if (passcode.trim() != confirm.trim()) {
            _events.tryEmit("Admin passwords do not match.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.setAdminPasscode(passcode)
            _isBusy.value = false
            res.onSuccess {
                _adminPasscodeUnlocked.value = true
                _events.tryEmit("Admin Panel password saved and unlocked!")
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Failed to save admin password.")
            }
        }
    }

    fun adminUnlockWithPasscode(passcode: String) {
        if (adminRepo.verifyAdminPasscode(passcode, adminPasscodeHash.value)) {
            _adminPasscodeUnlocked.value = true
            _events.tryEmit("Admin Panel unlocked!")
        } else {
            _events.tryEmit("Incorrect Admin Panel password.")
        }
    }

    fun adminLockPanel() {
        _adminPasscodeUnlocked.value = false
    }
}
