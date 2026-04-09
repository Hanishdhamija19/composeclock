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

package com.example.clock

import android.app.Activity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.clock.ui.components.AmPmToggle
import com.example.clock.ui.components.AmbientDashboard
import com.example.clock.ui.components.CalendarView
import com.example.clock.ui.components.ClockBackground
import com.example.clock.ui.components.ClockZonesBackground
import com.example.clock.ui.components.DayNightToggle
import com.example.clock.ui.components.EventForgeModal
import com.example.clock.ui.components.MainClockFace
import com.example.clock.ui.components.MiniCalendarDock
import com.example.clock.ui.components.ScheduleDetailsPanel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalTime

/**
 * The master layout and orchestrator of the 3D Clock & Calendar ecosystem.
 * Manages spatial routing, state hoisting, and heavy render loop optimizations.
 */
@Composable
fun ClockScreen(viewModel: ClockViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ClockScreenContent(
        uiState = uiState,
        onToggleDetails = { viewModel.toggleDetails() },
        onToggleCalendar = { viewModel.toggleCalendar() },
        onUpdateCreatingEvent = { viewModel.updateCreatingEvent(it) },
        onSelectEvent = { viewModel.selectEvent(it) },
        onToggleTheme = { viewModel.toggleTheme() },
        onAddEvent = { viewModel.addEvent(it) },
        onGenerateSchedule = { viewModel.generateScheduleForDate(it) }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClockScreenContent(
    uiState: ClockUiState,
    onToggleDetails: () -> Unit,
    onToggleCalendar: () -> Unit,
    onUpdateCreatingEvent: (Boolean) -> Unit,
    onSelectEvent: (ScheduleEvent?) -> Unit,
    onToggleTheme: () -> Unit,
    onAddEvent: (ScheduleEvent) -> Unit,
    onGenerateSchedule: (java.time.LocalDate) -> List<ScheduleEvent> = { emptyList() }
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer()

    // --- 1. STATE & ORCHESTRATED ANIMATIONS ---
    val isDarkTheme = uiState.isDarkTheme
    val isDetailsOpen = uiState.isDetailsOpen

    val isCalendarOpen = uiState.isCalendarOpen
    val isCreatingEvent = uiState.isCreatingEvent

    val selectedEvent = uiState.selectedEvent
    val currentTime = uiState.currentTime
    val todaySchedule = uiState.todaySchedule

    if (view != null && !view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
                !isDarkTheme
        }
    }

    val calendarProgress by animateFloatAsState(
        targetValue = if (isCalendarOpen) 1f else 0f,
        animationSpec = tween(
            durationMillis = 650,
            easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
        ),
        label = "calendarSpatialProgress"
    )
    val detailsProgress by animateFloatAsState(
        targetValue = if (isDetailsOpen) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 90f),
        label = "detailsSpatialProgress"
    )

    val pagerState = rememberPagerState(
        initialPage = if (LocalTime.now().hour % 12 < 6) 1 else 0,
        pageCount = { 2 })
    val initialAm = LocalTime.now().hour < 12
    val rotationAnim = remember { Animatable(if (initialAm) 0f else 180f) }
    val pullAnim = remember { Animatable(0f) }

    val isAmView by remember { derivedStateOf { rotationAnim.value % 360f !in 90f..270f } }

    val highlightAlpha by animateFloatAsState(
        targetValue = if (selectedEvent != null) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "highlightAlpha"
    )
    val targetStartAngle = selectedEvent?.let { ((it.startDecimal % 12f) * 30f) - 90f } ?: -90f
    val targetSweepAngle = selectedEvent?.let { (it.endDecimal - it.startDecimal) * 30f } ?: 0f

    val animatedStartAngle by animateFloatAsState(
        targetValue = targetStartAngle,
        animationSpec = tween(500, easing = FastOutSlowInEasing),
        label = "arcStart"
    )
    val animatedSweepAngle by animateFloatAsState(
        targetValue = targetSweepAngle,
        animationSpec = tween(500, easing = FastOutSlowInEasing),
        label = "arcSweep"
    )

    val isCurrentTimeInView = isAmView == (currentTime.hour < 12)
    val indicatorVisibility by animateFloatAsState(
        targetValue = if (isCurrentTimeInView) 1f else 0f,
        animationSpec = tween(500),
        label = "indicatorVisibility"
    )

    // --- 2. DYNAMIC COLORS & CACHED RESOURCES ---
    val lightRadius = remember { Animatable(if (isDarkTheme) 0f else 1f) }
    LaunchedEffect(isDarkTheme) {
        lightRadius.animateTo(
            targetValue = if (isDarkTheme) 0f else 1f,
            animationSpec = tween(800, easing = FastOutSlowInEasing)
        )
    }

    val gradColor1 = if (isDarkTheme) Color(0xFF00F0FF) else Color(0xFF1A47FF)
    val gradColor2 = if (isDarkTheme) Color(0xFF7000FF) else Color(0xFF8A2BE2)
    val gradColor3 = if (isDarkTheme) Color(0xFFFF007F) else Color(0xFFD90429)

    val focusC1 = if (isDarkTheme) Color(0xFF5A189A) else Color(0xFF3C096C)
    val focusC2 = if (isDarkTheme) Color(0xFFE0AAFF) else Color(0xFF9D4EDD)
    val focusC3 = if (isDarkTheme) Color(0xFF00F0FF) else Color(0xFF48CAE4)

    val collabC1 = if (isDarkTheme) Color(0xFFFFD166) else Color(0xFFF4A261)
    val collabC2 = if (isDarkTheme) Color(0xFFF4A261) else Color(0xFFE76F51)
    val collabC3 = if (isDarkTheme) Color(0xFFEF476F) else Color(0xFFE5383B)

    val restC1 = if (isDarkTheme) Color(0xFF00FF87) else Color(0xFF2A9D8F)
    val restC2 = if (isDarkTheme) Color(0xFF00B8FF) else Color(0xFF0077B6)
    val restC3 = if (isDarkTheme) Color(0xFF7000FF) else Color(0xFF03045E)

    val indicatorColor = if (isDarkTheme) Color(0xFF00F0FF) else Color(0xFFEF476F)
    val trackTextColor = if (isDarkTheme) Color.White.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.4f)

    val baseTrackColor = if (isDarkTheme) Color.White else Color.Black
    val darkBgColor = Color(0xFF0F0F11)
    val lightBgColor = Color(0xFFF4EFE6)

    // Pre-allocated gradient lists to prevent GC stutter during Canvas onDraw loop
    val focusGradientColors = remember(focusC1, focusC2, focusC3) { listOf(focusC1, focusC2, focusC3) }
    val collabGradientColors = remember(collabC1, collabC2, collabC3) { listOf(collabC1, collabC2, collabC3) }
    val restGradientColors = remember(restC1, restC2, restC3) { listOf(restC1, restC2, restC3) }
    val clockGradientColors = remember(gradColor1, gradColor2, gradColor3) {
        listOf(gradColor1, gradColor2, gradColor3, gradColor1)
    }
    val textBrushColors = remember(gradColor1, gradColor2) { listOf(gradColor1, gradColor2) }

    val displayedSchedule = remember(isAmView, todaySchedule.size) {
        todaySchedule.filter { event -> if (isAmView) event.startTime.hour < 12 else event.startTime.hour >= 12 }
            .sortedBy { it.startTime }
    }

    // --- 3. 3D TRANSFORM ENGINE ---
    val apply3DTransform: GraphicsLayerScope.() -> Unit = {
        val cw = size.width
        val ch = size.height
        val scrollPosition =
            (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
        val baseClockCenterX = (cw - 60f) - (((cw - 60f) - 60f) * scrollPosition)

        val clockYOffset = 4.dp.toPx()
        val baseRestingY = (ch / 2f) - clockYOffset

        val normalX = baseClockCenterX + ((cw * 0.725f - baseClockCenterX) * detailsProgress)
        val normalY = baseRestingY + ((140.dp.toPx() - baseRestingY) * detailsProgress)

        val cx = normalX + ((cw / 2f) - normalX) * pullAnim.value
        val cy = normalY + (baseRestingY - normalY) * pullAnim.value

        transformOrigin = TransformOrigin(cx / cw, cy / ch)
        rotationY = rotationAnim.value
        rotationX = pullAnim.value * -12f
        cameraDistance = 16f * density
        if (rotationAnim.value > 90f) scaleX = -1f
    }

    // --- 4. ROOT STAGE ---
    Box(modifier = Modifier.fillMaxSize()) {

        ClockBackground(
            isDarkTheme = isDarkTheme,
            lightRadius = lightRadius.value,
            darkBgColor = darkBgColor,
            lightBgColor = lightBgColor
        )

        // --- LAYER A: THE CLOCK WORLD ---
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = -size.height * calendarProgress
                    scaleX = 1f - (0.05f * calendarProgress)
                    scaleY = 1f - (0.05f * calendarProgress)
                    alpha = 1f - (0.3f * calendarProgress)
                }
                .pointerInput(isCalendarOpen) {
                    if (!isCalendarOpen) {
                        detectTapGestures(
                            onTap = {
                                if (!isCreatingEvent) {
                                    onToggleDetails()
                                }
                            }
                        )
                    }
                }
        ) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { }

            // CLOCK ZONES BACKGROUND LAYER
            ClockZonesBackground(
                pagerState = pagerState,
                detailsProgress = detailsProgress,
                pullAnimValue = pullAnim.value,
                isDarkTheme = isDarkTheme,
                displayedSchedule = displayedSchedule,
                baseTrackColor = baseTrackColor,
                trackTextColor = trackTextColor,
                focusGradientColors = focusGradientColors,
                collabGradientColors = collabGradientColors,
                restGradientColors = restGradientColors,
                textMeasurer = textMeasurer,
                apply3DTransform = apply3DTransform
            )

            // DIMMER FOR DETAILS PANEL
            if (detailsProgress > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = detailsProgress * 0.4f))
                )
            }

            // SCHEDULE DETAILS PANEL (Right Side)
            if (detailsProgress > 0.01f) {
                ScheduleDetailsPanel(
                    schedule = displayedSchedule,
                    isDarkTheme = isDarkTheme,
                    progress = detailsProgress,
                    selectedEvent = selectedEvent,
                    onEventClick = { clickedEvent ->
                        onSelectEvent(clickedEvent)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .align(Alignment.CenterEnd)
                )
            }

            // THE AMBIENT DASHBOARD (Left Side)
            if (detailsProgress > 0.01f) {
                AmbientDashboard(
                    isDarkTheme = isDarkTheme,
                    progress = detailsProgress,
                    onAddClick = { onUpdateCreatingEvent(true) },
                    modifier = Modifier
                        .fillMaxSize()
                        .align(Alignment.CenterStart)
                )
            }

            // MAIN CLOCK FACE & MINIMAP (Foreground Canvas)
            MainClockFace(
                pagerState = pagerState,
                detailsProgress = detailsProgress,
                pullAnimValue = pullAnim.value,
                highlightAlpha = highlightAlpha,
                selectedEvent = selectedEvent,
                animatedStartAngle = animatedStartAngle,
                animatedSweepAngle = animatedSweepAngle,
                currentTime = currentTime,
                indicatorVisibility = indicatorVisibility,
                isDarkTheme = isDarkTheme,
                clockGradientColors = clockGradientColors,
                textBrushColors = textBrushColors,
                trackTextColor = trackTextColor,
                focusGradientColors = focusGradientColors,
                collabGradientColors = collabGradientColors,
                restGradientColors = restGradientColors,
                indicatorColor = indicatorColor,
                textMeasurer = textMeasurer,
                apply3DTransform = apply3DTransform
            )

            // TOP TOGGLES
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 48.dp, end = 24.dp)
                    .graphicsLayer {
                        alpha = 1f - detailsProgress
                        translationY = -50f * detailsProgress
                    },
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AmPmToggle(
                    isAm = isAmView,
                    isDarkTheme = isDarkTheme,
                    onToggle = {
                        if (!pullAnim.isRunning && !rotationAnim.isRunning && !isCalendarOpen) {
                            scope.launch {
                                onSelectEvent(null)
                                val targetRot = if (isAmView) 180f else 0f
                                val pullJob = launch {
                                    pullAnim.animateTo(
                                        1f,
                                        tween(400, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))
                                    )
                                }
                                delay(150)
                                launch {
                                    rotationAnim.animateTo(
                                        targetValue = targetRot,
                                        animationSpec = spring(
                                            dampingRatio = 0.55f,
                                            stiffness = 90f
                                        )
                                    )
                                }
                                pullJob.join()
                                delay(50)
                                launch {
                                    pullAnim.animateTo(
                                        0f,
                                        spring(dampingRatio = 0.7f, stiffness = 120f)
                                    )
                                }
                            }
                        }
                    }
                )
                DayNightToggle(isDarkTheme = isDarkTheme, onToggle = { onToggleTheme() })
            }

            MiniCalendarDock(
                isDarkTheme = isDarkTheme,
                onClick = { onToggleCalendar() },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp)
                    .graphicsLayer {
                        alpha = (1f - detailsProgress) * (1f - pullAnim.value)
                        translationY =
                            (50.dp.toPx() * detailsProgress) + (100.dp.toPx() * pullAnim.value)
                    }
            )
        }

        // --- LAYER B: THE CALENDAR WORLD ---
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = size.height * (1f - calendarProgress)
                    alpha = if (calendarProgress == 0f) 0f else 1f
                }
        ) {
            CalendarView(
                isDarkTheme = isDarkTheme,
                onClose = { onToggleCalendar() },
                onGenerateSchedule = onGenerateSchedule,
                onSelectEvent = onSelectEvent
            )
        }

        // --- LAYER C: THE GLASS FORGE (POP-UP) ---
        if (isCreatingEvent) {
            EventForgeModal(
                isDarkTheme = isDarkTheme,
                onDismiss = { onUpdateCreatingEvent(false) },
                onSave = { newEvent ->
                    onAddEvent(newEvent)
                }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ClockScreenPreview() {
    val mockSchedule = listOf(
        ScheduleEvent(
            name = "Morning Focus",
            startTime = LocalTime.of(9, 0),
            endTime = LocalTime.of(11, 0),
            type = EventType.FOCUS
        ),
        ScheduleEvent(
            name = "Team Sync",
            startTime = LocalTime.of(13, 0),
            endTime = LocalTime.of(14, 30),
            type = EventType.COLLABORATION
        )
    )
    ClockScreenContent(
        uiState = ClockUiState(
            isDarkTheme = true,
            currentTime = LocalTime.of(10, 30),
            todaySchedule = mockSchedule
        ),
        onToggleDetails = {},
        onToggleCalendar = {},
        onUpdateCreatingEvent = {},
        onSelectEvent = {},
        onToggleTheme = {},
        onAddEvent = {},
        onGenerateSchedule = { mockSchedule }
    )
}
