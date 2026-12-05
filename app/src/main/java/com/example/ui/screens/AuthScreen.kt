package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CardMembership
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.PendingSignupStore
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.data.model.UserProfile
import com.example.ui.components.MegaKMartLogoBadge
import com.example.ui.theme.MegaError
import com.example.ui.theme.MegaErrorSoft
import com.example.ui.theme.MegaGreenDark
import com.example.ui.theme.MegaGreenPrimary
import com.example.ui.theme.MegaGreenSoft
import com.example.ui.theme.MegaTextSecondary

@Composable
fun AuthScreen(onAuthSuccess: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var phoneInput by remember { mutableStateOf("") }
    var referralInput by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(MegaGreenDark, MegaGreenPrimary, Color(0xFFF3F6F4))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            MegaKMartLogoBadge(lightOnDark = true)
            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = Color.White,
                shadowElevation = 10.dp
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_mega_banner),
                        contentDescription = "MEGA K-MART Rewards Showcase",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                            .clip(RoundedCornerShape(18.dp)),
                        contentScale = ContentScale.Crop
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Mobile Number Sign Up",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Register with your mobile number and verify securely with your device Google account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MegaTextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { raw ->
                            phoneInput = raw.filter { it.isDigit() || it == '+' }.take(15)
                            errorMessage = null
                        },
                        label = { Text("Mobile Number") },
                        placeholder = { Text("Enter 10-digit mobile number") },
                        leadingIcon = { Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = MegaGreenPrimary) },
                        prefix = { Text("+91 ", fontWeight = FontWeight.SemiBold) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("auth_phone_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = referralInput,
                        onValueChange = { referralInput = it.uppercase().take(24) },
                        label = { Text("Invite / Referral Code (Optional)") },
                        placeholder = { Text("e.g. MK123456") },
                        leadingIcon = { Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = MegaGreenPrimary) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("auth_referral_input")
                    )

                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = MegaErrorSoft,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage!!,
                                color = MegaError,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            val digits = phoneInput.filter { it.isDigit() }
                            if (digits.length !in 10..15) {
                                errorMessage = "Please enter a valid 10-digit mobile number to sign up."
                                return@Button
                            }
                            PendingSignupStore.pendingPhone = if (phoneInput.trim().startsWith("+")) {
                                phoneInput.trim()
                            } else {
                                "+91 $digits"
                            }
                            PendingSignupStore.pendingReferralCode = referralInput.trim()
                            errorMessage = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                    errorMessage = "Google verification was cancelled. Please select a Google account on this device to continue."
                                }
                            )
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Verifying...", fontWeight = FontWeight.SemiBold)
                        } else {
                            Text(
                                text = "Continue & Verify Sign Up",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    AuthFeatureRow(
                        icon = Icons.Filled.AccountBalanceWallet,
                        title = "Protected Shopping Wallet",
                        subtitle = "Top up via UPI, Official QR, or Gateway with audit history"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    AuthFeatureRow(
                        icon = Icons.Filled.CardMembership,
                        title = "VIP 0 to VIP 8 Membership",
                        subtitle = "Up to 25% shopping discounts & verified cashback"
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    AuthFeatureRow(
                        icon = Icons.Filled.VerifiedUser,
                        title = "Existing User / Admin?",
                        subtitle = "Enter your mobile number and select your registered Google account"
                    )
                }
            }
        }
    }
}

@Composable
fun MobileNumberOnboardingScreen(
    profile: UserProfile,
    onSubmitPhone: (phone: String, referralCode: String) -> Unit,
    onLogout: () -> Unit
) {
    var phone by remember { mutableStateOf("") }
    var referral by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MegaGreenDark, MegaGreenPrimary, Color(0xFFF3F6F4))))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 8.dp
        ) {
            Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(MegaGreenSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = MegaGreenPrimary)
                    }
                    Column {
                        Text("Complete Phone Sign Up", style = MaterialTheme.typography.titleLarge)
                        Text("Welcome, ${profile.displayName.ifBlank { "Member" }}", style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                    }
                }

                Text(
                    "Enter your mobile number to activate your MEGA K-MART wallet, orders, and rewards account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MegaTextSecondary
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        phone = it.filter { c -> c.isDigit() || c == '+' }.take(15)
                        localError = null
                    },
                    label = { Text("Mobile Number") },
                    placeholder = { Text("10-digit mobile number") },
                    prefix = { Text("+91 ", fontWeight = FontWeight.SemiBold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("onboarding_phone_input")
                )

                if (profile.referredByCode.isBlank()) {
                    OutlinedTextField(
                        value = referral,
                        onValueChange = { referral = it.uppercase().take(24) },
                        label = { Text("Referral Code (Optional)") },
                        placeholder = { Text("e.g. MK123456") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!localError.isNullOrBlank()) {
                    Text(localError!!, color = MegaError, style = MaterialTheme.typography.bodySmall)
                }

                Button(
                    onClick = {
                        val digits = phone.filter { it.isDigit() }
                        if (digits.length !in 10..15) {
                            localError = "Enter a valid 10–15 digit mobile number."
                        } else {
                            onSubmitPhone(phone, referral)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("complete_phone_signup_button")
                ) {
                    Text("Complete Sign Up", color = Color.White)
                }

                OutlinedButton(
                    onClick = onLogout,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Switch Account")
                }
            }
        }
    }
}

@Composable
private fun AuthFeatureRow(icon: ImageVector, title: String, subtitle: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MegaGreenSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = MegaGreenPrimary, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MegaTextSecondary)
        }
    }
}
