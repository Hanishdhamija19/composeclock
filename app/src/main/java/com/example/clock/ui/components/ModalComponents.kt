package com.example.clock.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import com.example.clock.EventType
import com.example.clock.ScheduleEvent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun EventForgeModal(
    isDarkTheme: Boolean,
    onDismiss: () -> Unit,
    onSave: (ScheduleEvent) -> Unit
) {
    val density = LocalDensity.current
    var selectedType by remember { mutableStateOf(EventType.FOCUS) }

    var eventTitle by remember { mutableStateOf("") }
    var eventDetails by remember { mutableStateOf("") }

    val glowColor = when (selectedType) {
        EventType.FOCUS -> if (isDarkTheme) Color(0xFF9D4EDD) else Color(0xFF5A189A)
        EventType.COLLABORATION -> if (isDarkTheme) Color(0xFFF4A261) else Color(0xFFE76F51)
        EventType.REST -> if (isDarkTheme) Color(0xFF00B8FF) else Color(0xFF2A9D8F)
    }
    val animatedGlow by animateColorAsState(glowColor, tween(400), label = "forgeGlow")
    val modalBg = if (isDarkTheme) Color(0xFF16161A) else Color.White
    val textColor = if (isDarkTheme) Color.White else Color(0xFF1D1D1D)

    // INTERCEPT ENGINE: Manages perfect enter/exit staggers without fighting Compose Visibility
    var isClosing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val containerAnim = remember { Animatable(0f) }
    val itemAnims = remember { List(4) { Animatable(0f) } }

    LaunchedEffect(isClosing) {
        if (!isClosing) {
            launch { containerAnim.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 250f)) }
            itemAnims.forEachIndexed { index, anim ->
                launch {
                    delay(60L + (index * 40L))
                    anim.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 150f))
                }
            }
        } else {
            itemAnims.reversed().forEachIndexed { index, anim ->
                launch {
                    delay(index * 30L)
                    anim.animateTo(0f, tween(200, easing = FastOutSlowInEasing))
                }
            }
            launch {
                delay(100)
                containerAnim.animateTo(0f, tween(250, easing = FastOutSlowInEasing))
            }
        }
    }

    fun closeWithAction(action: () -> Unit) {
        if (isClosing) return
        isClosing = true
        scope.launch {
            delay(350)
            action()
        }
    }

    val startBaseHour = 8f
    val endBaseHour = 20f
    val totalHours = endBaseHour - startBaseHour
    val ribbonHeight = 180.dp
    val ribbonHeightPx = with(density) { ribbonHeight.toPx() }

    val blockDurationHours = 1.5f
    val blockHeightPx = (blockDurationHours / totalHours) * ribbonHeightPx

    var dragOffsetY by remember { mutableStateOf(0f) }

    val currentStartHour = remember(dragOffsetY) {
        val fraction = (dragOffsetY / (ribbonHeightPx - blockHeightPx)).coerceIn(0f, 1f)
        val rawHour = startBaseHour + (fraction * (totalHours - blockDurationHours))
        (rawHour * 4).roundToInt() / 4f
    }

    val currentEndHour = currentStartHour + blockDurationHours
    val startHourInt = currentStartHour.toInt()
    val startMinInt = ((currentStartHour - startHourInt) * 60).toInt()
    val startTimeStr =
        LocalTime.of(startHourInt, startMinInt).format(DateTimeFormatter.ofPattern("HH:mm"))
    val endHourInt = currentEndHour.toInt()
    val endMinInt = ((currentEndHour - endHourInt) * 60).toInt()
    val endTimeStr =
        LocalTime.of(endHourInt, endMinInt).format(DateTimeFormatter.ofPattern("HH:mm"))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = containerAnim.value * 0.6f))
            .pointerInput(Unit) { detectTapGestures(onTap = { closeWithAction(onDismiss) }) },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(340.dp)
                .graphicsLayer {
                    scaleX = 0.9f + (0.1f * containerAnim.value)
                    scaleY = 0.9f + (0.1f * containerAnim.value)
                    alpha = containerAnim.value
                    translationY = 50f * (1f - containerAnim.value)
                }
                .clip(RoundedCornerShape(40.dp))
                .background(modalBg)
                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(40.dp))
                .pointerInput(Unit) { detectTapGestures { } }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // [0] TITLE & DETAILS
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationY = 40f * (1f - itemAnims[0].value); alpha =
                            itemAnims[0].value
                        }) {
                    Column {
                        BasicTextField(
                            value = eventTitle,
                            onValueChange = { eventTitle = it },
                            textStyle = TextStyle(
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            ),
                            cursorBrush = SolidColor(animatedGlow),
                            decorationBox = { innerTextField ->
                                if (eventTitle.isEmpty()) Text(
                                    "Event Title",
                                    style = TextStyle(
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor.copy(alpha = 0.2f)
                                    )
                                )
                                innerTextField()
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        BasicTextField(
                            value = eventDetails,
                            onValueChange = { eventDetails = it },
                            textStyle = TextStyle(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = textColor.copy(alpha = 0.6f)
                            ),
                            cursorBrush = SolidColor(animatedGlow),
                            decorationBox = { innerTextField ->
                                if (eventDetails.isEmpty()) Text(
                                    "Add details...",
                                    style = TextStyle(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = textColor.copy(alpha = 0.2f)
                                    )
                                )
                                innerTextField()
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // [1] EXPANDING PILL SELECTOR
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationY = 40f * (1f - itemAnims[1].value); alpha =
                            itemAnims[1].value
                        },
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EventType.values().forEach { type ->
                        val isSelected = selectedType == type
                        val typeColor = when (type) {
                            EventType.FOCUS -> if (isDarkTheme) Color(0xFF9D4EDD) else Color(
                                0xFF5A189A
                            )

                            EventType.COLLABORATION -> if (isDarkTheme) Color(0xFFF4A261) else Color(
                                0xFFE76F51
                            )

                            EventType.REST -> if (isDarkTheme) Color(0xFF00B8FF) else Color(
                                0xFF2A9D8F
                            )
                        }

                        val pillWidth by animateDpAsState(
                            if (isSelected) 120.dp else 24.dp,
                            spring(dampingRatio = 0.7f, stiffness = 150f),
                            label = "pillWidth"
                        )
                        val pillBg by animateColorAsState(
                            if (isSelected) typeColor else Color.Transparent,
                            tween(300),
                            label = "pillBg"
                        )
                        val pillBorder =
                            if (isSelected) Color.Transparent else textColor.copy(alpha = 0.2f)

                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .width(pillWidth)
                                .clip(RoundedCornerShape(16.dp))
                                .background(pillBg)
                                .border(1.dp, pillBorder, RoundedCornerShape(16.dp))
                                .clickable { selectedType = type },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Text(
                                    text = type.name,
                                    style = TextStyle(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                        color = Color.White
                                    )
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(typeColor)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(40.dp))

                // [2] TACTILE TIME RIBBON
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationY = 40f * (1f - itemAnims[2].value); alpha =
                            itemAnims[2].value
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(ribbonHeight)
                            .clip(CircleShape)
                            .background(textColor.copy(alpha = 0.1f))
                    ) {
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(0, dragOffsetY.roundToInt()) }
                                .width(4.dp)
                                .height(with(density) { blockHeightPx.toDp() })
                                .clip(CircleShape)
                                .background(animatedGlow)
                        )
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(-40, dragOffsetY.roundToInt()) }
                                .width(84.dp)
                                .height(with(density) { blockHeightPx.toDp() })
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures { change, dragAmount ->
                                        change.consume(); dragOffsetY =
                                        (dragOffsetY + dragAmount).coerceIn(
                                            0f,
                                            ribbonHeightPx - blockHeightPx
                                        )
                                    }
                                }
                        )
                    }

                    Spacer(modifier = Modifier.width(32.dp))

                    Column {
                        Text(
                            text = startTimeStr,
                            style = TextStyle(
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = endTimeStr,
                            style = TextStyle(
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor.copy(alpha = 0.3f)
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(40.dp))

                // [3] ADD BUTTON
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(animatedGlow)
                        .clickable {
                            val newEvent = ScheduleEvent(
                                name = if (eventTitle.isNotBlank()) eventTitle else "New ${
                                    selectedType.name.lowercase()
                                        .replaceFirstChar { it.uppercase() }
                                }",
                                startTime = LocalTime.of(startHourInt, startMinInt),
                                endTime = LocalTime.of(endHourInt, endMinInt),
                                type = selectedType,
                                details = eventDetails.ifBlank { null }
                            )
                            closeWithAction { onSave(newEvent) }
                        }
                        .graphicsLayer {
                            translationY = 40f * (1f - itemAnims[3].value); alpha =
                            itemAnims[3].value
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "ADD TO SCHEDULE",
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 1.5.sp
                        )
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Event Forge Modal - Dark")
@Composable
fun PreviewEventForgeModalDark() {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        EventForgeModal(isDarkTheme = true, onDismiss = {}, onSave = {})
    }
}

@Preview(showBackground = true, name = "Event Forge Modal - Light")
@Composable
fun PreviewEventForgeModalLight() {
    Box(modifier = Modifier.fillMaxSize().background(Color.LightGray)) {
        EventForgeModal(isDarkTheme = false, onDismiss = {}, onSave = {})
    }
}
