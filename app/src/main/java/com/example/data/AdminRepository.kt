package com.example.data

import com.example.data.model.ActivityLog
import com.example.data.model.AppConfig
import com.example.data.model.Coupon
import com.example.data.model.Order
import com.example.data.model.Product
import com.example.data.model.UserProfile
import com.example.data.model.VipPlan
import com.example.data.model.WalletTransaction
import com.example.data.model.WithdrawalRequest
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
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
import java.util.concurrent.CancellationException

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireAdminActor(): Pair<String, String> {
        val user = auth.currentUser ?: throw IllegalStateException("Admin must be signed in.")
        return user.uid to (user.email ?: "")
    }

    private fun <T> Flow<T>.logAdminErrors(path: String): Flow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser != null) {
                handleFirestoreError(toLog, OperationType.LIST, path)
            }
            throw error
        }

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        requireAdminActor()
        emitAll(
            db.collection("users").snapshots()
                .map { snap -> snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAdminErrors("users")
        )
    }

    fun observeAllTransactions(): Flow<List<WalletTransaction>> = flow {
        requireAdminActor()
        emitAll(
            db.collection("wallet_transactions").snapshots()
                .map { snap ->
                    snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAdminErrors("wallet_transactions")
        )
    }

    fun observeAllWithdrawals(): Flow<List<WithdrawalRequest>> = flow {
        requireAdminActor()
        emitAll(
            db.collection("withdrawals").snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAdminErrors("withdrawals")
        )
    }

    fun observeAllOrders(): Flow<List<Order>> = flow {
        requireAdminActor()
        emitAll(
            db.collection("orders").snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAdminErrors("orders")
        )
    }

    fun observeActivityLogs(): Flow<List<ActivityLog>> = flow {
        requireAdminActor()
        emitAll(
            db.collection("activity_logs").snapshots()
                .map { snap ->
                    snap.toObjects(ActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAdminErrors("activity_logs")
        )
    }

    private fun appendAuditLog(batch: com.google.firebase.firestore.WriteBatch, actorUid: String, actorEmail: String, action: String, details: String) {
        batch.set(
            db.collection("activity_logs").document(),
            mapOf(
                "actorUid" to actorUid,
                "actorEmail" to actorEmail.take(160),
                "action" to action.take(80),
                "details" to details.take(500),
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
    }

    suspend fun reviewTopUp(tx: WalletTransaction, approve: Boolean, note: String): Result<Unit> {
        val path = "wallet_transactions/${tx.id}"
        return try {
            val (actorUid, actorEmail) = requireAdminActor()
            require(tx.status == "PENDING") { "Transaction already processed." }
            val userSnap = db.collection("users").document(tx.userId).get().await()
            val currentWallet = userSnap.getDouble("walletBalance") ?: 0.0

            val batch = db.batch()
            val newStatus = if (approve) "SUCCESSFUL" else "REJECTED"
            batch.update(
                db.collection("wallet_transactions").document(tx.id),
                mapOf(
                    "status" to newStatus,
                    "note" to note.ifBlank { if (approve) "Approved by Admin" else "Rejected by Admin" }.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (approve && userSnap.exists()) {
                batch.update(
                    db.collection("users").document(tx.userId),
                    mapOf(
                        "walletBalance" to currentWallet + tx.amount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                db.collection("users").document(tx.userId).collection("personal_notices").document(),
                mapOf(
                    "title" to if (approve) "Wallet Top-up Approved" else "Wallet Top-up Rejected",
                    "body" to if (approve) "₹${"%.2f".format(tx.amount)} has been credited to your Shopping Wallet." else "Your top-up of ₹${"%.2f".format(tx.amount)} was rejected: $note",
                    "category" to "ORDER",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            appendAuditLog(batch, actorUid, actorEmail, "TOPUP_$newStatus", "Tx ${tx.id} (₹${tx.amount}) for ${tx.userName}")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewWithdrawal(wd: WithdrawalRequest, approve: Boolean, note: String): Result<Unit> {
        val path = "withdrawals/${wd.id}"
        return try {
            val (actorUid, actorEmail) = requireAdminActor()
            require(wd.status == "PENDING") { "Withdrawal already processed." }
            val userSnap = db.collection("users").document(wd.userId).get().await()
            val currentRewards = userSnap.getDouble("rewardsBalance") ?: 0.0

            val batch = db.batch()
            val newStatus = if (approve) "APPROVED" else "REJECTED"
            batch.update(
                db.collection("withdrawals").document(wd.id),
                mapOf(
                    "status" to newStatus,
                    "adminNote" to note.ifBlank { if (approve) "Payout processed" else "Rejected and refunded" }.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (!approve && userSnap.exists()) {
                batch.update(
                    db.collection("users").document(wd.userId),
                    mapOf(
                        "rewardsBalance" to currentRewards + wd.amount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                db.collection("users").document(wd.userId).collection("personal_notices").document(),
                mapOf(
                    "title" to if (approve) "Withdrawal Approved" else "Withdrawal Rejected & Refunded",
                    "body" to if (approve) "₹${"%.2f".format(wd.amount)} sent to ${wd.destinationSummary}." else "₹${"%.2f".format(wd.amount)} refunded to your Rewards Balance. $note",
                    "category" to "CASHBACK",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            appendAuditLog(batch, actorUid, actorEmail, "WITHDRAW_$newStatus", "Withdrawal ${wd.id} (₹${wd.amount}) for ${wd.userName}")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(order: Order, newStatus: String): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val (actorUid, actorEmail) = requireAdminActor()
            val batch = db.batch()
            batch.update(
                db.collection("orders").document(order.id),
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("users").document(order.userId).collection("personal_notices").document(),
                mapOf(
                    "title" to "Order Status: $newStatus",
                    "body" to "Your order #${order.id.take(8).uppercase()} is now $newStatus.",
                    "category" to "ORDER",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            appendAuditLog(batch, actorUid, actorEmail, "ORDER_STATUS", "Order ${order.id} -> $newStatus")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProduct(product: Product): Result<Unit> {
        val path = "products"
        return try {
            val (actorUid, actorEmail) = requireAdminActor()
            require(product.name.trim().length in 2..120) { "Product name must be 2-120 chars." }
            require(product.originalPrice > 0.0 && product.discountedPrice > 0.0 && product.discountedPrice <= product.originalPrice) {
                "Discounted price must be > 0 and <= original price."
            }
            val docRef = if (product.id.isBlank()) db.collection("products").document() else db.collection("products").document(product.id)
            val batch = db.batch()
            if (product.id.isBlank()) {
                batch.set(
                    docRef,
                    mapOf(
                        "name" to product.name.trim(),
                        "description" to product.description.trim().take(1000),
                        "category" to product.category.trim().take(50),
                        "originalPrice" to product.originalPrice,
                        "discountedPrice" to product.discountedPrice,
                        "stock" to product.stock.coerceAtLeast(0L),
                        "imageUrl" to product.imageUrl.trim().take(1000),
                        "featured" to product.featured,
                        "active" to product.active,
                        "rating" to product.rating.coerceIn(0.0, 5.0),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    docRef,
                    mapOf(
                        "name" to product.name.trim(),
                        "description" to product.description.trim().take(1000),
                        "category" to product.category.trim().take(50),
                        "originalPrice" to product.originalPrice,
                        "discountedPrice" to product.discountedPrice,
                        "stock" to product.stock.coerceAtLeast(0L),
                        "imageUrl" to product.imageUrl.trim().take(1000),
                        "featured" to product.featured,
                        "active" to product.active,
                        "rating" to product.rating.coerceIn(0.0, 5.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            appendAuditLog(batch, actorUid, actorEmail, "SAVE_PRODUCT", "Saved product ${product.name}")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val path = "products/$productId"
        return try {
            val (actorUid, actorEmail) = requireAdminActor()
            val batch = db.batch()
            batch.delete(db.collection("products").document(productId))
            appendAuditLog(batch, actorUid, actorEmail, "DELETE_PRODUCT", "Deleted product $productId")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveVipPlan(plan: VipPlan): Result<Unit> {
        val docId = plan.id.ifBlank { "vip_${plan.level}" }
        val path = "vip_plans/$docId"
        return try {
            val (actorUid, actorEmail) = requireAdminActor()
            val batch = db.batch()
            batch.set(
                db.collection("vip_plans").document(docId),
                mapOf(
                    "level" to plan.level.coerceIn(0L, 8L),
                    "name" to plan.name.trim().take(60),
                    "price" to plan.price.coerceAtLeast(0.0),
                    "discountPercent" to plan.discountPercent.coerceIn(0.0, 80.0),
                    "cashbackPercent" to plan.cashbackPercent.coerceIn(0.0, 50.0),
                    "validityDays" to plan.validityDays.coerceIn(1L, 3650L),
                    "benefits" to plan.benefits.take(10),
                    "active" to plan.active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            appendAuditLog(batch, actorUid, actorEmail, "SAVE_VIP", "Updated ${plan.name} (₹${plan.price})")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCoupon(coupon: Coupon): Result<Unit> {
        val code = coupon.code.trim().uppercase()
        val path = "coupons/$code"
        return try {
            val (actorUid, actorEmail) = requireAdminActor()
            require(code.length in 2..32 && code.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
                "Coupon code must be alphanumeric (2-32 chars)."
            }
            val batch = db.batch()
            batch.set(
                db.collection("coupons").document(code),
                mapOf(
                    "code" to code,
                    "discountPercent" to coupon.discountPercent.coerceIn(1.0, 90.0),
                    "maxDiscount" to coupon.maxDiscount.coerceAtLeast(0.0),
                    "minOrderAmount" to coupon.minOrderAmount.coerceAtLeast(0.0),
                    "active" to coupon.active,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            appendAuditLog(batch, actorUid, actorEmail, "SAVE_COUPON", "Coupon $code (${coupon.discountPercent}%)")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCoupon(couponId: String): Result<Unit> {
        val path = "coupons/$couponId"
        return try {
            requireAdminActor()
            db.collection("coupons").document(couponId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAppConfig(config: AppConfig): Result<Unit> {
        val path = "app_config/global"
        return try {
            val (actorUid, actorEmail) = requireAdminActor()
            require(config.minTopUp in 1.0..100000.0 && config.maxTopUp >= config.minTopUp) {
                "Invalid top-up limits."
            }
            require(config.minWithdraw in 1.0..100000.0 && config.maxWithdraw >= config.minWithdraw) {
                "Invalid withdrawal limits."
            }
            val batch = db.batch()
            batch.set(
                db.collection("app_config").document("global"),
                mapOf(
                    "minTopUp" to config.minTopUp,
                    "maxTopUp" to config.maxTopUp,
                    "minWithdraw" to config.minWithdraw,
                    "maxWithdraw" to config.maxWithdraw,
                    "dailyCheckInReward" to config.dailyCheckInReward.coerceIn(0.0, 500.0),
                    "referralL1Rate" to config.referralL1Rate.coerceIn(0.0, 50.0),
                    "referralL2Rate" to config.referralL2Rate.coerceIn(0.0, 30.0),
                    "referralL3Rate" to config.referralL3Rate.coerceIn(0.0, 20.0),
                    "upiEnabled" to config.upiEnabled,
                    "qrEnabled" to config.qrEnabled,
                    "bankPayEnabled" to config.bankPayEnabled,
                    "gatewayPayEnabled" to config.gatewayPayEnabled,
                    "officialUpiId" to config.officialUpiId.trim().take(120),
                    "officialQrUrl" to config.officialQrUrl.take(195000),
                    "telegramUrl" to config.telegramUrl.trim().take(300),
                    "supportEmail" to config.supportEmail.trim().take(160),
                    "announcementBanner" to config.announcementBanner.trim().take(400),
                    "maintenanceMode" to config.maintenanceMode,
                    "cashbackDisclosure" to config.cashbackDisclosure.trim().take(600),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            appendAuditLog(batch, actorUid, actorEmail, "UPDATE_CONFIG", "Updated platform limits, QR & reward settings")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleUserBlock(targetUid: String, blocked: Boolean): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            val (actorUid, actorEmail) = requireAdminActor()
            val batch = db.batch()
            batch.update(
                db.collection("users").document(targetUid),
                mapOf(
                    "blocked" to blocked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            appendAuditLog(batch, actorUid, actorEmail, if (blocked) "BLOCK_USER" else "UNBLOCK_USER", "User $targetUid")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adjustUserBalance(user: UserProfile, walletDelta: Double, rewardsDelta: Double, reason: String): Result<Unit> {
        val path = "users/${user.userId}"
        return try {
            val (actorUid, actorEmail) = requireAdminActor()
            val newWallet = (user.walletBalance + walletDelta).coerceAtLeast(0.0)
            val newRewards = (user.rewardsBalance + rewardsDelta).coerceAtLeast(0.0)
            val batch = db.batch()
            batch.update(
                db.collection("users").document(user.userId),
                mapOf(
                    "walletBalance" to newWallet,
                    "rewardsBalance" to newRewards,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (walletDelta != 0.0 || rewardsDelta != 0.0) {
                batch.set(
                    db.collection("wallet_transactions").document(),
                    mapOf(
                        "userId" to user.userId,
                        "userName" to user.displayName.ifBlank { "Member" },
                        "type" to "ADMIN_ADJUST",
                        "amount" to kotlin.math.abs(if (walletDelta != 0.0) walletDelta else rewardsDelta).coerceAtLeast(0.01),
                        "channel" to "Admin Panel",
                        "referenceId" to "ADM-${System.currentTimeMillis()}",
                        "status" to "SUCCESSFUL",
                        "note" to reason.ifBlank { "Admin adjustment" }.take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            appendAuditLog(batch, actorUid, actorEmail, "ADJUST_BALANCE", "User ${user.displayName}: WΔ=$walletDelta RΔ=$rewardsDelta")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishNotice(title: String, body: String, category: String): Result<Unit> {
        val path = "notices"
        return try {
            val (actorUid, actorEmail) = requireAdminActor()
            require(title.trim().length in 2..140) { "Title must be 2-140 characters." }
            require(body.trim().length in 2..1500) { "Message must be 2-1500 characters." }
            val batch = db.batch()
            batch.set(
                db.collection("notices").document(),
                mapOf(
                    "title" to title.trim(),
                    "body" to body.trim(),
                    "category" to category,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            appendAuditLog(batch, actorUid, actorEmail, "PUBLISH_NOTICE", "Published notice: $title")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotice(noticeId: String): Result<Unit> {
        val path = "notices/$noticeId"
        return try {
            requireAdminActor()
            db.collection("notices").document(noticeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun setAdminPasscode(rawPasscode: String): Result<Unit> {
        val clean = rawPasscode.trim()
        return try {
            val (actorUid, actorEmail) = requireAdminActor()
            require(clean.length in 6..64) { "Admin password must be 6-64 characters." }
            val hash = sha256Hash(clean, actorUid)
            val docRef = db.collection("admins").document(actorUid)
            val snap = docRef.get().await()
            val batch = db.batch()
            val createdAtValue: Any = snap.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()
            batch.set(
                docRef,
                mapOf(
                    "uid" to actorUid,
                    "email" to actorEmail.ifBlank { "admin@megakmart.app" }.take(160),
                    "passcodeHash" to hash,
                    "createdAt" to createdAtValue
                )
            )
            appendAuditLog(batch, actorUid, actorEmail, "UPDATE_ADMIN_PASSCODE", "Updated hashed admin panel password")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "admins")
            Result.failure(e)
        }
    }

    fun verifyAdminPasscode(rawPasscode: String, storedHash: String): Boolean {
        val uid = auth.currentUser?.uid ?: return false
        if (storedHash.isBlank()) return false
        return sha256Hash(rawPasscode.trim(), uid) == storedHash
    }

    suspend fun seedDefaultsIfNeeded(): Result<Unit> {
        val path = "app_config/global"
        return try {
            requireAdminActor()
            val configSnap = db.collection("app_config").document("global").get().await()
            val vipsSnap = db.collection("vip_plans").limit(1).get().await()
            val prodSnap = db.collection("products").limit(1).get().await()
            val noticeSnap = db.collection("notices").limit(1).get().await()
            val couponSnap = db.collection("coupons").limit(1).get().await()

            val batch = db.batch()
            var hasWrites = false

            if (!configSnap.exists()) {
                val def = AppConfig()
                batch.set(
                    db.collection("app_config").document("global"),
                    mapOf(
                        "minTopUp" to def.minTopUp,
                        "maxTopUp" to def.maxTopUp,
                        "minWithdraw" to def.minWithdraw,
                        "maxWithdraw" to def.maxWithdraw,
                        "dailyCheckInReward" to def.dailyCheckInReward,
                        "referralL1Rate" to def.referralL1Rate,
                        "referralL2Rate" to def.referralL2Rate,
                        "referralL3Rate" to def.referralL3Rate,
                        "upiEnabled" to def.upiEnabled,
                        "qrEnabled" to def.qrEnabled,
                        "bankPayEnabled" to def.bankPayEnabled,
                        "gatewayPayEnabled" to def.gatewayPayEnabled,
                        "officialUpiId" to def.officialUpiId,
                        "officialQrUrl" to def.officialQrUrl,
                        "telegramUrl" to def.telegramUrl,
                        "supportEmail" to def.supportEmail,
                        "announcementBanner" to def.announcementBanner,
                        "maintenanceMode" to def.maintenanceMode,
                        "cashbackDisclosure" to def.cashbackDisclosure,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                hasWrites = true
            }

            if (vipsSnap.isEmpty) {
                defaultVipPlans().forEach { p ->
                    batch.set(
                        db.collection("vip_plans").document("vip_${p.level}"),
                        mapOf(
                            "level" to p.level,
                            "name" to p.name,
                            "price" to p.price,
                            "discountPercent" to p.discountPercent,
                            "cashbackPercent" to p.cashbackPercent,
                            "validityDays" to p.validityDays,
                            "benefits" to p.benefits,
                            "active" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                hasWrites = true
            }

            if (prodSnap.isEmpty) {
                defaultProducts().forEach { prod ->
                    batch.set(
                        db.collection("products").document(),
                        mapOf(
                            "name" to prod.name,
                            "description" to prod.description,
                            "category" to prod.category,
                            "originalPrice" to prod.originalPrice,
                            "discountedPrice" to prod.discountedPrice,
                            "stock" to prod.stock,
                            "imageUrl" to prod.imageUrl,
                            "featured" to prod.featured,
                            "active" to true,
                            "rating" to prod.rating,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                hasWrites = true
            }

            if (couponSnap.isEmpty) {
                listOf(
                    Coupon(code = "MEGA10", discountPercent = 10.0, maxDiscount = 500.0, minOrderAmount = 499.0),
                    Coupon(code = "WELCOME5", discountPercent = 5.0, maxDiscount = 250.0, minOrderAmount = 199.0),
                    Coupon(code = "VIP20", discountPercent = 20.0, maxDiscount = 1500.0, minOrderAmount = 2499.0)
                ).forEach { c ->
                    batch.set(
                        db.collection("coupons").document(c.code),
                        mapOf(
                            "code" to c.code,
                            "discountPercent" to c.discountPercent,
                            "maxDiscount" to c.maxDiscount,
                            "minOrderAmount" to c.minOrderAmount,
                            "active" to true,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                hasWrites = true
            }

            if (noticeSnap.isEmpty) {
                listOf(
                    Triple("Welcome to MEGA K-MART", "Shop curated lifestyle, electronics & home essentials while earning verified VIP cashback and daily rewards.", "ADMIN"),
                    Triple("Daily Check-In & Lucky Wheel Live", "Check in every day and spin the Lucky Wheel to collect bonus rewards directly into your account.", "CHECKIN"),
                    Triple("VIP 1 to VIP 8 Membership Perks", "Unlock up to 25% shopping discounts and 12% eligible purchase cashback with VIP memberships.", "MEMBERSHIP"),
                    Triple("Referral Rewards Program", "Invite friends with your personal referral link and earn transparent commission on eligible purchases.", "REFERRAL"),
                    Triple("Use Code MEGA10 at Checkout", "Apply promo code MEGA10 on orders above ₹499 for an extra 10% instant savings.", "PROMO")
                ).forEach { (t, b, cat) ->
                    batch.set(
                        db.collection("notices").document(),
                        mapOf(
                            "title" to t,
                            "body" to b,
                            "category" to cat,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                hasWrites = true
            }

            if (hasWrites) batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    companion object {
        fun defaultVipPlans(): List<VipPlan> = listOf(
            VipPlan("vip_0", 0, "VIP 0 (Standard)", 0.0, 0.0, 1.0, 3650, listOf("1% base cashback on eligible purchases", "Daily Check-In & Lucky Wheel access", "Standard delivery support")),
            VipPlan("vip_1", 1, "VIP 1 (Emerald Starter)", 290.0, 3.0, 2.5, 49, listOf("3% instant shopping discount", "2.5% verified cashback per order", "Priority order confirmation")),
            VipPlan("vip_2", 2, "VIP 2 (Silver Saver)", 2900.0, 6.0, 4.0, 49, listOf("6% instant shopping discount", "4% verified cashback per order", "Exclusive member coupon access")),
            VipPlan("vip_3", 3, "VIP 3 (Gold Prime)", 9900.0, 9.0, 5.5, 90, listOf("9% instant shopping discount", "5.5% verified cashback per order", "Faster reward withdrawal review")),
            VipPlan("vip_4", 4, "VIP 4 (Platinum Plus)", 18900.0, 12.0, 7.0, 120, listOf("12% instant shopping discount", "7% verified cashback per order", "Dedicated Telegram VIP desk")),
            VipPlan("vip_5", 5, "VIP 5 (Sapphire Elite)", 37900.0, 15.0, 8.5, 180, listOf("15% instant shopping discount", "8.5% verified cashback per order", "Early access to flash drops")),
            VipPlan("vip_6", 6, "VIP 6 (Diamond Pro)", 57900.0, 18.0, 10.0, 240, listOf("18% instant shopping discount", "10% verified cashback per order", "Zero-fee express delivery")),
            VipPlan("vip_7", 7, "VIP 7 (Royal Emerald)", 77900.0, 22.0, 11.0, 300, listOf("22% instant shopping discount", "11% verified cashback per order", "VIP concierge & festival bonuses")),
            VipPlan("vip_8", 8, "VIP 8 (Crown Sovereign)", 97900.0, 25.0, 12.5, 365, listOf("25% maximum shopping discount", "12.5% verified cashback per order", "Highest priority support & rewards"))
        )

        fun defaultProducts(): List<Product> = listOf(
            Product(name = "Emerald Pro Smart Watch", description = "AMOLED fitness smartwatch with 14-day battery, heart rate & SpO2 tracking, and water resistance.", category = "Electronics", originalPrice = 4999.0, discountedPrice = 2499.0, stock = 45, featured = true, rating = 4.8),
            Product(name = "PureBrew Espresso & Pod Maker", description = "Compact 19-bar stainless steel coffee brewer for rich cafe-style espresso at home.", category = "Home & Kitchen", originalPrice = 7999.0, discountedPrice = 4899.0, stock = 22, featured = true, rating = 4.7),
            Product(name = "Organic Kashmiri Saffron & Pantry Box", description = "Curated gourmet pantry hamper with Grade-A saffron, raw forest honey, and roasted almonds.", category = "Groceries", originalPrice = 1899.0, discountedPrice = 1199.0, stock = 80, featured = false, rating = 4.9),
            Product(name = "Aether ANC Wireless Earbuds", description = "Active noise cancelling earbuds with spatial audio, dual mics, and 40-hour charging case.", category = "Electronics", originalPrice = 3499.0, discountedPrice = 1799.0, stock = 60, featured = true, rating = 4.6),
            Product(name = "Botanical Vitamin C Glow Serum", description = "Dermatologist-tested 15% Vitamin C + Hyaluronic Acid daily radiance serum (50ml).", category = "Beauty", originalPrice = 1299.0, discountedPrice = 699.0, stock = 95, featured = false, rating = 4.7),
            Product(name = "Linen Blend Emerald Polo & Chino Set", description = "Breathable summer casual tailored set crafted from sustainable combed cotton-linen.", category = "Fashion", originalPrice = 2999.0, discountedPrice = 1699.0, stock = 38, featured = false, rating = 4.5),
            Product(name = "HEPA-13 Smart Air Purifier", description = "Whisper-quiet 360° room air purifier with real-time PM2.5 sensor and filter alert.", category = "Home & Kitchen", originalPrice = 11999.0, discountedPrice = 7499.0, stock = 16, featured = true, rating = 4.8),
            Product(name = "UltraSlim 20000mAh PD Power Bank", description = "65W fast-charging aluminum power bank compatible with phones, tablets, and laptops.", category = "Electronics", originalPrice = 2499.0, discountedPrice = 1399.0, stock = 70, featured = false, rating = 4.6)
        )
    }
}
