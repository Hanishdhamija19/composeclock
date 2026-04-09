/*
 * Copyright 2026 Kyriakos Georgiopoulos
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.example.clock.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.clock.EventType
import com.example.clock.ScheduleEvent
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.*
import kotlin.math.*
import java.time.format.TextStyle as TimeTextStyle

private const val DEG_TO_RAD = (PI / 180f).toFloat()

@Composable
fun ClockBackground(
    isDarkTheme: Boolean,
    lightRadius: Float,
    darkBgColor: Color,
    lightBgColor: Color
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(color = darkBgColor)
        val maxR = hypot(size.width, size.height)
        val btnCenterX = size.width - (24.dp.toPx() + 24.dp.toPx())
        val btnCenterY = 48.dp.toPx() + 24.dp.toPx()
        drawCircle(
            color = lightBgColor,
            radius = maxR * lightRadius,
            center = Offset(btnCenterX, btnCenterY)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClockZonesBackground(
    pagerState: PagerState,
    detailsProgress: Float,
    pullAnimValue: Float,
    isDarkTheme: Boolean,
    displayedSchedule: List<ScheduleEvent>,
    baseTrackColor: Color,
    trackTextColor: Color,
    focusGradientColors: List<Color>,
    collabGradientColors: List<Color>,
    restGradientColors: List<Color>,
    textMeasurer: TextMeasurer,
    apply3DTransform: GraphicsLayerScope.() -> Unit
) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = 1f - detailsProgress
                apply3DTransform()
            }
    ) {
        val canvasWidth = size.width
        val canvasHeight = size.height
        val scrollPosition =
            (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
        val baseClockCenterX = (canvasWidth - 60f) - (((canvasWidth - 60f) - 60f) * scrollPosition)

        val clockYOffset = 4.dp.toPx()
        val baseRestingY = (canvasHeight / 2f) - clockYOffset

        val currentNormalX = baseClockCenterX + ((canvasWidth * 0.725f - baseClockCenterX) * detailsProgress)
        val currentNormalY = baseRestingY + ((140.dp.toPx() - baseRestingY) * detailsProgress)

        val clockCenterX = currentNormalX + ((canvasWidth / 2f) - currentNormalX) * pullAnimValue
        val clockCenterY = currentNormalY + (baseRestingY - currentNormalY) * pullAnimValue
        val clockCenter = Offset(clockCenterX, clockCenterY)

        val baseScale = 1f - (0.55f * detailsProgress)
        val scale = baseScale * (1f - (0.4f * pullAnimValue))

        val mainRadius = (canvasWidth * 0.54f) * scale
        val zoneThickness = 90f * scale
        val zoneSpacing = 6f * scale
        val zoneNames = listOf("FOCUS", "COLLABORATION", "REST")
        val trackAlphas = if (isDarkTheme) listOf(0.12f, 0.08f, 0.04f) else listOf(0.09f, 0.06f, 0.03f)

        val startOffset = mainRadius + (35f * scale)
        val r1 = startOffset + (zoneThickness / 2f)
        val r2 = r1 + zoneThickness + zoneSpacing
        val r3 = r2 + zoneThickness + zoneSpacing
        val baseZoneRadii = listOf(r1, r2, r3)
        val textCenterAngle = 255f + (scrollPosition * 30f)

        val eventTextStyle = TextStyle(
            fontSize = (9 * scale).sp,
            letterSpacing = 0.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        val zoneTextStyle = TextStyle(
            fontSize = (11 * scale).sp,
            letterSpacing = 0.5.sp,
            fontWeight = FontWeight.Bold,
            color = trackTextColor
        )

        baseZoneRadii.forEachIndexed { index, r ->
            drawCircle(
                color = baseTrackColor.copy(alpha = trackAlphas[index]),
                radius = r,
                center = clockCenter,
                style = Stroke(width = zoneThickness, cap = StrokeCap.Round)
            )

            val trackEventType = when (index) {
                0 -> EventType.FOCUS
                1 -> EventType.COLLABORATION
                else -> EventType.REST
            }

            displayedSchedule.filter { it.type == trackEventType }.forEach { event ->
                val startAngle = ((event.startDecimal % 12f) * 30f) - 90f
                val sweepAngle = (event.endDecimal - event.startDecimal) * 30f
                val startRad = startAngle * DEG_TO_RAD
                val endRad = (startAngle + sweepAngle) * DEG_TO_RAD

                val startXPos = clockCenterX + r * cos(startRad)
                val startYPos = clockCenterY + r * sin(startRad)
                val endXPos = clockCenterX + r * cos(endRad)
                val endYPos = clockCenterY + r * sin(endRad)

                val eventBrush = when (index) {
                    0 -> Brush.linearGradient(focusGradientColors, Offset(startXPos, startYPos), Offset(endXPos, endYPos))
                    1 -> Brush.linearGradient(collabGradientColors, Offset(startXPos, startYPos), Offset(endXPos, endYPos))
                    else -> Brush.linearGradient(restGradientColors, Offset(startXPos, startYPos), Offset(endXPos, endYPos))
                }

                drawArc(
                    brush = eventBrush,
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = Offset(clockCenterX - r, clockCenterY - r),
                    size = Size(r * 2, r * 2),
                    style = Stroke(width = zoneThickness - (12f * scale), cap = StrokeCap.Round)
                )

                val eventText = event.name.uppercase()
                val charSpacingDegreesEvent = 1.6f
                val totalTextSweepAngle = (eventText.length - 1) * charSpacingDegreesEvent
                val midAngle = startAngle + (sweepAngle / 2f)
                val textStartAngle = midAngle - (totalTextSweepAngle / 2f)

                eventText.forEachIndexed { charIndex, char ->
                    val charAngle = textStartAngle + (charIndex * charSpacingDegreesEvent)
                    rotate(degrees = charAngle + 90f, pivot = clockCenter) {
                        val charLayoutResult = textMeasurer.measure(text = char.toString(), style = eventTextStyle)
                        drawText(
                            textLayoutResult = charLayoutResult,
                            topLeft = Offset(
                                clockCenterX - (charLayoutResult.size.width / 2f),
                                clockCenterY - r - (charLayoutResult.size.height / 2f)
                            )
                        )
                    }
                }
            }

            if (index == 1) {
                val innerR2 = r - (zoneThickness / 2f)
                for (tick in 0 until 48) {
                    val tickAngle = ((tick * 360f / 48f) - 90f) * DEG_TO_RAD
                    val isHalf = tick % 4 == 2
                    val tickLength = (if (tick % 4 == 0) 12f else if (isHalf) 16f else 8f) * scale
                    val tickWeight = (if (isHalf) 2.5f else 1.5f) * scale
                    val tickAlpha = if (isHalf) 0.8f else 0.3f
                    drawLine(
                        color = trackTextColor.copy(alpha = tickAlpha),
                        start = Offset(clockCenterX + innerR2 * cos(tickAngle), clockCenterY + innerR2 * sin(tickAngle)),
                        end = Offset(clockCenterX + (innerR2 + tickLength) * cos(tickAngle), clockCenterY + (innerR2 + tickLength) * sin(tickAngle)),
                        strokeWidth = tickWeight,
                        cap = StrokeCap.Round
                    )
                }
            }

            val text = zoneNames[index]
            val charSpacingDegrees = 2.2f
            val totalSweepAngle = (text.length - 1) * charSpacingDegrees
            val startAngle = textCenterAngle - (totalSweepAngle / 2f)

            text.forEachIndexed { charIndex, char ->
                val charAngle = startAngle + (charIndex * charSpacingDegrees)
                rotate(degrees = charAngle + 90f, pivot = clockCenter) {
                    val charLayoutResult = textMeasurer.measure(text = char.toString(), style = zoneTextStyle)
                    drawText(
                        textLayoutResult = charLayoutResult,
                        topLeft = Offset(
                            clockCenterX - (charLayoutResult.size.width / 2f),
                            clockCenterY - r - (charLayoutResult.size.height / 2f)
                        )
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MainClockFace(
    pagerState: PagerState,
    detailsProgress: Float,
    pullAnimValue: Float,
    highlightAlpha: Float,
    selectedEvent: ScheduleEvent?,
    animatedStartAngle: Float,
    animatedSweepAngle: Float,
    currentTime: LocalTime,
    indicatorVisibility: Float,
    isDarkTheme: Boolean,
    clockGradientColors: List<Color>,
    textBrushColors: List<Color>,
    trackTextColor: Color,
    focusGradientColors: List<Color>,
    collabGradientColors: List<Color>,
    restGradientColors: List<Color>,
    indicatorColor: Color,
    textMeasurer: TextMeasurer,
    apply3DTransform: GraphicsLayerScope.() -> Unit
) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { apply3DTransform() }
    ) {
        val canvasWidth = size.width
        val canvasHeight = size.height
        val scrollPosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
        val baseClockCenterX = (canvasWidth - 60f) - (((canvasWidth - 60f) - 60f) * scrollPosition)
        val clockYOffset = 4.dp.toPx()
        val baseRestingY = (canvasHeight / 2f) - clockYOffset
        val currentNormalX = baseClockCenterX + ((canvasWidth * 0.725f - baseClockCenterX) * detailsProgress)
        val currentNormalY = baseRestingY + ((140.dp.toPx() - baseRestingY) * detailsProgress)

        val clockCenterX = currentNormalX + ((canvasWidth / 2f) - currentNormalX) * pullAnimValue
        val clockCenterY = currentNormalY + (baseRestingY - currentNormalY) * pullAnimValue
        val clockCenter = Offset(clockCenterX, clockCenterY)

        val baseScale = 1f - (0.55f * detailsProgress)
        val scale = baseScale * (1f - (0.4f * pullAnimValue))

        val mainRadius = (canvasWidth * 0.54f) * scale
        val textRadius = mainRadius * 0.82f
        val globalDimAlpha = 1f - (0.7f * highlightAlpha)

        val clockBrush = Brush.sweepGradient(clockGradientColors, clockCenter)
        val textBrush = Brush.linearGradient(textBrushColors)

        drawCircle(
            brush = clockBrush,
            radius = mainRadius,
            center = clockCenter,
            style = Stroke(width = 3f * scale),
            alpha = 0.8f * globalDimAlpha
        )

        val zoneThickness = 90f * scale
        val zoneSpacing = 6f * scale
        val startOffset = mainRadius + (35f * scale)
        val outermostRadius = startOffset + (zoneThickness / 2f) + (zoneThickness * 2) + (zoneSpacing * 2) + (zoneThickness / 2f)

        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f * scale, 12f * scale), 0f)
        val hourTextStyle = TextStyle(
            fontSize = (26 * scale).sp,
            fontWeight = FontWeight.Bold,
            brush = textBrush
        )

        for (tick in 0 until 48) {
            val angleDegree = (tick * 7.5f) - 90f
            val angleRad = angleDegree * DEG_TO_RAD
            val isHourMark = tick % 4 == 0
            val isHalfHour = tick % 4 == 2

            val tickLength = (if (isHourMark) 25f else if (isHalfHour) 16f else 8f) * scale
            val tickWeight = (if (isHourMark) 4f else if (isHalfHour) 3f else 2f) * scale
            val tickAlpha = if (isHourMark) 1f else if (isDarkTheme) (if (isHalfHour) 0.6f else 0.3f) else (if (isHalfHour) 0.8f else 0.5f)
            val startRadius = mainRadius - tickLength

            drawLine(
                brush = clockBrush,
                start = Offset(clockCenterX + startRadius * cos(angleRad), clockCenterY + startRadius * sin(angleRad)),
                end = Offset(clockCenterX + mainRadius * cos(angleRad), clockCenterY + mainRadius * sin(angleRad)),
                strokeWidth = tickWeight,
                cap = StrokeCap.Round,
                alpha = tickAlpha * globalDimAlpha
            )

            if (isHourMark) {
                val dashAlpha = 0.15f * (1f - detailsProgress)
                if (dashAlpha > 0f) {
                    drawLine(
                        color = trackTextColor.copy(alpha = dashAlpha.coerceIn(0f, 1f)),
                        start = Offset(clockCenterX + mainRadius * cos(angleRad), clockCenterY + mainRadius * sin(angleRad)),
                        end = Offset(clockCenterX + outermostRadius * cos(angleRad), clockCenterY + outermostRadius * sin(angleRad)),
                        strokeWidth = 2f * scale,
                        pathEffect = dashEffect
                    )
                }

                val hour = if (tick == 0) 12 else tick / 4
                val textLayoutResult = textMeasurer.measure(text = hour.toString(), style = hourTextStyle)
                drawText(
                    textLayoutResult = textLayoutResult,
                    topLeft = Offset(
                        clockCenterX + textRadius * cos(angleRad) - (textLayoutResult.size.width / 2),
                        clockCenterY + textRadius * sin(angleRad) - (textLayoutResult.size.height / 2)
                    ),
                    alpha = globalDimAlpha
                )
            }
        }

        if (highlightAlpha > 0.01f) {
            val baseGradientColors = when (selectedEvent?.type) {
                EventType.FOCUS -> focusGradientColors
                EventType.COLLABORATION -> collabGradientColors
                EventType.REST -> restGradientColors
                null -> listOf(Color.Transparent, Color.Transparent)
            }
            val fadeGradientColors = baseGradientColors.map { it.copy(alpha = (highlightAlpha * it.alpha).coerceIn(0f, 1f)) }
            val startRad = animatedStartAngle * DEG_TO_RAD
            val endRad = (animatedStartAngle + animatedSweepAngle) * DEG_TO_RAD
            val animatedArcBrush = Brush.linearGradient(
                colors = fadeGradientColors,
                start = Offset(clockCenterX + mainRadius * cos(startRad), clockCenterY + mainRadius * sin(startRad)),
                end = Offset(clockCenterX + mainRadius * cos(endRad), clockCenterY + mainRadius * sin(endRad))
            )
            drawArc(
                brush = animatedArcBrush,
                startAngle = animatedStartAngle,
                sweepAngle = animatedSweepAngle,
                useCenter = false,
                topLeft = Offset(clockCenterX - mainRadius, clockCenterY - mainRadius),
                size = Size(mainRadius * 2, mainRadius * 2),
                style = Stroke(width = 40f * scale, cap = StrokeCap.Round)
            )
        }

        val exactHour = (currentTime.hour % 12) + (currentTime.minute / 60f) + (currentTime.second / 3600f)
        val timeAngleRad = ((exactHour * 30f) - 90f) * DEG_TO_RAD

        drawCircle(color = indicatorColor, radius = 14f * scale, center = clockCenter, alpha = (0.5f + (0.5f * globalDimAlpha)) * indicatorVisibility)
        drawLine(
            color = indicatorColor,
            start = clockCenter,
            end = Offset(clockCenterX + (mainRadius + (10f * scale)) * cos(timeAngleRad), clockCenterY + (mainRadius + (10f * scale)) * sin(timeAngleRad)),
            strokeWidth = 5f * scale,
            cap = StrokeCap.Round,
            alpha = (0.5f + (0.5f * globalDimAlpha)) * indicatorVisibility
        )

        val timeString = currentTime.format(DateTimeFormatter.ofPattern("HH:mm"))
        val timeTextResult = textMeasurer.measure(
            text = timeString,
            style = TextStyle(fontSize = (16 * scale).sp, fontWeight = FontWeight.Bold, color = indicatorColor)
        )
        drawText(
            textLayoutResult = timeTextResult,
            topLeft = Offset(
                clockCenterX + (mainRadius + (60f * scale)) * cos(timeAngleRad) - (timeTextResult.size.width / 2),
                clockCenterY + (mainRadius + (60f * scale)) * sin(timeAngleRad) - (timeTextResult.size.height / 2)
            ),
            alpha = (0.5f + (0.5f * globalDimAlpha)) * indicatorVisibility
        )
    }
}

@Composable
fun ScheduleDetailsPanel(
    schedule: List<ScheduleEvent>,
    isDarkTheme: Boolean,
    progress: Float,
    selectedEvent: ScheduleEvent?,
    onEventClick: (ScheduleEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1D1D1D)
    val panelBg = if (isDarkTheme) Color(0xFF16161A).copy(alpha = 0.95f) else Color.White.copy(alpha = 0.95f)
    Box(
        modifier = modifier
            .graphicsLayer { translationX = size.width * (1f - progress); alpha = progress }
            .clip(RoundedCornerShape(topStart = 48.dp, bottomStart = 48.dp))
            .background(panelBg)
            .padding(start = 32.dp, end = 32.dp, top = 64.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(modifier = Modifier.height(240.dp))
            Text(
                text = "TODAY'S FLOW",
                style = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.W900, letterSpacing = 1.5.sp, color = textColor)
            )
            Spacer(modifier = Modifier.height(24.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 48.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(schedule) { event ->
                    EventCard(event = event, isDarkTheme = isDarkTheme, isSelected = event == selectedEvent, onClick = { onEventClick(event) })
                }
            }
        }
    }
}

@Composable
fun EventCard(
    event: ScheduleEvent,
    isDarkTheme: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val formatter = DateTimeFormatter.ofPattern("HH:mm")
    val accentColor = when (event.type) {
        EventType.FOCUS -> if (isDarkTheme) Color(0xFF9D4EDD) else Color(0xFF5A189A)
        EventType.COLLABORATION -> if (isDarkTheme) Color(0xFFF4A261) else Color(0xFFE76F51)
        EventType.REST -> if (isDarkTheme) Color(0xFF00B8FF) else Color(0xFF2A9D8F)
    }
    val cardBg = if (isSelected) (if (isDarkTheme) Color(0xFF323236) else Color(0xFFE6DFD3)) else (if (isDarkTheme) Color(0xFF222226) else Color(0xFFF0EBE1))
    val textColor = if (isDarkTheme) Color.White else Color.Black
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(cardBg)
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(modifier = Modifier.padding(top = 6.dp).size(12.dp).clip(CircleShape).background(accentColor))
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(text = event.name, style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = textColor))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${event.startTime.format(formatter)} - ${event.endTime.format(formatter)} • ${event.type.name}",
                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = textColor.copy(alpha = 0.5f))
            )
            event.details?.let {
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = it, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, color = textColor.copy(alpha = 0.7f), lineHeight = 18.sp))
            }
        }
    }
}

@Composable
fun MiniCalendarDock(isDarkTheme: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val dockBg by animateColorAsState(if (isDarkTheme) Color(0xFF1A1A1C).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.85f), tween(800), label = "dockBg")
    val dockBorder by animateColorAsState(if (isDarkTheme) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.05f), tween(800), label = "dockBorder")
    val textCol by animateColorAsState(if (isDarkTheme) Color.White else Color.Black, tween(800), label = "dockText")
    val gradC1 by animateColorAsState(if (isDarkTheme) Color(0xFF00F0FF) else Color(0xFF1A47FF), tween(800), label = "g1")
    val gradC2 by animateColorAsState(if (isDarkTheme) Color(0xFF7000FF) else Color(0xFF8A2BE2), tween(800), label = "g2")
    val activeGradient = Brush.linearGradient(listOf(gradC1, gradC2))
    val today = remember { LocalDate.now() }
    val startOfWeek = remember(today) { today.minusDays(today.dayOfWeek.value.toLong() - 1) }
    val weekDays = remember(startOfWeek) { (0..6).map { startOfWeek.plusDays(it.toLong()) } }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(dockBg)
            .border(1.dp, dockBorder, RoundedCornerShape(24.dp))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            weekDays.forEach { date ->
                val isToday = date == today
                val dayInitial = date.dayOfWeek.getDisplayName(TimeTextStyle.NARROW, Locale.getDefault())
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(34.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isToday) activeGradient else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)))
                        .padding(vertical = if (isToday) 10.dp else 6.dp)
                ) {
                    Text(text = dayInitial, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (isToday) Color.White else textCol.copy(alpha = 0.4f))
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = date.dayOfMonth.toString(), fontSize = 14.sp, fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Bold, color = if (isToday) Color.White else textCol)
                    if (isToday) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(Color.White))
                    }
                }
            }
        }
    }
}

@Composable
fun AmPmToggle(
    isAm: Boolean,
    isDarkTheme: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val buttonBgColor by animateColorAsState(targetValue = if (isDarkTheme) Color(0xFF2C2C2E) else Color.White, tween(500), label = "btnBg")
    val textColor by animateColorAsState(targetValue = if (isDarkTheme) Color(0xFFFFB703) else Color(0xFF1D1D1D), tween(500), label = "textColor")
    Box(
        modifier = modifier.size(48.dp).clip(CircleShape).background(buttonBgColor).clickable { onToggle() },
        contentAlignment = Alignment.Center
    ) {
        Text(text = if (isAm) "AM" else "PM", style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = textColor))
    }
}

@Composable
fun DayNightToggle(isDarkTheme: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val buttonBgColor by animateColorAsState(targetValue = if (isDarkTheme) Color(0xFF2C2C2E) else Color.White, tween(500), label = "btnBg")
    val iconColor by animateColorAsState(targetValue = if (isDarkTheme) Color(0xFFFFB703) else Color(0xFF1D1D1D), tween(500), label = "iconColor")
    val morphProgress by animateFloatAsState(targetValue = if (isDarkTheme) 1f else 0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow), label = "morph")
    Box(
        modifier = modifier.size(48.dp).clip(CircleShape).background(buttonBgColor).clickable { onToggle() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(26.dp)) {
            val center = Offset(size.width / 2, size.height / 2)
            val radius = size.width / 2.5f
            rotate(morphProgress * -135f) {
                if (morphProgress > 0.01f) {
                    for (i in 0 until 8) {
                        val angle = (i * 45f) * DEG_TO_RAD
                        val rayStart = radius + 3.dp.toPx()
                        val rayEnd = rayStart + (5.dp.toPx() * morphProgress)
                        drawLine(
                            color = iconColor.copy(alpha = morphProgress.coerceIn(0f, 1f)),
                            start = Offset(center.x + rayStart * cos(angle), center.y + rayStart * sin(angle)),
                            end = Offset(center.x + rayEnd * cos(angle), center.y + rayEnd * sin(angle)),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
                drawCircle(color = iconColor, radius = radius, center = center)
                if (1f - morphProgress > 0.01f) {
                    drawCircle(color = buttonBgColor, radius = radius * 0.95f * (1f - morphProgress), center = Offset(center.x - (radius * 0.35f), center.y - (radius * 0.45f)))
                }
            }
        }
    }
}

// --- PREVIEWS ---

@Preview(showBackground = true, backgroundColor = 0xFF0F0F11)
@Composable
fun ClockTogglesPreview() {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DayNightToggle(isDarkTheme = true, onToggle = {})
        DayNightToggle(isDarkTheme = false, onToggle = {})
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            AmPmToggle(isAm = true, isDarkTheme = true, onToggle = {})
            AmPmToggle(isAm = false, isDarkTheme = false, onToggle = {})
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0F0F11)
@Composable
fun ClockBackgroundPreview() {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ClockBackground(
            isDarkTheme = true,
            lightRadius = 0.75f,
            darkBgColor = Color.Red,
            lightBgColor = Color.Blue
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF4EFE6)
@Composable
fun MiniCalendarDockPreview() {
    Box(modifier = Modifier.padding(32.dp)) {
        MiniCalendarDock(isDarkTheme = false, onClick = {})
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Preview(showBackground = true, backgroundColor = 0xFF0F0F11, widthDp = 400, heightDp = 400)
@Composable
fun MainClockFacePreview() {
    val pagerState = rememberPagerState(pageCount = { 2 })
    val textMeasurer = rememberTextMeasurer()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        MainClockFace(
            pagerState = pagerState,
            detailsProgress = 0f,
            pullAnimValue = 0f,
            highlightAlpha = 0f,
            selectedEvent = null,
            animatedStartAngle = -90f,
            animatedSweepAngle = 0f,
            currentTime = LocalTime.of(10, 30),
            indicatorVisibility = 1f,
            isDarkTheme = true,
            clockGradientColors = listOf(Color(0xFF00F0FF), Color(0xFF7000FF), Color(0xFFFF007F), Color(0xFF00F0FF)),
            textBrushColors = listOf(Color(0xFF00F0FF), Color(0xFF7000FF)),
            trackTextColor = Color.White.copy(alpha = 0.35f),
            focusGradientColors = listOf(Color(0xFF5A189A), Color(0xFFE0AAFF), Color(0xFF00F0FF)),
            collabGradientColors = listOf(Color(0xFFFFD166), Color(0xFFF4A261), Color(0xFFEF476F)),
            restGradientColors = listOf(Color(0xFF00FF87), Color(0xFF00B8FF), Color(0xFF7000FF)),
            indicatorColor = Color(0xFF00F0FF),
            textMeasurer = textMeasurer,
            apply3DTransform = {}
        )
    }
}
