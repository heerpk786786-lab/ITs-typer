package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppConfig
import com.example.model.PlanType
import com.example.model.TyperSettings
import com.example.ui.theme.BorderDark
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun PlansScreen(
    appConfig: AppConfig,
    settings: TyperSettings,
    onBack: () -> Unit,
    onFreeTrial: () -> Unit,
    onBuyPlan: (PlanType, String) -> Unit,
    onOpenTypeBoard: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var pendingPlan by remember { mutableStateOf<PlanType?>(null) }
    var selectedPaymentMethod by remember { mutableStateOf("JazzCash") }
    var paymentSucceededPlan by remember { mutableStateOf<PlanType?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(DeepBlack, EmeraldDark.copy(alpha = 0.22f), DeepBlack)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("plans_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextWhite
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = "Choose Your Plan",
                        color = TextWhite,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = OutfitFontFamily
                    )
                    Text(
                        text = "Fast Typing For Yalla Ludo",
                        color = GoldAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (settings.hasValidAccess) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = EmeraldDark.copy(alpha = 0.45f),
                    border = BorderStroke(1.5.dp, EmeraldGlow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ACTIVE: ${settings.planEnum.label}",
                                color = EmeraldGlow,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Method: ${settings.paymentMethod}",
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        }
                        Button(
                            onClick = onOpenTypeBoard,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("plans_open_board_button")
                        ) {
                            Text("OPEN BOARD", color = TextWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Button(
                onClick = onFreeTrial,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SurfaceElevated,
                    contentColor = GoldAccent
                ),
                border = BorderStroke(1.5.dp, GoldAccent),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("free_trial_button")
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = GoldAccent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "FREE TRIAL - 1 Day Free",
                    color = GoldAccent,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            PlanCard(
                title = "WEEKLY PLAN",
                priceText = "Rs ${appConfig.weeklyPrice} / Week",
                durationText = "7 Days",
                badgeText = null,
                features = "Auto Words, Auto Numbers, Floating Logo",
                isGolden = false,
                onBuyClick = { pendingPlan = PlanType.WEEKLY },
                tag = "buy_weekly_button"
            )

            PlanCard(
                title = "MONTHLY PLAN",
                priceText = "Rs ${appConfig.monthlyPrice} / Month",
                durationText = "30 Days",
                badgeText = "MOST POPULAR",
                features = "Auto Words + Auto Names + Auto Alpha + Voice Typing + Count Option",
                isGolden = true,
                onBuyClick = { pendingPlan = PlanType.MONTHLY },
                tag = "buy_monthly_button"
            )

            PlanCard(
                title = "YEARLY PLAN",
                priceText = "Rs ${appConfig.yearlyPrice} / Year",
                durationText = "365 Days",
                badgeText = "BEST VALUE",
                features = "Sab kuch + Host Voice Mode + iPhone Drop + VIP Support",
                isGolden = false,
                onBuyClick = { pendingPlan = PlanType.YEARLY },
                tag = "buy_yearly_button"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AccountBalance,
                    contentDescription = null,
                    tint = GoldAccent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Payment: JazzCash / Easypaisa / Bank",
                    color = TextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    val planToBuy = pendingPlan
    if (planToBuy != null) {
        val price = when (planToBuy) {
            PlanType.WEEKLY -> appConfig.weeklyPrice
            PlanType.MONTHLY -> appConfig.monthlyPrice
            PlanType.YEARLY -> appConfig.yearlyPrice
            else -> 0L
        }
        AlertDialog(
            onDismissRequest = { pendingPlan = null },
            containerColor = SurfaceDark,
            titleContentColor = TextWhite,
            title = {
                Text(
                    text = "${planToBuy.label} — Rs $price",
                    fontWeight = FontWeight.Bold,
                    fontFamily = OutfitFontFamily
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Select Payment Method:",
                        color = TextMuted,
                        fontSize = 13.sp
                    )
                    listOf("JazzCash", "Easypaisa", "Bank").forEach { method ->
                        val selected = selectedPaymentMethod == method
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) EmeraldDark else SurfaceElevated,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) EmeraldGlow else BorderDark
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedPaymentMethod = method }
                                .testTag("payment_method_${method.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (method == "Bank") Icons.Default.AccountBalance else Icons.Default.PhoneAndroid,
                                        contentDescription = method,
                                        tint = if (selected) EmeraldGlow else GoldAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = method,
                                        color = TextWhite,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = EmeraldGlow,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onBuyPlan(planToBuy, selectedPaymentMethod)
                        pendingPlan = null
                        paymentSucceededPlan = planToBuy
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier.testTag("confirm_payment_button")
                ) {
                    Text("CONFIRM BUY", color = TextWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPlan = null }) {
                    Text("Cancel", color = TextMuted)
                }
            }
        )
    }

    val successPlan = paymentSucceededPlan
    if (successPlan != null) {
        AlertDialog(
            onDismissRequest = {
                paymentSucceededPlan = null
                onOpenTypeBoard()
            },
            containerColor = SurfaceDark,
            titleContentColor = EmeraldGlow,
            icon = {
                Icon(
                    imageVector = Icons.Default.Verified,
                    contentDescription = "Success",
                    tint = EmeraldGlow,
                    modifier = Modifier.size(44.dp)
                )
            },
            title = {
                Text(
                    text = "Payment Successful",
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = OutfitFontFamily,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = "${successPlan.label} (${successPlan.durationDays} Days) activated via $selectedPaymentMethod. Floating T Logo is ready!",
                    color = TextWhite,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        paymentSucceededPlan = null
                        onOpenTypeBoard()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_success_continue_button")
                ) {
                    Text("OPEN TYPE BOARD", color = TextWhite, fontWeight = FontWeight.ExtraBold)
                }
            }
        )
    }
}

@Composable
private fun PlanCard(
    title: String,
    priceText: String,
    durationText: String,
    badgeText: String?,
    features: String,
    isGolden: Boolean,
    onBuyClick: () -> Unit,
    tag: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceDark,
        border = BorderStroke(
            width = if (isGolden) 2.dp else 1.dp,
            color = if (isGolden) GoldAccent else BorderDark
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = if (isGolden) GoldAccent else TextWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = OutfitFontFamily
                )
                if (badgeText != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = if (isGolden) listOf(GoldAccent, GoldDeep) else listOf(EmeraldPrimary, EmeraldDark)
                                )
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = if (isGolden) Color.Black else TextWhite,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = badgeText,
                            color = if (isGolden) Color.Black else TextWhite,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = priceText,
                    color = EmeraldGlow,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = OutfitFontFamily
                )
                Text(
                    text = "• $durationText",
                    color = GoldAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }

            Text(
                text = features,
                color = TextMuted,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )

            Button(
                onClick = onBuyClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = TextWhite
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(tag)
            ) {
                Text(
                    text = "BUY NOW",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}
