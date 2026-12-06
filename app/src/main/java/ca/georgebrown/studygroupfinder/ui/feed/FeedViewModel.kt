package ca.georgebrown.studygroupfinder.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ca.georgebrown.studygroupfinder.data.model.StudySession
import ca.georgebrown.studygroupfinder.data.repository.SessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class FeedUiState(
    val query: String = "",
    val selectedDateMillis: Long? = null,
    val visibleSessions: List<StudySession> = emptyList(),
)

class FeedViewModel(
    sessionRepository: SessionRepository,
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val selectedDateMillis = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<FeedUiState> = combine(
        sessionRepository.sessions,
        query,
        selectedDateMillis,
    ) { sessions, q, dateFilter ->
        val cutoff = nowProvider() - (60 * 60 * 1000L)
        val trimmed = q.trim()
        val filtered = sessions
            .filter { it.startAtMillis >= cutoff }
            .filter {
                trimmed.isBlank() ||
                        it.courseCode.contains(trimmed, ignoreCase = true) ||
                        it.topic.contains(trimmed, ignoreCase = true)
            }
            .filter { session ->
                dateFilter == null || isSameLocalDay(session.startAtMillis, dateFilter)
            }
            .sortedBy { it.startAtMillis }

        FeedUiState(
            query = q,
            selectedDateMillis = dateFilter,
            visibleSessions = filtered,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FeedUiState())

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onDateSelected(millis: Long?) {
        selectedDateMillis.value = millis
    }

    companion object {
        fun factory(sessionRepository: SessionRepository): ViewModelProvider.Factory =
            viewModelFactory { initializer { FeedViewModel(sessionRepository) } }
    }
}