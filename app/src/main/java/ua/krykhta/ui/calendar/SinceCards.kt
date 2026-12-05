package ua.krykhta.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ua.krykhta.domain.ReminderRule
import ua.krykhta.domain.TypeState
import ua.krykhta.domain.daysSince
import ua.krykhta.domain.sinceText
import ua.krykhta.ui.theme.Crayon
import ua.krykhta.ui.theme.Nursery
import java.time.Instant
import java.time.ZoneId

@Composable
fun SinceCards(typeStates: List<TypeState>, now: Instant, zone: ZoneId) {
    typeStates.filter { !it.type.hidden && it.type.rule is ReminderRule.Days }.forEach { state ->
        val rule = state.type.rule as ReminderRule.Days
        val last = state.lastEventAt
        val overdue = last != null && daysSince(last, now, zone) >= rule.days
        val shape = RoundedCornerShape(24.dp)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Nursery.Paper)
                .border(3.dp, if (overdue) Nursery.Bubblegum else Nursery.Mint, shape)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Sticker(state.type.icon, Nursery.sticker(state.type.order), 52.dp, -6f)
            Column {
                Text("${state.type.name}: останній раз", style = MaterialTheme.typography.labelLarge, color = Nursery.Muted)
                Text(
                    sinceText(last, now, zone).replaceFirstChar { it.uppercase() },
                    fontFamily = Crayon,
                    fontSize = 26.sp,
                    color = Nursery.Ink,
                )
            }
        }
    }
}
