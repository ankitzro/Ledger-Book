package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

/**
 * Comprehensive Claymorphism UI Library for Smart Ledger App.
 * Provides soft 3D clay surfaces, raised cards, tactile buttons,
 * recessed input fields, chips, badges, and icon buttons.
 */

@Composable
fun ClayCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    elevation: Dp = 4.dp,
    padding: PaddingValues = PaddingValues(10.dp),
    onClick: (() -> Unit)? = null,
    isRecessed: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val dark = isSystemInDarkTheme()

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val animatedScale by animateFloatAsState(targetValue = if (isPressed && onClick != null) 0.98f else 1f, label = "cardScale")

    val topHighlight = if (dark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.90f)
    val bottomShadow = if (dark) Color.Black.copy(alpha = 0.40f) else Color(0xFFCBD5E1).copy(alpha = 0.70f)

    val bgBrush = if (isRecessed) {
        Brush.verticalGradient(
            colors = listOf(
                if (dark) Color(0xFF0F172A) else Color(0xFFE2E8F0),
                if (dark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                containerColor,
                if (dark) containerColor.copy(alpha = 0.9f) else Color(0xFFF1F5F9)
            )
        )
    }

    val borderBrush = if (isRecessed) {
        Brush.linearGradient(colors = listOf(bottomShadow, topHighlight))
    } else {
        Brush.linearGradient(colors = listOf(topHighlight, bottomShadow))
    }

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .scale(animatedScale)
            .shadow(
                elevation = if (isRecessed) 1.dp else if (isPressed) elevation / 2 else elevation,
                shape = shape,
                spotColor = if (dark) Color.Black else Color(0xFF64748B),
                ambientColor = if (dark) Color.Black else Color(0xFF94A3B8)
            )
            .clip(shape)
            .background(bgBrush)
            .border(
                width = if (isRecessed) 1.dp else 1.2.dp,
                brush = borderBrush,
                shape = shape
            )
            .then(clickableModifier)
    ) {
        Column(
            modifier = Modifier.padding(padding),
            content = content
        )
    }
}

@Composable
fun ClayButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = Color.White,
    elevation: Dp = 4.dp,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit
) {
    val dark = isSystemInDarkTheme()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(targetValue = if (isPressed && enabled) 0.95f else 1f, label = "btnScale")
    val currentElevation = if (isPressed) elevation / 3 else elevation

    val topHighlight = Color.White.copy(alpha = if (dark) 0.25f else 0.40f)
    val bottomShadow = Color.Black.copy(alpha = if (dark) 0.45f else 0.25f)

    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            containerColor,
            containerColor.copy(alpha = 0.85f)
        )
    )

    Box(
        modifier = modifier
            .scale(scale)
            .shadow(
                elevation = if (enabled) currentElevation else 1.dp,
                shape = shape,
                spotColor = containerColor.copy(alpha = 0.5f),
                ambientColor = containerColor.copy(alpha = 0.3f)
            )
            .clip(shape)
            .background(if (enabled) bgBrush else SolidColor(containerColor.copy(alpha = 0.5f)))
            .border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(listOf(topHighlight, bottomShadow)),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
fun ClayChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    selectedColor: Color = MaterialTheme.colorScheme.primary,
    unselectedColor: Color = MaterialTheme.colorScheme.surface
) {
    val dark = isSystemInDarkTheme()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (isPressed) 0.94f else 1f, label = "chipScale")

    val shape = RoundedCornerShape(14.dp)
    val bg = if (selected) selectedColor else unselectedColor
    val textColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface

    val topHighlight = if (selected) Color.White.copy(alpha = 0.35f) else if (dark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.80f)
    val bottomShadow = if (selected) Color.Black.copy(alpha = 0.25f) else if (dark) Color.Black.copy(alpha = 0.35f) else Color(0xFFCBD5E1)

    Box(
        modifier = modifier
            .scale(scale)
            .shadow(
                elevation = if (selected) 4.dp else 2.dp,
                shape = shape,
                spotColor = if (selected) selectedColor.copy(alpha = 0.4f) else Color.Black.copy(alpha = 0.1f)
            )
            .clip(shape)
            .background(bg)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(topHighlight, bottomShadow)),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                color = textColor,
                fontSize = AppTypography.metaSize,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
