package com.bhimanijay.sevenanime.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bhimanijay.sevenanime.data.repository.ScheduleItem
import com.bhimanijay.sevenanime.data.repository.ScheduleRepository
import com.bhimanijay.sevenanime.data.repository.ScheduleWeekday
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar

sealed interface ScheduleUiState {
    data object Loading : ScheduleUiState
    data class Success(
        val allSchedules: List<ScheduleItem>,
        val filteredSchedules: List<ScheduleItem>,
        val selectedDay: ScheduleWeekday
    ) : ScheduleUiState
    data object Empty : ScheduleUiState
    data class Error(val message: String) : ScheduleUiState
}

class ScheduleViewModel(
    private val repository: ScheduleRepository = ScheduleRepository()
) : ViewModel() {

    private val _selectedDay = MutableStateFlow(ScheduleWeekday.today())
    val selectedDay: StateFlow<ScheduleWeekday> = _selectedDay.asStateFlow()

    private val _uiState = MutableStateFlow<ScheduleUiState>(ScheduleUiState.Loading)
    val uiState: StateFlow<ScheduleUiState> = _uiState.asStateFlow()

    fun loadSchedule() {
        viewModelScope.launch {
            _uiState.value = ScheduleUiState.Loading
            val cal = Calendar.getInstance()
            cal.firstDayOfWeek = Calendar.MONDAY
            cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val startOfWeek = cal.timeInMillis / 1000L
            cal.add(Calendar.DAY_OF_YEAR, 7)
            val endOfWeek = cal.timeInMillis / 1000L

            val result = repository.getAiringSchedule(startUnix = startOfWeek, endUnix = endOfWeek)
            _uiState.value = result.fold(
                onSuccess = { items ->
                    if (items.isEmpty()) {
                        ScheduleUiState.Empty
                    } else {
                        val filtered = filterByDay(items, _selectedDay.value)
                        ScheduleUiState.Success(
                            allSchedules = items,
                            filteredSchedules = filtered,
                            selectedDay = _selectedDay.value
                        )
                    }
                },
                onFailure = { err ->
                    android.util.Log.e("ScheduleViewModel", "loadSchedule failed: ${err.message}", err)
                    ScheduleUiState.Error(err.message ?: "Unable to load airing schedule.")
                }
            )
        }
    }

    fun selectDay(day: ScheduleWeekday) {
        _selectedDay.value = day
        val currentState = _uiState.value
        if (currentState is ScheduleUiState.Success) {
            val filtered = filterByDay(currentState.allSchedules, day)
            _uiState.value = currentState.copy(
                filteredSchedules = filtered,
                selectedDay = day
            )
        }
    }

    private fun filterByDay(items: List<ScheduleItem>, day: ScheduleWeekday): List<ScheduleItem> {
        return items.filter { item ->
            item.localDayOfWeek.equals(day.name, ignoreCase = true)
        }
    }
}
