package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "global",
    val minTopUp: Double = 100.0,
    val maxTopUp: Double = 100000.0,
    val minWithdraw: Double = 106.0,
    val maxWithdraw: Double = 100000.0,
    val dailyCheckInReward: Double = 15.0,
    val referralL1Rate: Double = 10.0,
    val referralL2Rate: Double = 3.0,
    val referralL3Rate: Double = 1.0,
    val upiEnabled: Boolean = true,
    val qrEnabled: Boolean = true,
    val bankPayEnabled: Boolean = true,
    val gatewayPayEnabled: Boolean = true,
    val officialUpiId: String = "megakmart.pay@okaxis",
    val officialQrUrl: String = "",
    val telegramUrl: String = "https://t.me/megakmart_support",
    val supportEmail: String = "support@megakmart.example.com",
    val announcementBanner: String = "MEGA K-MART Rewards Festival: Earn instant VIP discounts and verified cashback on every eligible order!",
    val maintenanceMode: Boolean = false,
    val cashbackDisclosure: String = "Cashback and multi-level referral rewards apply strictly to genuine, verified product purchases and active VIP plans under MEGA K-MART terms.",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VipPlan(
    @DocumentId val id: String = "",
    val level: Long = 0L,
    val name: String = "VIP 0",
    val price: Double = 0.0,
    val discountPercent: Double = 0.0,
    val cashbackPercent: Double = 1.0,
    val validityDays: Long = 365L,
    val benefits: List<String> = emptyList(),
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "General",
    val originalPrice: Double = 0.0,
    val discountedPrice: Double = 0.0,
    val stock: Long = 0L,
    val imageUrl: String = "",
    val featured: Boolean = false,
    val active: Boolean = true,
    val rating: Double = 4.5,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Coupon(
    @DocumentId val id: String = "",
    val code: String = "",
    val discountPercent: Double = 0.0,
    val maxDiscount: Double = 0.0,
    val minOrderAmount: Double = 0.0,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Notice(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "ADMIN",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PersonalNotice(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "ORDER",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val referralCode: String = "",
    val referredByCode: String = "",
    val referredByUid: String = "",
    val walletBalance: Double = 0.0,
    val rewardsBalance: Double = 0.0,
    val cashbackBalance: Double = 0.0,
    val totalSpent: Double = 0.0,
    val vipLevel: Long = 0L,
    val vipExpiresAt: Timestamp? = null,
    val bankAccountNumber: String = "",
    val bankIfsc: String = "",
    val bankHolderName: String = "",
    val upiId: String = "",
    val txPasswordHash: String = "",
    val addresses: List<String> = emptyList(),
    val lastCheckInDate: String = "",
    val checkInStreak: Long = 0L,
    val lastSpinDate: String = "",
    val completedTaskIds: List<String> = emptyList(),
    val blocked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val referrerUid: String = "",
    val referredUid: String = "",
    val maskedName: String = "",
    val level: Long = 1L,
    val vipLevel: Long = 0L,
    val activeMember: Boolean = false,
    val totalCommissionEarned: Double = 0.0,
    val claimedCommission: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val type: String = "TOPUP",
    val amount: Double = 0.0,
    val channel: String = "",
    val referenceId: String = "",
    val status: String = "PENDING",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val amount: Double = 0.0,
    val method: String = "BANK",
    val destinationSummary: String = "",
    val status: String = "PENDING",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val itemsSummary: List<String> = emptyList(),
    val subtotal: Double = 0.0,
    val discountAmount: Double = 0.0,
    val couponCode: String = "",
    val cashbackEarned: Double = 0.0,
    val totalPaid: Double = 0.0,
    val deliveryAddress: String = "",
    val status: String = "PLACED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CartItem(
    val product: Product,
    val quantity: Int = 1
)

data class ShoppingTask(
    val id: String,
    val title: String,
    val subtitle: String,
    val rewardAmount: Double,
    val isEligible: (UserProfile) -> Boolean
)
