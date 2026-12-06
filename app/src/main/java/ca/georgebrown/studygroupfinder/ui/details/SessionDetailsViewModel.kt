package ca.georgebrown.studygroupfinder.ui.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ca.georgebrown.studygroupfinder.data.model.StudySession
import ca.georgebrown.studygroupfinder.data.repository.AuthRepository
import ca.georgebrown.studygroupfinder.data.repository.SessionRepository
import ca.georgebrown.studygroupfinder.data.repository.SessionResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SessionDetailsUiState(
    val session: StudySession? = null,
    val currentUserId: String? = null,
    val isProcessing: Boolean = false,
    val actionError: String? = null,
    val toastMessage: String? = null,
    val deleted: Boolean = false,
)

class SessionDetailsViewModel(
    private val sessionId: String,
    private val sessionRepository: SessionRepository,
    authRepository: AuthRepository,
) : ViewModel() {

    private data class ActionState(
        val isProcessing: Boolean = false,
        val actionError: String? = null,
        val toastMessage: String? = null,
        val deleted: Boolean = false,
    )

    private val actionState = MutableStateFlow(ActionState())

    val uiState: StateFlow<SessionDetailsUiState> = combine(
        sessionRepository.sessions,
        authRepository.currentUser,
        actionState,
    ) { sessions, user, action ->
        val found = sessions.firstOrNull { it.sessionId == sessionId }
            ?: sessionRepository.getSession(sessionId)
        SessionDetailsUiState(
            session = found,
            currentUserId = user?.userId,
            isProcessing = action.isProcessing,
            actionError = action.actionError,
            toastMessage = action.toastMessage,
            deleted = action.deleted,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SessionDetailsUiState(session = sessionRepository.getSession(sessionId)))

    fun toggleAttendance() {
        val current = uiState.value
        val session = current.session ?: return
        val uid = current.currentUserId
        if (uid.isNullOrBlank()) {
            actionState.update { it.copy(actionError = "Please sign in to join or leave a session.") }
            return
        }
        val joined = uid in session.participantIds
        actionState.update { it.copy(isProcessing = true, actionError = null) }

        viewModelScope.launch {
            val result = if (joined) {
                sessionRepository.leaveSession(session.sessionId, uid)
            } else {
                sessionRepository.joinSession(session.sessionId, uid)
            }
            actionState.update {
                when (result) {
                    is SessionResult.Success -> it.copy(
                        isProcessing = false,
                        toastMessage = if (joined) "Left study session" else "Joined study session",
                    )
                    is SessionResult.Error -> it.copy(
                        isProcessing = false,
                        actionError = result.message,
                    )
                }
            }
        }
    }

    fun deleteSession() {
        val current = uiState.value
        val session = current.session ?: return
        val uid = current.currentUserId.orEmpty()
        actionState.update { it.copy(isProcessing = true, actionError = null) }

        viewModelScope.launch {
            val result = sessionRepository.deleteSession(session.sessionId, uid)
            actionState.update {
                when (result) {
                    is SessionResult.Success -> it.copy(
                        isProcessing = false,
                        toastMessage = "Session deleted",
                        deleted = true,
                    )
                    is SessionResult.Error -> it.copy(
                        isProcessing = false,
                        actionError = result.message,
                    )
                }
            }
        }
    }

    fun consumeToast() {
        actionState.update { it.copy(toastMessage = null) }
    }

    companion object {
        fun factory(
            sessionId: String,
            sessionRepository: SessionRepository,
            authRepository: AuthRepository,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { SessionDetailsViewModel(sessionId, sessionRepository, authRepository) }
        }
    }
}