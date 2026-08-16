package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AppTypography
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.PrimaryBlue

@Composable
fun StyledDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 4.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        offset = offset,
        modifier = modifier
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(10.dp),
                ambientColor = Color(0x330F172A),
                spotColor = Color(0x331E293B)
            )
            .background(
                color = Color.White,
                shape = RoundedCornerShape(10.dp)
            )
            .border(
                width = 1.dp,
                color = Color(0xFFCBD5E1),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(vertical = 2.dp),
        shape = RoundedCornerShape(10.dp),
        containerColor = Color.White
    ) {
        content()
    }
}

@Composable
fun StyledMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    customIcon: (@Composable () -> Unit)? = null,
    iconTint: Color = PrimaryBlue,
    iconBgColor: Color = iconTint.copy(alpha = 0.12f),
    textColor: Color = Color(0xFF0F172A),
    isDestructive: Boolean = false
) {
    val actualIconTint = if (isDestructive) ExpenseRed else iconTint
    val actualIconBg = if (isDestructive) Color(0xFFFEF2F2) else iconBgColor
    val actualTextColor = if (isDestructive) ExpenseRed else textColor

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp)),
        color = Color.White
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (customIcon != null) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(actualIconBg)
                        .border(0.8.dp, Color(0xFFE2E8F0), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    customIcon()
                }
            } else if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(actualIconBg)
                        .border(0.8.dp, Color(0xFFE2E8F0), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = actualIconTint,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Text(
                text = text,
                fontSize = AppTypography.cardSize,
                fontWeight = FontWeight.SemiBold,
                color = actualTextColor
            )
        }
    }
}

@Composable
fun StyledMenuDivider() {
    HorizontalDivider(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        thickness = 0.8.dp,
        color = Color(0xFFE2E8F0)
    )
}

