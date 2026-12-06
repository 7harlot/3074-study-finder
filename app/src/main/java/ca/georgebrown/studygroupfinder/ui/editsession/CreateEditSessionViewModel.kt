package ca.georgebrown.studygroupfinder.ui.editsession

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ca.georgebrown.studygroupfinder.data.model.LocationType
import ca.georgebrown.studygroupfinder.data.model.StudySession
import ca.georgebrown.studygroupfinder.data.model.User
import ca.georgebrown.studygroupfinder.data.repository.SessionRepository
import ca.georgebrown.studygroupfinder.data.repository.SessionResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CreateEditSessionUiState(
    val isSaving: Boolean = false,
    val validationError: String? = null,
    val savedMessage: String? = null,
)

class CreateEditSessionViewModel(
    private val sessionRepository: SessionRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateEditSessionUiState())
    val uiState: StateFlow<CreateEditSessionUiState> = _uiState.asStateFlow()

    fun clearError() {
        _uiState.update { it.copy(validationError = null) }
    }

    fun saveSession(
        existing: StudySession?,
        currentUser: User?,
        courseCode: String,
        topic: String,
        description: String,
        hasSelectedDateTime: Boolean,
        startAtMillis: Long,
        isOnline: Boolean,
        campus: String,
        room: String,
        meetingLink: String,
        maxParticipantsStr: String,
    ) {
        val error = validateSessionInput(
            courseCode = courseCode,
            topic = topic,
            hasSelectedDateTime = hasSelectedDateTime,
            startAtMillis = startAtMillis,
            nowMillis = System.currentTimeMillis(),
            isOnline = isOnline,
            campus = campus,
            room = room,
            meetingLink = meetingLink,
            maxParticipantsStr = maxParticipantsStr,
            currentParticipantCount = existing?.participantIds?.size ?: 1,
        )
        if (error != null) {
            _uiState.update { it.copy(validationError = error) }
            return
        }
        val user = currentUser
        if (user == null) {
            _uiState.update { it.copy(validationError = "You must be signed in to save a session.") }
            return
        }

        val isEdit = existing != null
        val maxSeats = maxParticipantsStr.toIntOrNull() ?: 2
        val locationType = if (isOnline) LocationType.ONLINE else LocationType.ON_CAMPUS
        val sessionToSave = StudySession(
            sessionId = existing?.sessionId.orEmpty(),
            creatorId = existing?.creatorId ?: user.userId,
            organizerName = existing?.organizerName ?: user.name.ifBlank { user.email },
            courseCode = courseCode.trim().uppercase(),
            topic = topic.trim(),
            description = description.trim(),
            startAtMillis = startAtMillis,
            locationType = locationType,
            campusName = if (locationType == LocationType.ON_CAMPUS) campus.trim() else "",
            locationLabel = if (locationType == LocationType.ON_CAMPUS) room.trim() else "",
            meetingUrl = if (locationType == LocationType.ONLINE) meetingLink.trim() else "",
            latitude = existing?.latitude,
            longitude = existing?.longitude,
            maxParticipants = maxSeats,
            participantIds = existing?.participantIds ?: listOf(user.userId),
        )

        _uiState.update { it.copy(isSaving = true, validationError = null) }
        viewModelScope.launch {
            val result = if (isEdit) {
                sessionRepository.updateSession(sessionToSave, requesterId = user.userId)
            } else {
                sessionRepository.createSession(sessionToSave)
            }
            _uiState.update {
                when (result) {
                    is SessionResult.Success -> it.copy(
                        isSaving = false,
                        savedMessage = if (isEdit) "Session updated" else "Session created",
                    )
                    is SessionResult.Error -> it.copy(
                        isSaving = false,
                        validationError = result.message,
                    )
                }
            }
        }
    }

    companion object {
        fun factory(sessionRepository: SessionRepository): ViewModelProvider.Factory =
            viewModelFactory { initializer { CreateEditSessionViewModel(sessionRepository) } }
    }
}