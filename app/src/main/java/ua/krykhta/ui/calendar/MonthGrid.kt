package ua.krykhta.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ua.krykhta.domain.Event
import ua.krykhta.domain.EventType
import ua.krykhta.domain.dayIcons
import ua.krykhta.domain.monthCells
import ua.krykhta.ui.theme.Crayon
import ua.krykhta.ui.theme.Nursery
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

private val WEEKDAYS = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Нд")
private const val SWIPE_PX = 120f
private val STICKER_TILT = listOf(-8f, 6f, -3f)

@Composable
fun MonthGrid(
    month: YearMonth,
    selectedDay: LocalDate,
    today: LocalDate,
    events: List<Event>,
    types: List<EventType>,
    zone: ZoneId,
    onDayClick: (LocalDate) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    val byDay = events.groupBy { it.at.atZone(zone).toLocalDate() }
    var drag = 0f
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(32.dp))
            .background(Nursery.Paper)
            .border(3.dp, Nursery.Lilac, RoundedCornerShape(32.dp))
            .padding(horizontal = 8.dp, vertical = 12.dp)
            .pointerInput(month) {
                detectHorizontalDragGestures(
                    onDragStart = { drag = 0f },
                    onDragEnd = { if (drag < -SWIPE_PX) onNext() else if (drag > SWIPE_PX) onPrev() },
                    onHorizontalDrag = { _, amount -> drag += amount },
                )
            },
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundButton("‹", Nursery.Lilac, onPrev)
            Text(
                monthTitle(month),
                Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.headlineMedium,
            )
            RoundButton("›", Nursery.Lilac, onNext)
        }
        Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp)) {
            WEEKDAYS.forEachIndexed { i, name ->
                Text(
                    name,
                    Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (i >= 5) Nursery.Bubblegum else Nursery.Muted,
                )
            }
        }
        AnimatedContent(
            targetState = month,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                slideInHorizontally { it * dir } togetherWith slideOutHorizontally { -it * dir }
            },
            label = "month",
        ) { shown ->
            Column {
                monthCells(shown).chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        week.forEach { day ->
                            Box(Modifier.weight(1f).aspectRatio(0.72f), contentAlignment = Alignment.TopCenter) {
                                if (day != null) {
                                    DayCell(day, day == selectedDay, day == today, byDay[day].orEmpty(), types) {
                                        onDayClick(day)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    day: LocalDate,
    selected: Boolean,
    isToday: Boolean,
    events: List<Event>,
    types: List<EventType>,
    onClick: () -> Unit,
) {
    val bounce by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "bounce",
    )
    val icons = dayIcons(events, types)
    val fill = when {
        selected -> Nursery.Bubblegum
        isToday -> Nursery.Sun
        events.isNotEmpty() -> Nursery.Sky
        else -> Color.Transparent
    }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(36.dp).scale(bounce).clip(CircleShape).background(fill),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                day.dayOfMonth.toString(),
                fontFamily = Crayon,
                fontSize = 17.sp,
                color = if (fill.alpha == 0f) Nursery.Ink else Nursery.contentOn(fill),
            )
        }
        Row(
            Modifier.height(22.dp).padding(top = 3.dp),
            horizontalArrangement = Arrangement.spacedBy((-5).dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icons.icons.forEachIndexed { i, icon ->
                val order = types.firstOrNull { it.icon == icon }?.order ?: i
                Sticker(icon, Nursery.sticker(order), 19.dp, STICKER_TILT[i % STICKER_TILT.size])
            }
            if (icons.extra > 0) {
                Text("+${icons.extra}", Modifier.padding(start = 6.dp), fontSize = 10.sp, color = Nursery.Muted)
            }
        }
    }
}

@Composable
fun Sticker(icon: String, color: Color, size: Dp, tilt: Float = 0f) {
    Box(
        Modifier
            .size(size)
            .rotate(tilt)
            .clip(CircleShape)
            .background(Nursery.Paper)
            .padding(1.5.dp)
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        Text(icon, fontSize = (size.value * 0.55f).sp)
    }
}

@Composable
fun RoundButton(text: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(color).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontFamily = Crayon, fontSize = 22.sp, color = Nursery.contentOn(color))
    }
}
