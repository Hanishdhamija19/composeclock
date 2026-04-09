package com.example.clock.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.clock.EventType
import com.example.clock.ScheduleEvent
import com.example.clock.ClockViewModel
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import java.time.format.TextStyle as TimeTextStyle

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalendarView(
    isDarkTheme: Boolean,
    onClose: () -> Unit,
    onGenerateSchedule: (LocalDate) -> List<ScheduleEvent>,
    onSelectEvent: (ScheduleEvent?) -> Unit
) {
    val density = LocalDensity.current
    val bgColor by animateColorAsState(
        if (isDarkTheme) Color(0xFF0F0F11) else Color(0xFFF4EFE6),
        tween(800),
        label = "bg"
    )
    val textColor by animateColorAsState(
        if (isDarkTheme) Color.White else Color(0xFF1D1D1D),
        tween(800),
        label = "text"
    )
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
    val today = remember { LocalDate.now() }
    val daysCount = 60
    val middleIndex = 30
    val dialState = rememberPagerState(initialPage = middleIndex, pageCount = { daysCount })
    val selectedDate =
        remember(dialState.currentPage) { today.plusDays((dialState.currentPage - middleIndex).toLong()) }
    val selectedEvents = remember(selectedDate) { onGenerateSchedule(selectedDate) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = selectedDate.year.toString(),
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor.copy(alpha = 0.4f),
                            letterSpacing = 2.sp
                        )
                    )
                    Text(
                        text = selectedDate.month.getDisplayName(TimeTextStyle.FULL, Locale.getDefault()),
                        style = TextStyle(
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = textColor
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(textColor.copy(alpha = 0.05f))
                        .clickable { onClose() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Close",
                        tint = textColor
                    )
                }
            }

            // Date Dial
            HorizontalPager(
                state = dialState,
                pageSize = PageSize.Fixed(70.dp),
                contentPadding = PaddingValues(horizontal = (LocalConfiguration.current.screenWidthDp / 2 - 35).dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
            ) { page ->
                val date = today.plusDays((page - middleIndex).toLong())
                val isSelected = page == dialState.currentPage

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(70.dp)
                        .graphicsLayer {
                            val pageOffset =
                                ((dialState.currentPage - page) + dialState.currentPageOffsetFraction).coerceIn(
                                    -1f,
                                    1f
                                )
                            alpha = 1f - abs(pageOffset) * 0.5f
                            scaleX = 1f - abs(pageOffset) * 0.2f
                            scaleY = 1f - abs(pageOffset) * 0.2f
                        }
                ) {
                    Text(
                        text = date.dayOfWeek.getDisplayName(TimeTextStyle.SHORT, Locale.getDefault())
                            .uppercase(),
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) gradC1 else textColor.copy(alpha = 0.3f),
                            letterSpacing = 1.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) gradC1 else Color.Transparent)
                            .border(
                                2.dp,
                                if (isSelected) Color.Transparent else textColor.copy(alpha = 0.1f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = date.dayOfMonth.toString(),
                            style = TextStyle(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isSelected) Color.White else textColor
                            )
                        )
                    }
                }
            }

            // Events List
            AnimatedContent(
                targetState = selectedEvents,
                transitionSpec = {
                    (fadeIn() + slideInVertically { it / 2 }).togetherWith(fadeOut() + slideOutVertically { -it / 2 })
                },
                label = "events"
            ) { events ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(events) { event ->
                        CalendarEventChip(event, isDarkTheme)
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarEventChip(event: ScheduleEvent, isDarkTheme: Boolean) {
    val formatter = DateTimeFormatter.ofPattern("HH:mm")
    val baseColor = when (event.type) {
        EventType.FOCUS -> if (isDarkTheme) Color(0xFF9D4EDD) else Color(0xFF5A189A)
        EventType.COLLABORATION -> if (isDarkTheme) Color(0xFFF4A261) else Color(0xFFE76F51)
        EventType.REST -> if (isDarkTheme) Color(0xFF00B8FF) else Color(0xFF2A9D8F)
    }
    val animatedBaseColor by animateColorAsState(baseColor, tween(800), label = "pillBase")
    val textColor by animateColorAsState(
        if (isDarkTheme) Color.White else Color.Black,
        tween(800),
        label = "pillText"
    )
    val pillBg by animateColorAsState(
        if (isDarkTheme) Color(0xFF1A1A1C) else Color(0xFFEBE6DD),
        tween(800),
        label = "pillBg"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(pillBg)
            .padding(16.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(40.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(animatedBaseColor)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(
                text = event.name,
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = textColor)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${event.startTime.format(formatter)} - ${event.endTime.format(formatter)}",
                style = TextStyle(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = textColor.copy(alpha = 0.5f)
                )
            )
        }
    }
}

@Preview(showBackground = true, name = "Calendar View - Dark")
@Composable
fun PreviewCalendarViewDark() {
    CalendarView(
        isDarkTheme = true,
        onClose = {},
        onGenerateSchedule = { emptyList() },
        onSelectEvent = {}
    )
}

@Preview(showBackground = true, name = "Calendar View - Light")
@Composable
fun PreviewCalendarViewLight() {
    CalendarView(
        isDarkTheme = false,
        onClose = {},
        onGenerateSchedule = { emptyList() },
        onSelectEvent = {}
    )
}

@Preview(showBackground = true, name = "Calendar Event Chip - Dark")
@Composable
fun PreviewCalendarEventChipDark() {
    val event = ScheduleEvent(
        name = "Focus Session",
        startTime = LocalTime.of(9, 0),
        endTime = LocalTime.of(11, 0),
        type = EventType.FOCUS
    )
    Box(modifier = Modifier.padding(16.dp).background(Color(0xFF0F0F11))) {
        CalendarEventChip(event = event, isDarkTheme = true)
    }
}

@Preview(showBackground = true, name = "Calendar Event Chip - Light")
@Composable
fun PreviewCalendarEventChipLight() {
    val event = ScheduleEvent(
        name = "Team Sync",
        startTime = LocalTime.of(14, 30),
        endTime = LocalTime.of(15, 30),
        type = EventType.COLLABORATION
    )
    Box(modifier = Modifier.padding(16.dp).background(Color(0xFFF4EFE6))) {
        CalendarEventChip(event = event, isDarkTheme = false)
    }
}
