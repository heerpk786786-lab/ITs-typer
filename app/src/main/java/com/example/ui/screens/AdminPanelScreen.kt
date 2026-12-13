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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.PlanType
import com.example.model.UserSubscription
import com.example.ui.TyperViewModel
import com.example.ui.theme.BorderDark
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.OffGrey
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun AdminPanelScreen(
    viewModel: TyperViewModel,
    onLogoutAdmin: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onLogoutAdmin() }

    val appConfig by viewModel.appConfig.collectAsStateWithLifecycle()
    val users by viewModel.allUsersForAdmin.collectAsStateWithLifecycle()

    var targetUserInput by remember { mutableStateOf("") }
    var freePlanChoice by remember { mutableStateOf(PlanType.MONTHLY) }
    var adminStatusMsg by remember { mutableStateOf<String?>(null) }

    var weeklyPriceInput by remember(appConfig.weeklyPrice) { mutableStateOf(appConfig.weeklyPrice.toString()) }
    var monthlyPriceInput by remember(appConfig.monthlyPrice) { mutableStateOf(appConfig.monthlyPrice.toString()) }
    var yearlyPriceInput by remember(appConfig.yearlyPrice) { mutableStateOf(appConfig.yearlyPrice.toString()) }
    var secretCodeInput by remember(appConfig.secretCode) { mutableStateOf(appConfig.secretCode) }
    var appNoticeInput by remember(appConfig.appNotice) { mutableStateOf(appConfig.appNotice) }

    LaunchedEffect(appConfig) {
        weeklyPriceInput = appConfig.weeklyPrice.toString()
        monthlyPriceInput = appConfig.monthlyPrice.toString()
        yearlyPriceInput = appConfig.yearlyPrice.toString()
        secretCodeInput = appConfig.secretCode
        appNoticeInput = appConfig.appNotice
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DeepBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + LOGOUT ADMIN
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AdminPanelSettings,
                        contentDescription = "Admin",
                        tint = GoldAccent,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ADMIN PANEL",
                        color = TextWhite,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = OutfitFontFamily
                    )
                }

                Button(
                    onClick = onLogoutAdmin,
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("admin_logout_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = TextWhite,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("LOGOUT ADMIN", color = TextWhite, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            }

            if (adminStatusMsg != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldDark.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, EmeraldGlow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = adminStatusMsg!!,
                        color = TextWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Summary Stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AdminStatCard(
                    label = "Total Users",
                    value = users.size.toString(),
                    accent = GoldAccent,
                    modifier = Modifier.weight(1f)
                )
                AdminStatCard(
                    label = "Active Plans",
                    value = users.count { it.planActive && !it.blocked }.toString(),
                    accent = EmeraldGlow,
                    modifier = Modifier.weight(1f)
                )
                AdminStatCard(
                    label = "Blocked",
                    value = users.count { it.blocked }.toString(),
                    accent = ErrorRed,
                    modifier = Modifier.weight(1f)
                )
            }

            // Give FREE Plan to Any User
            AdminSectionCard(title = "GIVE FREE PLAN TO USER") {
                OutlinedTextField(
                    value = targetUserInput,
                    onValueChange = { targetUserInput = it },
                    singleLine = true,
                    label = { Text("Enter User ID / Number") },
                    placeholder = { Text("e.g. ${viewModel.deviceUserId} or 03001234567") },
                    colors = adminTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_free_user_input")
                )

                Text(
                    text = "My ID: ${viewModel.deviceUserId} (tap to fill)",
                    color = GoldAccent,
                    fontSize = 11.sp,
                    modifier = Modifier.clickable { targetUserInput = viewModel.deviceUserId }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(PlanType.FREE_TRIAL, PlanType.WEEKLY, PlanType.MONTHLY, PlanType.YEARLY).forEach { plan ->
                        val selected = freePlanChoice == plan
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) EmeraldPrimary else SurfaceElevated)
                                .clickable { freePlanChoice = plan }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (plan) {
                                    PlanType.FREE_TRIAL -> "1 Day"
                                    PlanType.WEEKLY -> "Weekly"
                                    PlanType.MONTHLY -> "Monthly"
                                    PlanType.YEARLY -> "Yearly"
                                    else -> plan.label
                                },
                                color = TextWhite,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        viewModel.adminGrantFreePlan(targetUserInput, freePlanChoice) { _, msg ->
                            adminStatusMsg = msg
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_give_free_button")
                ) {
                    Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = TextWhite, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("GIVE FREE PLAN", color = TextWhite, fontWeight = FontWeight.Bold)
                }
            }

            // Edit Prices, Secret Code, and App Notice
            AdminSectionCard(title = "PRICES, SECRET CODE & APP NOTICE") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = weeklyPriceInput,
                        onValueChange = { weeklyPriceInput = it.filter(Char::isDigit) },
                        singleLine = true,
                        label = { Text("Weekly Rs") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = adminTextFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_weekly_price_input")
                    )
                    OutlinedTextField(
                        value = monthlyPriceInput,
                        onValueChange = { monthlyPriceInput = it.filter(Char::isDigit) },
                        singleLine = true,
                        label = { Text("Monthly Rs") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = adminTextFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_monthly_price_input")
                    )
                    OutlinedTextField(
                        value = yearlyPriceInput,
                        onValueChange = { yearlyPriceInput = it.filter(Char::isDigit) },
                        singleLine = true,
                        label = { Text("Yearly Rs") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = adminTextFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_yearly_price_input")
                    )
                }

                OutlinedTextField(
                    value = secretCodeInput,
                    onValueChange = { secretCodeInput = it },
                    singleLine = true,
                    label = { Text("Secret Code (Default: 1122)") },
                    colors = adminTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_secret_code_input")
                )

                OutlinedTextField(
                    value = appNoticeInput,
                    onValueChange = { appNoticeInput = it },
                    label = { Text("App Notice (Shown on Home Screen)") },
                    colors = adminTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_app_notice_input")
                )

                Button(
                    onClick = {
                        viewModel.adminSaveAppConfig(
                            weeklyPrice = weeklyPriceInput.toLongOrNull() ?: appConfig.weeklyPrice,
                            monthlyPrice = monthlyPriceInput.toLongOrNull() ?: appConfig.monthlyPrice,
                            yearlyPrice = yearlyPriceInput.toLongOrNull() ?: appConfig.yearlyPrice,
                            secretCode = secretCodeInput,
                            appNotice = appNoticeInput
                        ) { _, msg ->
                            adminStatusMsg = msg
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_save_config_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, tint = DeepBlack, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SAVE PRICES / CODE / NOTICE", color = DeepBlack, fontWeight = FontWeight.ExtraBold)
                }
            }

            // Users & Plans List
            AdminSectionCard(title = "USERS & PLANS LIST (${users.size})") {
                if (users.isEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.People, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("No users synced yet.", color = TextMuted, fontSize = 12.sp)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        users.forEach { user ->
                            AdminUserRow(
                                user = user,
                                onTogglePlan = {
                                    viewModel.adminSetUserStatus(
                                        targetUserId = user.userId,
                                        planActive = !user.planActive,
                                        blocked = user.blocked
                                    )
                                },
                                onToggleBlock = {
                                    viewModel.adminSetUserStatus(
                                        targetUserId = user.userId,
                                        planActive = user.planActive,
                                        blocked = !user.blocked
                                    )
                                },
                                onQuickFreeMonthly = {
                                    viewModel.adminGrantFreePlan(user.userId, PlanType.MONTHLY) { _, msg ->
                                        adminStatusMsg = msg
                                    }
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun AdminStatCard(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceDark,
        border = BorderStroke(1.dp, BorderDark),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, color = accent, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, fontFamily = OutfitFontFamily)
            Text(text = label, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun AdminSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceDark,
        border = BorderStroke(1.dp, BorderDark),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                color = GoldAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            content()
        }
    }
}

@Composable
private fun AdminUserRow(
    user: UserSubscription,
    onTogglePlan: () -> Unit,
    onToggleBlock: () -> Unit,
    onQuickFreeMonthly: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, if (user.blocked) ErrorRed.copy(alpha = 0.5f) else BorderDark),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${user.displayName} (${user.phoneOrId})",
                        color = TextWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "ID: ${user.userId} • ${user.paymentMethod}",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            when {
                                user.blocked -> ErrorRed.copy(alpha = 0.2f)
                                user.planActive -> EmeraldDark
                                else -> OffGrey
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = when {
                            user.blocked -> "BLOCKED"
                            user.planActive -> user.planEnum.label
                            else -> "${user.planEnum.label} (OFF)"
                        },
                        color = if (user.blocked) ErrorRed else TextWhite,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onTogglePlan,
                    border = BorderStroke(1.dp, if (user.planActive) GoldAccent else EmeraldGlow),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (user.planActive) "Plan OFF" else "Plan ON",
                        color = TextWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onToggleBlock,
                    border = BorderStroke(1.dp, ErrorRed),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Block, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (user.blocked) "Unblock" else "Block",
                        color = ErrorRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = onQuickFreeMonthly,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Free 30d", color = TextWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun adminTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = GoldAccent,
    unfocusedBorderColor = BorderDark,
    focusedTextColor = TextWhite,
    unfocusedTextColor = TextWhite,
    focusedLabelColor = GoldAccent,
    unfocusedLabelColor = TextMuted,
    focusedContainerColor = SurfaceElevated,
    unfocusedContainerColor = SurfaceElevated
)
