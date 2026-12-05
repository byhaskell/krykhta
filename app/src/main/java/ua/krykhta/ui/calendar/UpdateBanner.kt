package ua.krykhta.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import ua.krykhta.ui.Update
import ua.krykhta.ui.theme.Nursery
import kotlin.math.roundToInt

@Composable
fun UpdateBanner(update: Update, onClick: () -> Unit) {
    val (text, action) = when (update) {
        is Update.Available -> "Вийшла нова версія ${update.versionName}" to "Оновити"
        is Update.Downloading -> "Завантаження… ${(update.progress * 100).roundToInt()}%" to null
        Update.Ready -> "Оновлення завантажено" to "Встановити"
        Update.Failed -> "Не вдалося завантажити оновлення" to "Ще раз"
    }
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(Nursery.Paper).border(3.dp, Nursery.Sun, shape).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Sticker("✨", Nursery.Sun, 40.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text, style = MaterialTheme.typography.titleSmall)
            if (update is Update.Downloading) {
                LinearProgressIndicator(
                    progress = { update.progress },
                    Modifier.fillMaxWidth(),
                    color = Nursery.Mint,
                    trackColor = Nursery.Sky,
                )
            }
        }
        if (action != null) {
            Text(
                action,
                Modifier.clip(RoundedCornerShape(50)).background(Nursery.Sun).clickable(onClick = onClick)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                style = MaterialTheme.typography.labelLarge,
                color = Nursery.contentOn(Nursery.Sun),
            )
        }
    }
}
