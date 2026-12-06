package ca.georgebrown.studygroupfinder

import ca.georgebrown.studygroupfinder.data.model.User
import ca.georgebrown.studygroupfinder.data.repository.AuthRepository
import ca.georgebrown.studygroupfinder.data.repository.AuthResult
import ca.georgebrown.studygroupfinder.ui.auth.AuthMode
import ca.georgebrown.studygroupfinder.ui.auth.AuthViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun `invalid login shows field errors without authenticating`() = runTest(dispatcher) {
        val vm = AuthViewModel(FakeAuth())
        vm.onEmailChange("not-an-email")
        vm.onPasswordChange("123")
        vm.submit()

        assertNotNull(vm.uiState.value.emailError)
        assertNotNull(vm.uiState.value.passwordError)
        assertFalse(vm.uiState.value.isAuthenticated)
    }

    @Test fun `valid sign up authenticates user`() = runTest(dispatcher) {
        val vm = AuthViewModel(FakeAuth())
        vm.onModeChange(AuthMode.SIGN_UP)
        vm.onFullNameChange("Munir Howlader")
        vm.onEmailChange("munir.howlader@georgebrown.ca")
        vm.onPasswordChange("Password123!")
        vm.onConfirmPasswordChange("Password123!")
        vm.submit()

        assertTrue(vm.uiState.value.isAuthenticated)
    }

    private class FakeAuth : AuthRepository {
        private val _currentUser = MutableStateFlow<User?>(null)
        override val currentUser: StateFlow<User?> = _currentUser

        override suspend fun restoreSession(): User? = _currentUser.value

        override suspend fun signIn(email: String, password: String): AuthResult {
            val user = User(userId = "u1", name = "Test User", email = email)
            _currentUser.value = user
            return AuthResult.Success(user)
        }

        override suspend fun signUp(fullName: String, email: String, password: String): AuthResult {
            val user = User(userId = "u1", name = fullName, email = email)
            _currentUser.value = user
            return AuthResult.Success(user)
        }

        override suspend fun updateProfile(updated: User) {
            _currentUser.value = updated
        }

        override fun signOut() {
            _currentUser.value = null
        }
    }
}