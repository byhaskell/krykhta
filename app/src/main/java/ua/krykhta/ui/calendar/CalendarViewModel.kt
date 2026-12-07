package ua.krykhta.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import ua.krykhta.data.JournalRepository
import ua.krykhta.domain.Event
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class CalendarViewModel(private val journal: JournalRepository) : ViewModel() {
    private val zone = ZoneId.systemDefault()

    private val _month = MutableStateFlow(YearMonth.now(zone))
    val month: StateFlow<YearMonth> = _month.asStateFlow()

    private val _selectedDay = MutableStateFlow(LocalDate.now(zone))
    val selectedDay: StateFlow<LocalDate> = _selectedDay.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val monthEvents: StateFlow<List<Event>> = _month
        .flatMapLatest { journal.observeMonth(it, zone).catch { emit(emptyList()) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun prevMonth() = showMonth(_month.value.minusMonths(1))

    fun nextMonth() = showMonth(_month.value.plusMonths(1))

    fun select(day: LocalDate) {
        _selectedDay.value = day
    }

    fun showDay(day: LocalDate) {
        _month.value = YearMonth.from(day)
        _selectedDay.value = day
    }

    private fun showMonth(month: YearMonth) {
        _month.value = month
        val today = LocalDate.now(zone)
        _selectedDay.value = if (YearMonth.from(today) == month) today else month.atDay(1)
    }
}
