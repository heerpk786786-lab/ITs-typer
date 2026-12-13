package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.TextWhite

/**
 * Floating "T" Logo: 50x50 green circle, white "T" centered, golden border, subtle shadow.
 * Supports 50% transparency (alpha = 0.50f) when floating over Yalla Ludo.
 */
@Composable
fun FloatingTLogo(
    size: Dp = 50.dp,
    fontSize: TextUnit = 26.sp,
    borderWidth: Dp = 2.5.dp,
    logoAlpha: Float = 0.5f,
    isBoardOpen: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .alpha(if (isBoardOpen) 0.92f else logoAlpha)
            .shadow(elevation = 8.dp, shape = CircleShape, ambientColor = Color.Black, spotColor = EmeraldPrimary)
            .clip(CircleShape)
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(EmeraldPrimary, EmeraldDark)
                )
            )
            .border(
                width = borderWidth,
                brush = Brush.linearGradient(colors = listOf(GoldAccent, GoldDeep, GoldAccent)),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "T",
            color = TextWhite,
            fontSize = fontSize,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = OutfitFontFamily
        )
    }
}
