package ca.georgebrown.studygroupfinder

import ca.georgebrown.studygroupfinder.data.model.LocationType
import ca.georgebrown.studygroupfinder.data.model.StudySession
import ca.georgebrown.studygroupfinder.data.repository.FakeSessionRepository
import ca.georgebrown.studygroupfinder.ui.feed.FeedViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
class FeedViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun dayMillis(year: Int, month: Int, day: Int, hour: Int = 14): Long =
        Calendar.getInstance().apply {
            set(year, month, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test fun `filters by query and date and excludes past sessions`() = runTest(dispatcher) {
        val now = dayMillis(2026, Calendar.DECEMBER, 6, 12)
        val dec7 = dayMillis(2026, Calendar.DECEMBER, 7, 15)
        val dec8 = dayMillis(2026, Calendar.DECEMBER, 8, 15)
        val past = dayMillis(2026, Calendar.DECEMBER, 5, 10)

        val repo = FakeSessionRepository(
            listOf(
                StudySession("s1", "u1", "Aisha", "COMP3074", "Exam Review", "", dec7, LocationType.ONLINE, maxParticipants = 5, participantIds = listOf("u1")),
                StudySession("s2", "u1", "Aisha", "COMP2139", "MVC Lab", "", dec8, LocationType.ONLINE, maxParticipants = 5, participantIds = listOf("u1")),
                StudySession("old", "u1", "Aisha", "COMP3074", "Old Session", "", past, LocationType.ONLINE, maxParticipants = 5, participantIds = listOf("u1")),
            )
        )
        val vm = FeedViewModel(repo, nowProvider = { now })
        backgroundScope.launch { vm.uiState.collect {} }

        assertEquals(listOf("s1", "s2"), vm.uiState.value.visibleSessions.map { it.sessionId })

        vm.onQueryChange("3074")
        assertEquals(listOf("s1"), vm.uiState.value.visibleSessions.map { it.sessionId })

        vm.onQueryChange("")
        vm.onDateSelected(dec8)
        assertEquals(listOf("s2"), vm.uiState.value.visibleSessions.map { it.sessionId })

        vm.onDateSelected(null)
        assertEquals(listOf("s1", "s2"), vm.uiState.value.visibleSessions.map { it.sessionId })
    }
}