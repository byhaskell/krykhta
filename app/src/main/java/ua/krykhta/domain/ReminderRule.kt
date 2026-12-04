package ua.krykhta.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface ReminderRule {
    @Serializable @SerialName("off")
    data object Off : ReminderRule

    @Serializable @SerialName("interval")
    data class Interval(val hours: Int) : ReminderRule

    @Serializable @SerialName("days")
    data class Days(val days: Int, val time: String) : ReminderRule
}

val INTERVAL_HOURS = listOf(1, 2, 3, 4, 6, 8, 12)
val DAYS_OPTIONS = (1..7).toList()
