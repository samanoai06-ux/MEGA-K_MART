package com.example.data

import com.example.data.model.AppConfig
import com.example.data.model.CartItem
import com.example.data.model.Coupon
import com.example.data.model.Notice
import com.example.data.model.Order
import com.example.data.model.PersonalNotice
import com.example.data.model.Product
import com.example.data.model.ReferralRecord
import com.example.data.model.UserProfile
import com.example.data.model.VipPlan
import com.example.data.model.WalletTransaction
import com.example.data.model.WithdrawalRequest
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.CancellationException
import kotlin.math.min

class MegaKMartRepository(
    val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, path: String): Flow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, OperationType.LIST, path)
            }
            throw error
        }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        emitAll(
            db.collection("users").document(uid).snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(uid, "users/$uid")
        )
    }

    fun observeIsAdminDoc(uid: String): Flow<Boolean> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        emitAll(
            db.collection("admins").document(uid).snapshots()
                .map { it.exists() }
                .logFirestoreErrors(uid, "admins/$uid")
        )
    }

    fun observeAdminPasscodeHash(uid: String): Flow<String> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        emitAll(
            db.collection("admins").document(uid).snapshots()
                .map { it.getString("passcodeHash") ?: "" }
                .logFirestoreErrors(uid, "admins/$uid")
        )
    }

    fun observeAppConfig(): Flow<AppConfig> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("app_config").document("global").snapshots()
                .map { snap ->
                    snap.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: AppConfig()
                }
                .logFirestoreErrors(uid, "app_config/global")
        )
    }

    fun observeVipPlans(): Flow<List<VipPlan>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("vip_plans").snapshots()
                .map { snap ->
                    snap.toObjects(VipPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.level }
                }
                .logFirestoreErrors(uid, "vip_plans")
        )
    }

    fun observeProducts(): Flow<List<Product>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("products").snapshots()
                .map { snap ->
                    snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.featured }
                }
                .logFirestoreErrors(uid, "products")
        )
    }

    fun observeCoupons(): Flow<List<Coupon>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("coupons").snapshots()
                .map { snap ->
                    snap.toObjects(Coupon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, "coupons")
        )
    }

    fun observeNotices(): Flow<List<Notice>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("notices").snapshots()
                .map { snap ->
                    snap.toObjects(Notice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, "notices")
        )
    }

    fun observePersonalNotices(uid: String): Flow<List<PersonalNotice>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        emitAll(
            db.collection("users").document(uid).collection("personal_notices").snapshots()
                .map { snap ->
                    snap.toObjects(PersonalNotice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, "users/$uid/personal_notices")
        )
    }

    fun observeUserTransactions(uid: String): Flow<List<WalletTransaction>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        emitAll(
            db.collection("wallet_transactions").whereEqualTo("userId", uid).snapshots()
                .map { snap ->
                    snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, "wallet_transactions")
        )
    }

    fun observeUserWithdrawals(uid: String): Flow<List<WithdrawalRequest>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        emitAll(
            db.collection("withdrawals").whereEqualTo("userId", uid).snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, "withdrawals")
        )
    }

    fun observeUserOrders(uid: String): Flow<List<Order>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        emitAll(
            db.collection("orders").whereEqualTo("userId", uid).snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, "orders")
        )
    }

    fun observeMyTeam(uid: String): Flow<List<ReferralRecord>> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        emitAll(
            db.collection("referrals").whereEqualTo("referrerUid", uid).snapshots()
                .map { snap ->
                    snap.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, "referrals")
        )
    }

    suspend fun ensureUserProfile(
        user: FirebaseUser,
        initialPhone: String = "",
        initialReferralCode: String = ""
    ): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid)
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val cleanPhone = initialPhone.filter { it.isDigit() || it == '+' }.take(20)
            if (!snap.exists()) {
                val safeName = (user.displayName?.takeIf { it.isNotBlank() } ?: user.email?.substringBefore("@") ?: "Member").take(80)
                val refCode = "MK" + uid.take(6).uppercase(Locale.ROOT).filter { it.isLetterOrDigit() }.padEnd(6, 'X')
                val phoneToSave = cleanPhone.ifBlank { user.phoneNumber ?: "" }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to (user.email ?: "member@megakmart.app"),
                    "phone" to phoneToSave,
                    "referralCode" to refCode,
                    "walletBalance" to 0.0,
                    "rewardsBalance" to 0.0,
                    "cashbackBalance" to 0.0,
                    "totalSpent" to 0.0,
                    "vipLevel" to 0L,
                    "addresses" to emptyList<String>(),
                    "checkInStreak" to 0L,
                    "completedTaskIds" to emptyList<String>(),
                    "blocked" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(payload).await()

                val masked = if (safeName.length >= 2) "${safeName.take(2)}***" else "Member"
                runCatching {
                    db.collection("referral_codes").document(refCode).set(
                        mapOf(
                            "code" to refCode,
                            "ownerUid" to uid,
                            "ownerMaskedName" to masked,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else if (cleanPhone.isNotBlank() && snap.getString("phone").isNullOrBlank()) {
                userRef.update(
                    mapOf(
                        "phone" to cleanPhone,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val cleanRef = initialReferralCode.trim().uppercase(Locale.ROOT)
            if (cleanRef.isNotBlank()) {
                val freshProfile = userRef.get().await().toObject(UserProfile::class.java)
                if (freshProfile != null && freshProfile.referredByCode.isBlank()) {
                    applyReferralCode(freshProfile, cleanRef)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun completePhoneSignup(profile: UserProfile, rawPhone: String, rawReferralCode: String): Result<Unit> {
        val uid = profile.userId
        val path = "users/$uid"
        return try {
            require(requireUserId() == uid)
            val digitsOnly = rawPhone.filter { it.isDigit() }
            require(digitsOnly.length in 10..15) { "Please enter a valid 10–15 digit mobile number." }
            val formattedPhone = if (rawPhone.trim().startsWith("+")) {
                rawPhone.trim().take(20)
            } else {
                "+91 $digitsOnly".take(20)
            }
            db.collection("users").document(uid).update(
                mapOf(
                    "phone" to formattedPhone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val cleanCode = rawReferralCode.trim().uppercase(Locale.ROOT)
            if (cleanCode.isNotBlank() && profile.referredByCode.isBlank()) {
                applyReferralCode(profile.copy(phone = formattedPhone), cleanCode).getOrThrow()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun applyReferralCode(profile: UserProfile, rawCode: String): Result<Unit> {
        val code = rawCode.trim().uppercase(Locale.ROOT)
        val path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            check(uid == profile.userId)
            require(code.length in 4..24 && code.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
                "Enter a valid referral code."
            }
            require(profile.referredByCode.isBlank()) { "Referral code already linked to your account." }
            require(code != profile.referralCode) { "You cannot use your own referral code." }

            val codeSnap = db.collection("referral_codes").document(code).get().await()
            require(codeSnap.exists()) { "Referral code '$code' not found." }
            val inviterUid = codeSnap.getString("ownerUid") ?: error("Invalid referral record.")
            require(inviterUid != uid) { "Self-referral is not permitted." }

            val maskedSelf = if (profile.displayName.length >= 2) "${profile.displayName.take(2)}***" else "Member"
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "referredByCode" to code,
                    "referredByUid" to inviterUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val l1Id = "${inviterUid}_${uid}_L1"
            batch.set(
                db.collection("referrals").document(l1Id),
                mapOf(
                    "referrerUid" to inviterUid,
                    "referredUid" to uid,
                    "maskedName" to maskedSelf,
                    "level" to 1L,
                    "vipLevel" to profile.vipLevel,
                    "activeMember" to (profile.vipLevel > 0L || profile.totalSpent > 0.0),
                    "totalCommissionEarned" to 0.0,
                    "claimedCommission" to 0.0,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun claimDailyCheckIn(profile: UserProfile, config: AppConfig): Result<Double> {
        val uid = profile.userId
        val path = "users/$uid"
        return try {
            require(requireUserId() == uid)
            require(!profile.blocked) { "Account is currently restricted." }
            val today = todayKey()
            require(profile.lastCheckInDate != today) { "Daily check-in already claimed today!" }
            val reward = config.dailyCheckInReward.coerceIn(1.0, 500.0)
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "rewardsBalance" to profile.rewardsBalance + reward,
                    "lastCheckInDate" to today,
                    "checkInStreak" to profile.checkInStreak + 1L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val txRef = db.collection("wallet_transactions").document()
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "userName" to profile.displayName.ifBlank { "Member" },
                    "type" to "CHECKIN",
                    "amount" to reward,
                    "channel" to "Daily Check-In",
                    "referenceId" to "CHK-${today}-${uid.take(6)}",
                    "status" to "SUCCESSFUL",
                    "note" to "Day ${profile.checkInStreak + 1} check-in reward",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val noticeRef = db.collection("users").document(uid).collection("personal_notices").document()
            batch.set(
                noticeRef,
                mapOf(
                    "title" to "Daily Check-In Credited",
                    "body" to "You received ₹${"%.2f".format(reward)} for Day ${profile.checkInStreak + 1} check-in!",
                    "category" to "CHECKIN",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(reward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun spinLuckyDraw(profile: UserProfile, prizeAmount: Double, prizeLabel: String): Result<Double> {
        val uid = profile.userId
        val path = "users/$uid"
        return try {
            require(requireUserId() == uid)
            require(!profile.blocked) { "Account is currently restricted." }
            val today = todayKey()
            require(profile.lastSpinDate != today) { "Daily Lucky Draw already spun today! Come back tomorrow." }
            val safePrize = prizeAmount.coerceIn(0.0, 500.0)
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "rewardsBalance" to profile.rewardsBalance + safePrize,
                    "lastSpinDate" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (safePrize > 0.0) {
                batch.set(
                    db.collection("wallet_transactions").document(),
                    mapOf(
                        "userId" to uid,
                        "userName" to profile.displayName.ifBlank { "Member" },
                        "type" to "LUCKY_DRAW",
                        "amount" to safePrize,
                        "channel" to "Lucky Wheel",
                        "referenceId" to "SPIN-${today}-${uid.take(6)}",
                        "status" to "SUCCESSFUL",
                        "note" to "Lucky Draw prize: $prizeLabel",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(safePrize)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimTaskReward(profile: UserProfile, taskId: String, rewardAmount: Double, title: String): Result<Double> {
        val uid = profile.userId
        val path = "users/$uid"
        return try {
            require(requireUserId() == uid)
            require(!profile.blocked) { "Account is restricted." }
            require(!profile.completedTaskIds.contains(taskId)) { "Task reward already claimed." }
            val safeReward = rewardAmount.coerceIn(1.0, 500.0)
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "rewardsBalance" to profile.rewardsBalance + safeReward,
                    "completedTaskIds" to (profile.completedTaskIds + taskId).take(30),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("wallet_transactions").document(),
                mapOf(
                    "userId" to uid,
                    "userName" to profile.displayName.ifBlank { "Member" },
                    "type" to "TASK_REWARD",
                    "amount" to safeReward,
                    "channel" to "Shopping Task",
                    "referenceId" to "TASK-${taskId}-${uid.take(6)}",
                    "status" to "SUCCESSFUL",
                    "note" to "Completed task: $title",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(safeReward)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitWalletTopUp(
        profile: UserProfile,
        amount: Double,
        channel: String,
        utrReference: String,
        config: AppConfig
    ): Result<String> {
        val path = "wallet_transactions"
        return try {
            val uid = requireUserId()
            check(uid == profile.userId)
            require(!profile.blocked) { "Account is restricted." }
            require(amount >= config.minTopUp && amount <= config.maxTopUp) {
                "Amount must be between ₹${config.minTopUp.toInt()} and ₹${config.maxTopUp.toInt()}."
            }
            val cleanRef = utrReference.trim()
            require(cleanRef.length >= 4 && cleanRef.length <= 80) {
                "Enter a valid UTR / Transaction Reference (4-80 characters)."
            }
            // Duplicate transaction prevention
            val existingDup = db.collection("wallet_transactions")
                .whereEqualTo("userId", uid)
                .get()
                .await()
                .toObjects(WalletTransaction::class.java)
                .any { it.referenceId.equals(cleanRef, ignoreCase = true) && it.type == "TOPUP" }
            require(!existingDup) { "Duplicate transaction reference ID detected." }

            val txRef = db.collection("wallet_transactions").document()
            val batch = db.batch()
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "userName" to profile.displayName.ifBlank { "Member" },
                    "type" to "TOPUP",
                    "amount" to amount,
                    "channel" to channel,
                    "referenceId" to cleanRef,
                    "status" to "PENDING",
                    "note" to "Awaiting payment verification ($channel)",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("users").document(uid).collection("personal_notices").document(),
                mapOf(
                    "title" to "Top-up Request Submitted",
                    "body" to "Wallet recharge of ₹${"%.2f".format(amount)} via $channel (Ref: $cleanRef) is pending verification.",
                    "category" to "ORDER",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(txRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun placeOrder(
        profile: UserProfile,
        cartItems: List<CartItem>,
        coupon: Coupon?,
        deliveryAddress: String,
        vipPlan: VipPlan?,
        config: AppConfig
    ): Result<String> {
        val uid = profile.userId
        val path = "orders"
        return try {
            require(requireUserId() == uid)
            require(!profile.blocked) { "Account is restricted." }
            require(cartItems.isNotEmpty()) { "Your cart is empty." }
            val cleanAddress = deliveryAddress.trim()
            require(cleanAddress.length >= 5 && cleanAddress.length <= 300) {
                "Please enter a valid delivery address."
            }
            for (item in cartItems) {
                require(item.quantity > 0 && item.product.stock >= item.quantity) {
                    "Insufficient stock for ${item.product.name}."
                }
            }

            val subtotal = cartItems.sumOf { it.product.discountedPrice * it.quantity }
            val vipDiscountRate = (vipPlan?.discountPercent ?: 0.0).coerceIn(0.0, 80.0)
            val vipDiscount = subtotal * (vipDiscountRate / 100.0)
            val couponDiscount = if (coupon != null && coupon.active && subtotal >= coupon.minOrderAmount) {
                min(subtotal * (coupon.discountPercent / 100.0), coupon.maxDiscount)
            } else 0.0
            val totalDiscount = (vipDiscount + couponDiscount).coerceAtMost(subtotal)
            val totalPaid = (subtotal - totalDiscount).coerceAtLeast(0.0)
            require(profile.walletBalance >= totalPaid) {
                "Insufficient Shopping Wallet balance. Please add money first."
            }

            val cashbackRate = (vipPlan?.cashbackPercent ?: 1.0).coerceIn(0.0, 50.0)
            val cashbackEarned = (totalPaid * (cashbackRate / 100.0)).coerceAtMost(5000.0)
            val itemsSummary = cartItems.take(25).map {
                "${it.product.name} x${it.quantity} (₹${"%.2f".format(it.product.discountedPrice * it.quantity)})"
            }

            val orderRef = db.collection("orders").document()
            val batch = db.batch()
            val orderPayload = mutableMapOf<String, Any>(
                "userId" to uid,
                "userName" to profile.displayName.ifBlank { "Member" },
                "itemsSummary" to itemsSummary,
                "subtotal" to subtotal,
                "discountAmount" to totalDiscount,
                "cashbackEarned" to cashbackEarned,
                "totalPaid" to totalPaid,
                "deliveryAddress" to cleanAddress,
                "status" to "PLACED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (coupon != null && couponDiscount > 0.0) {
                orderPayload["couponCode"] = coupon.code
            }
            batch.set(orderRef, orderPayload)

            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "walletBalance" to (profile.walletBalance - totalPaid).coerceAtLeast(0.0),
                    "cashbackBalance" to profile.cashbackBalance + cashbackEarned,
                    "totalSpent" to profile.totalSpent + totalPaid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            for (item in cartItems) {
                if (item.product.id.isNotBlank()) {
                    batch.update(
                        db.collection("products").document(item.product.id),
                        mapOf(
                            "stock" to (item.product.stock - item.quantity).coerceAtLeast(0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            batch.set(
                db.collection("wallet_transactions").document(),
                mapOf(
                    "userId" to uid,
                    "userName" to profile.displayName.ifBlank { "Member" },
                    "type" to "ORDER_PAYMENT",
                    "amount" to totalPaid.coerceAtLeast(0.01),
                    "channel" to "Shopping Wallet",
                    "referenceId" to "ORD-${orderRef.id.take(10).uppercase(Locale.ROOT)}",
                    "status" to "SUCCESSFUL",
                    "note" to "Order payment (${cartItems.size} item(s))",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (cashbackEarned > 0.0) {
                batch.set(
                    db.collection("wallet_transactions").document(),
                    mapOf(
                        "userId" to uid,
                        "userName" to profile.displayName.ifBlank { "Member" },
                        "type" to "CASHBACK",
                        "amount" to cashbackEarned,
                        "channel" to "VIP Cashback",
                        "referenceId" to "CBK-${orderRef.id.take(10).uppercase(Locale.ROOT)}",
                        "status" to "SUCCESSFUL",
                        "note" to "${cashbackRate}% VIP cashback credited",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.set(
                db.collection("users").document(uid).collection("personal_notices").document(),
                mapOf(
                    "title" to "Order Placed Successfully",
                    "body" to "Order #${orderRef.id.take(8).uppercase(Locale.ROOT)} for ₹${"%.2f".format(totalPaid)} confirmed. Cashback earned: ₹${"%.2f".format(cashbackEarned)}.",
                    "category" to "ORDER",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            // Update L1 referral commission if eligible
            if (profile.referredByUid.isNotBlank() && totalPaid > 0.0 && config.referralL1Rate > 0.0) {
                val l1Id = "${profile.referredByUid}_${uid}_L1"
                val refSnap = db.collection("referrals").document(l1Id).get().await()
                if (refSnap.exists()) {
                    val prevComm = refSnap.getDouble("totalCommissionEarned") ?: 0.0
                    val commission = (totalPaid * (config.referralL1Rate / 100.0)).coerceAtMost(10000.0)
                    batch.update(
                        db.collection("referrals").document(l1Id),
                        mapOf(
                            "vipLevel" to profile.vipLevel,
                            "activeMember" to true,
                            "totalCommissionEarned" to prevComm + commission
                        )
                    )
                }
            }

            batch.commit().await()
            Result.success(orderRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun upgradeVip(profile: UserProfile, targetPlan: VipPlan, config: AppConfig): Result<Unit> {
        val uid = profile.userId
        val path = "users/$uid"
        return try {
            require(requireUserId() == uid)
            require(!profile.blocked) { "Account is restricted." }
            require(targetPlan.level > profile.vipLevel) { "You already hold VIP ${profile.vipLevel} or higher." }
            require(profile.walletBalance >= targetPlan.price) {
                "Insufficient Wallet Balance. Need ₹${"%.2f".format(targetPlan.price)}."
            }

            val expiryMillis = System.currentTimeMillis() + targetPlan.validityDays * 86_400_000L
            val expiryTimestamp = Timestamp(Date(expiryMillis))
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "walletBalance" to (profile.walletBalance - targetPlan.price).coerceAtLeast(0.0),
                    "totalSpent" to profile.totalSpent + targetPlan.price,
                    "vipLevel" to targetPlan.level,
                    "vipExpiresAt" to expiryTimestamp,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (targetPlan.price > 0.0) {
                batch.set(
                    db.collection("wallet_transactions").document(),
                    mapOf(
                        "userId" to uid,
                        "userName" to profile.displayName.ifBlank { "Member" },
                        "type" to "VIP_UPGRADE",
                        "amount" to targetPlan.price,
                        "channel" to "Shopping Wallet",
                        "referenceId" to "VIP${targetPlan.level}-${System.currentTimeMillis()}",
                        "status" to "SUCCESSFUL",
                        "note" to "Upgraded to ${targetPlan.name} (${targetPlan.validityDays} days)",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                db.collection("users").document(uid).collection("personal_notices").document(),
                mapOf(
                    "title" to "Membership Upgraded to ${targetPlan.name}",
                    "body" to "Enjoy ${targetPlan.discountPercent}% shopping discount and ${targetPlan.cashbackPercent}% cashback!",
                    "category" to "MEMBERSHIP",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            if (profile.referredByUid.isNotBlank() && targetPlan.price > 0.0 && config.referralL1Rate > 0.0) {
                val l1Id = "${profile.referredByUid}_${uid}_L1"
                val refSnap = db.collection("referrals").document(l1Id).get().await()
                if (refSnap.exists()) {
                    val prevComm = refSnap.getDouble("totalCommissionEarned") ?: 0.0
                    val commission = (targetPlan.price * (config.referralL1Rate / 100.0)).coerceAtMost(10000.0)
                    batch.update(
                        db.collection("referrals").document(l1Id),
                        mapOf(
                            "vipLevel" to targetPlan.level,
                            "activeMember" to true,
                            "totalCommissionEarned" to prevComm + commission
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimCashbackToRewards(profile: UserProfile): Result<Double> {
        val uid = profile.userId
        val path = "users/$uid"
        return try {
            require(requireUserId() == uid)
            require(!profile.blocked) { "Account is restricted." }
            val amount = profile.cashbackBalance
            require(amount >= 1.0) { "Minimum ₹1.00 cashback required to transfer to Rewards Balance." }
            db.collection("users").document(uid).update(
                mapOf(
                    "cashbackBalance" to 0.0,
                    "rewardsBalance" to profile.rewardsBalance + amount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(amount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimReferralCommissions(profile: UserProfile, team: List<ReferralRecord>): Result<Double> {
        val uid = profile.userId
        val path = "referrals"
        return try {
            require(requireUserId() == uid)
            val claimable = team.filter { it.totalCommissionEarned > it.claimedCommission }
            val totalDelta = claimable.sumOf { it.totalCommissionEarned - it.claimedCommission }
            require(totalDelta >= 1.0) { "No claimable referral commissions yet." }
            val safeDelta = totalDelta.coerceAtMost(5000.0)
            val batch = db.batch()
            var remaining = safeDelta
            for (rec in claimable) {
                if (remaining <= 0.0) break
                val avail = rec.totalCommissionEarned - rec.claimedCommission
                val take = min(avail, remaining)
                remaining -= take
                batch.update(
                    db.collection("referrals").document(rec.id),
                    mapOf("claimedCommission" to rec.claimedCommission + take)
                )
            }
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "rewardsBalance" to profile.rewardsBalance + safeDelta,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("wallet_transactions").document(),
                mapOf(
                    "userId" to uid,
                    "userName" to profile.displayName.ifBlank { "Member" },
                    "type" to "REFERRAL_BONUS",
                    "amount" to safeDelta,
                    "channel" to "Team Commission",
                    "referenceId" to "REF-${System.currentTimeMillis()}",
                    "status" to "SUCCESSFUL",
                    "note" to "Claimed eligible team commission",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(safeDelta)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBankAndUpi(
        uid: String,
        holderName: String,
        accountNumber: String,
        ifsc: String,
        upiId: String
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            require(requireUserId() == uid)
            require(holderName.trim().length in 2..80) { "Enter valid account holder name." }
            if (accountNumber.isNotBlank()) {
                require(accountNumber.trim().length in 6..32) { "Enter a valid bank account number." }
                require(ifsc.trim().length in 4..20) { "Enter a valid IFSC / routing code." }
            }
            require(accountNumber.isNotBlank() || upiId.isNotBlank()) { "Provide a Bank Account or UPI ID." }
            db.collection("users").document(uid).update(
                mapOf(
                    "bankHolderName" to holderName.trim().take(80),
                    "bankAccountNumber" to accountNumber.trim().take(32),
                    "bankIfsc" to ifsc.trim().uppercase(Locale.ROOT).take(20),
                    "upiId" to upiId.trim().take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setTransactionPassword(uid: String, rawPassword: String): Result<Unit> {
        val path = "users/$uid"
        return try {
            require(requireUserId() == uid)
            require(rawPassword.length in 4..32) { "Transaction password must be 4-32 characters." }
            val hash = sha256Hash(rawPassword, uid)
            db.collection("users").document(uid).update(
                mapOf(
                    "txPasswordHash" to hash,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileContact(uid: String, displayName: String, phone: String): Result<Unit> {
        val path = "users/$uid"
        return try {
            require(requireUserId() == uid)
            require(displayName.trim().length in 1..80) { "Display name cannot be empty." }
            require(phone.trim().length <= 20) { "Phone number is too long." }
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to displayName.trim().take(80),
                    "phone" to phone.trim().take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAddresses(uid: String, addresses: List<String>): Result<Unit> {
        val path = "users/$uid"
        return try {
            require(requireUserId() == uid)
            val clean = addresses.map { it.trim() }.filter { it.length >= 5 }.take(10)
            db.collection("users").document(uid).update(
                mapOf(
                    "addresses" to clean,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitWithdrawal(
        profile: UserProfile,
        amount: Double,
        method: String,
        txPassword: String,
        config: AppConfig
    ): Result<Unit> {
        val uid = profile.userId
        val path = "withdrawals"
        return try {
            require(requireUserId() == uid)
            require(!profile.blocked) { "Account is restricted." }
            require(profile.txPasswordHash.isNotBlank()) { "Please set a Transaction Password first." }
            require(sha256Hash(txPassword, uid) == profile.txPasswordHash) {
                "Incorrect transaction password."
            }
            require(amount >= config.minWithdraw && amount <= config.maxWithdraw) {
                "Withdrawal must be between ₹${config.minWithdraw.toInt()} and ₹${config.maxWithdraw.toInt()}."
            }
            require(profile.rewardsBalance >= amount) {
                "Insufficient verified Rewards Balance."
            }
            val dest = if (method == "BANK") {
                require(profile.bankAccountNumber.isNotBlank() && profile.bankIfsc.isNotBlank()) {
                    "Please bind your bank card details first."
                }
                "${profile.bankHolderName} • ${profile.bankAccountNumber.takeLast(4).padStart(profile.bankAccountNumber.length, '*')} (${profile.bankIfsc})"
            } else {
                require(profile.upiId.isNotBlank()) { "Please bind your UPI ID first." }
                "UPI: ${profile.upiId}"
            }

            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "rewardsBalance" to (profile.rewardsBalance - amount).coerceAtLeast(0.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("withdrawals").document(),
                mapOf(
                    "userId" to uid,
                    "userName" to profile.displayName.ifBlank { "Member" },
                    "amount" to amount,
                    "method" to method,
                    "destinationSummary" to dest.take(140),
                    "status" to "PENDING",
                    "adminNote" to "Awaiting admin review",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("users").document(uid).collection("personal_notices").document(),
                mapOf(
                    "title" to "Withdrawal Request Submitted",
                    "body" to "Payout request of ₹${"%.2f".format(amount)} to $dest is pending approval.",
                    "category" to "CASHBACK",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markPersonalNoticeRead(uid: String, noticeId: String): Result<Unit> {
        val path = "users/$uid/personal_notices/$noticeId"
        return try {
            require(requireUserId() == uid)
            db.document(path).update(mapOf("read" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    companion object {
        fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
}
