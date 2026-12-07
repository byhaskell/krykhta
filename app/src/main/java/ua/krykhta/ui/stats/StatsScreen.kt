package ua.krykhta.ui.stats

import ua.krykhta.domain.isHigh
import ua.krykhta.domain.FEVER_CELSIUS
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ua.krykhta.data.JournalRepository
import ua.krykhta.domain.Event
import ua.krykhta.domain.EventType
import ua.krykhta.domain.ReminderRule
import ua.krykhta.domain.amountText
import ua.krykhta.domain.dayValues
import ua.krykhta.domain.durationText
import ua.krykhta.domain.eventUnit
import ua.krykhta.domain.unitsOf
import ua.krykhta.domain.formatAmount
import ua.krykhta.domain.timesWord
import ua.krykhta.ui.Section
import ua.krykhta.ui.calendar.CalendarViewModel
import ua.krykhta.ui.calendar.RoundButton
import ua.krykhta.ui.calendar.formatDay
import ua.krykhta.ui.calendar.monthTitle
import ua.krykhta.ui.theme.Nursery
import java.time.Duration
import java.time.YearMonth
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.min

private val CHART_HEIGHT = 170.dp

@Composable
fun StatsScreen(types: List<EventType>, journal: JournalRepository, calendarVm: CalendarViewModel, onBack: () -> Unit) {
    val zone = ZoneId.systemDefault()
    val month by calendarVm.month.collectAsStateWithLifecycle()
    val monthEvents by calendarVm.monthEvents.collectAsStateWithLifecycle()
    val visible = types.filter { !it.hidden }.sortedBy { it.order }
    var selectedId by rememberSaveable { mutableStateOf(visible.firstOrNull { it.rule is ReminderRule.Days }?.id) }
    val type = visible.firstOrNull { it.id == selectedId } ?: visible.firstOrNull()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RoundButton("‹", Nursery.Lilac, onBack)
            Text("Графіки", style = MaterialTheme.typography.headlineMedium)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            visible.forEach { t -> FilterChip(t.id == type?.id, { selectedId = t.id }, { Text("${t.icon} ${t.name}") }) }
        }
        if (type == null) return@Column
        DayChart(
            type,
            markerTypes = visible.filter { it.effectTypeId == type.id },
            month, monthEvents, zone, calendarVm::prevMonth, calendarVm::nextMonth,
        )
        if (type.unit != null) {
            val all by remember(type.id) { journal.observeTypeEvents(type.id) }.collectAsStateWithLifecycle(emptyList())
            ValueChart(type, all.filter { it.amount != null }, zone)
        }
    }
}

@Composable
private fun DayChart(
    type: EventType,
    markerTypes: List<EventType>,
    month: YearMonth,
    events: List<Event>,
    zone: ZoneId,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    val values = dayValues(events, type, month, zone)
    val markers = events.mapNotNull { e -> markerTypes.firstOrNull { it.id == e.typeId }?.let { e.at.atZone(zone).dayOfMonth to it.icon } }
        .groupBy({ it.first }, { it.second })
        .mapValues { it.value.distinct() }
    var picked by remember(month, type.id) { mutableStateOf<Int?>(null) }
    val total = values.sum()

    Section {
        Text(
            if (type.hasEnd) "${type.icon} ${type.name}: годин по днях" else "${type.icon} ${type.name} по днях",
            style = MaterialTheme.typography.titleMedium,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundButton("‹", Nursery.Lilac, onPrev)
            Text(monthTitle(month), Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
            RoundButton("›", Nursery.Lilac, onNext)
        }
        BarChart(values, markers, picked) { picked = it }
        val pickedText = picked?.let { day ->
            val value = values[day - 1]
            "${formatDay(month.atDay(day))}: ${valueText(value, type)}" + markers[day].orEmpty().joinToString("") { " $it" }
        }
        Text(pickedText ?: "Торкніться стовпчика, щоб побачити число", style = MaterialTheme.typography.bodyMedium, color = Nursery.Muted)
        Text("Разом за місяць: ${valueText(total, type)}", style = MaterialTheme.typography.titleSmall)
        if (markerTypes.isNotEmpty()) {
            Text(
                markerTypes.joinToString { "${it.icon} ${it.name}" } + " — позначка над днем",
                style = MaterialTheme.typography.bodySmall,
                color = Nursery.Muted,
            )
        }
    }
}

private fun valueText(value: Double, type: EventType): String =
    if (type.hasEnd) {
        durationText(Duration.ofMinutes(Math.round(value * 60)))
    } else {
        value.toInt().let { "$it ${timesWord(it)}" }
    }

@Composable
private fun BarChart(values: List<Double>, markers: Map<Int, List<String>>, picked: Int?, onPick: (Int) -> Unit) {
    val measurer = rememberTextMeasurer()
    val barColor = Nursery.Chart
    val gridColor = Nursery.Muted.copy(alpha = 0.3f)
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = Nursery.Muted)
    val markerStyle = TextStyle(fontSize = 9.sp)
    val top = ceil(values.maxOrNull() ?: 0.0).coerceAtLeast(1.0)

    Canvas(
        Modifier.fillMaxWidth().height(CHART_HEIGHT).pointerInput(values.size) {
            detectTapGestures { o -> onPick((o.x / (size.width / values.size)).toInt().coerceIn(0, values.lastIndex) + 1) }
        },
    ) {
        val plotTop = 18.dp.toPx()
        val plotBottom = size.height - 18.dp.toPx()
        val slot = size.width / values.size
        val barWidth = min(slot - 2.dp.toPx(), 24.dp.toPx())
        val radius = CornerRadius(min(4.dp.toPx(), barWidth / 2))
        drawLine(gridColor, Offset(0f, plotTop), Offset(size.width, plotTop), 1.dp.toPx())
        drawLine(gridColor, Offset(0f, plotBottom), Offset(size.width, plotBottom), 1.dp.toPx())
        drawText(measurer, formatAmount(top), Offset(0f, plotTop + 2.dp.toPx()), labelStyle)
        values.forEachIndexed { i, value ->
            val day = i + 1
            val center = slot * i + slot / 2
            if (picked == day) {
                drawRect(gridColor, Offset(slot * i, plotTop), Size(slot, plotBottom - plotTop))
            }
            if (value > 0) {
                val height = (value / top * (plotBottom - plotTop)).toFloat()
                val bar = Rect(center - barWidth / 2, plotBottom - height, center + barWidth / 2, plotBottom)
                drawPath(Path().apply { addRoundRect(RoundRect(bar, topLeft = radius, topRight = radius)) }, barColor)
            }
            markers[day]?.firstOrNull()?.let { icon ->
                val layout = measurer.measure(icon, markerStyle)
                drawText(layout, topLeft = Offset(center - layout.size.width / 2, 0f))
            }
            if (day == 1 || day % 5 == 0) {
                val layout = measurer.measure("$day", labelStyle)
                drawText(layout, topLeft = Offset(center - layout.size.width / 2, plotBottom + 2.dp.toPx()))
            }
        }
    }
}

@Composable
private fun ValueChart(type: EventType, all: List<Event>, zone: ZoneId) {
    val byUnit = all.groupBy { eventUnit(it, type) }
    var chosenUnit by remember(type.id) { mutableStateOf<String?>(null) }
    val unit = chosenUnit?.takeIf { it in byUnit } ?: all.lastOrNull()?.let { eventUnit(it, type) } ?: unitsOf(type).firstOrNull()
    val points = byUnit[unit].orEmpty()
    var picked by remember(type.id, unit) { mutableStateOf<Event?>(null) }
    Section {
        Text(listOfNotNull("${type.icon} ${type.name}", unit).joinToString(", "), style = MaterialTheme.typography.titleMedium)
        if (byUnit.size > 1) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                byUnit.keys.forEach { u -> FilterChip(u == unit, { chosenUnit = u }, { Text(u.orEmpty()) }) }
            }
        }
        if (points.isEmpty()) {
            Text("Ще немає записів із числом. Вкажіть «скільки» під час запису.", color = Nursery.Muted)
            return@Section
        }
        LineChart(points, unit, zone) { picked = it }
        val shown = picked ?: points.last()
        val high = isHigh(shown.amount!!, unit)
        Text(
            "${formatDay(shown.at.atZone(zone).toLocalDate())}: ${amountText(shown.amount, unit)}" + if (high) ", висока" else "",
            style = MaterialTheme.typography.titleSmall,
            color = if (high) MaterialTheme.colorScheme.error else Color.Unspecified,
        )
        Text("Торкніться точки, щоб побачити значення", style = MaterialTheme.typography.bodySmall, color = Nursery.Muted)
    }
}

@Composable
private fun LineChart(points: List<Event>, unit: String?, zone: ZoneId, onPick: (Event) -> Unit) {
    val measurer = rememberTextMeasurer()
    val lineColor = Nursery.Chart
    val feverColor = MaterialTheme.colorScheme.error
    val fever = FEVER_CELSIUS.takeIf { unit == "°C" }
    val ringColor = Nursery.Paper
    val gridColor = Nursery.Muted.copy(alpha = 0.3f)
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = Nursery.Muted)
    val amounts = points.map { it.amount!! } + listOfNotNull(fever)
    val low = amounts.min()
    val high = amounts.max()
    val first = points.first().at.toEpochMilli()
    val span = (points.last().at.toEpochMilli() - first).coerceAtLeast(1)

    Canvas(
        Modifier.fillMaxWidth().height(CHART_HEIGHT).pointerInput(points) {
            detectTapGestures { o ->
                val inset = 12.dp.toPx()
                val x = { e: Event -> if (points.size == 1) size.width / 2f else inset + (size.width - 2 * inset) * (e.at.toEpochMilli() - first) / span }
                onPick(points.minBy { abs(x(it) - o.x) })
            }
        },
    ) {
        val inset = 12.dp.toPx()
        val plotTop = 16.dp.toPx()
        val plotBottom = size.height - 20.dp.toPx()
        fun x(e: Event) = if (points.size == 1) size.width / 2 else inset + (size.width - 2 * inset) * (e.at.toEpochMilli() - first) / span
        fun y(v: Double) = if (high == low) (plotTop + plotBottom) / 2 else (plotBottom - (v - low) / (high - low) * (plotBottom - plotTop)).toFloat()
        (listOf(high, low).distinct() - listOfNotNull(fever).toSet()).forEach { v ->
            drawLine(gridColor, Offset(0f, y(v)), Offset(size.width, y(v)), 1.dp.toPx())
            drawText(measurer, formatAmount(v), Offset(0f, y(v) - 15.dp.toPx()), labelStyle)
        }
        fever?.let { v ->
            val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
            drawLine(feverColor, Offset(0f, y(v)), Offset(size.width, y(v)), 1.dp.toPx(), pathEffect = dash)
            drawText(measurer, formatAmount(v), Offset(0f, y(v) - 15.dp.toPx()), labelStyle.copy(color = feverColor))
        }
        if (points.size > 1) {
            val line = Path().apply {
                points.forEachIndexed { i, e -> if (i == 0) moveTo(x(e), y(e.amount!!)) else lineTo(x(e), y(e.amount!!)) }
            }
            drawPath(line, lineColor, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        points.forEach { e ->
            val c = Offset(x(e), y(e.amount!!))
            drawCircle(ringColor, 6.dp.toPx(), c)
            drawCircle(if (isHigh(e.amount!!, unit)) feverColor else lineColor, 4.dp.toPx(), c)
        }
        val start = measurer.measure(formatDay(points.first().at.atZone(zone).toLocalDate()), labelStyle)
        drawText(start, topLeft = Offset(0f, plotBottom + 3.dp.toPx()))
        if (points.size > 1) {
            val end = measurer.measure(formatDay(points.last().at.atZone(zone).toLocalDate()), labelStyle)
            drawText(end, topLeft = Offset(size.width - end.size.width, plotBottom + 3.dp.toPx()))
        }
    }
}
