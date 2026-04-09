package com.example.clock.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun AmbientDashboard(
    isDarkTheme: Boolean,
    progress: Float,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1D1D1D)
    val gradC1 by animateColorAsState(
        if (isDarkTheme) Color(0xFF00F0FF) else Color(0xFF1A47FF),
        tween(800),
        label = "g1"
    )
    val gradC2 by animateColorAsState(
        if (isDarkTheme) Color(0xFF7000FF) else Color(0xFF8A2BE2),
        tween(800),
        label = "g2"
    )
    val dateGradient = Brush.linearGradient(listOf(gradC1, gradC2))

    val today = LocalDate.now()
    val formatterMonth = DateTimeFormatter.ofPattern("MMMM")

    Box(
        modifier = modifier
            .graphicsLayer {
                translationX = -50f * (1f - progress)
                alpha = progress
            }
            .padding(start = 32.dp, top = 100.dp, bottom = 48.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            Text(
                text = today.dayOfMonth.toString(),
                style = TextStyle(
                    fontSize = 110.sp,
                    fontWeight = FontWeight.W900,
                    brush = dateGradient,
                    letterSpacing = (-4).sp
                ),
                modifier = Modifier.offset(x = (-4).dp)
            )
            Text(
                text = today.format(formatterMonth).uppercase(),
                style = TextStyle(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 8.sp,
                    color = textColor
                ),
                modifier = Modifier.offset(y = (-20).dp)
            )

            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .height(2.dp)
                    .background(textColor.copy(alpha = 0.1f))
            )
            Spacer(modifier = Modifier.height(24.dp))

            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.LightMode,
                        contentDescription = "Sunrise",
                        tint = gradC1,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        "06:42",
                        style = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor
                        )
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.NightsStay,
                        contentDescription = "Sunset",
                        tint = gradC2,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        "19:50",
                        style = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = textColor.copy(alpha = 0.5f)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(48.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = "Location",
                    tint = textColor.copy(alpha = 0.3f),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "CHALCIS, GR",
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = textColor.copy(alpha = 0.3f)
                    )
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            val buttonBgColor by animateColorAsState(
                targetValue = if (isDarkTheme) Color(0xFF2C2C2E) else Color.White,
                tween(500),
                label = "btnBg"
            )
            val iconColor by animateColorAsState(
                targetValue = if (isDarkTheme) Color(0xFFFFB703) else Color(
                    0xFF1D1D1D
                ), tween(500), label = "iconColor"
            )
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(buttonBgColor)
                    .clickable { onAddClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add Event",
                    tint = iconColor,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Ambient Dashboard - Dark")
@Composable
fun PreviewAmbientDashboardDark() {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0F0F11))) {
        AmbientDashboard(isDarkTheme = true, progress = 1f, onAddClick = {})
    }
}

@Preview(showBackground = true, name = "Ambient Dashboard - Light")
@Composable
fun PreviewAmbientDashboardLight() {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFFF4EFE6))) {
        AmbientDashboard(isDarkTheme = false, progress = 1f, onAddClick = {})
    }
}

@Preview(showBackground = true, name = "Ambient Dashboard - Transition")
@Composable
fun PreviewAmbientDashboardTransition() {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0F0F11))) {
        AmbientDashboard(isDarkTheme = true, progress = 0.5f, onAddClick = {})
    }
}
