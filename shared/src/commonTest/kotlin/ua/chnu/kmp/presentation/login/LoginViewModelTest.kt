package ua.chnu.kmp.presentation.login

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ua.chnu.kmp.domain.auth.SignInUseCase
import ua.chnu.kmp.domain.auth.login.LoginUseCase
import ua.chnu.kmp.domain.auth.validation.ValidateEmailUseCase
import ua.chnu.kmp.domain.auth.validation.ValidatePasswordUseCase
import ua.chnu.kmp.domain.auth.validation.ValidateUsernameUseCase
import ua.chnu.kmp.domain.common.ApiException
import ua.chnu.kmp.resources.Res
import ua.chnu.kmp.resources.error_password_invalid
import ua.chnu.kmp.resources.error_username_invalid
import ua.chnu.kmp.resources.login_error_credentials
import ua.chnu.kmp.resources.login_error_locked
import ua.chnu.kmp.resources.login_error_network
import ua.chnu.kmp.testutil.FakeAuthRepository
import ua.chnu.kmp.testutil.MainDispatcherTest

class LoginViewModelTest : MainDispatcherTest() {

    private val auth = FakeAuthRepository()

    private fun viewModel() = LoginViewModel(
        loginUseCase = LoginUseCase(ValidateUsernameUseCase(), ValidateEmailUseCase(), ValidatePasswordUseCase()),
        signInUseCase = SignInUseCase(auth),
    )

    private fun LoginViewModel.fill(username: String, password: String) {
        onAction(LoginAction.OnUsernameChange(username))
        onAction(LoginAction.OnPasswordChange(password))
    }

    @Test
    fun typing_updatesState() {
        val vm = viewModel()

        vm.fill("kate_01", "secret1")

        assertEquals("kate_01", vm.state.value.username)
        assertEquals("secret1", vm.state.value.password)
    }

    @Test
    fun invalidInput_showsFieldErrors_andDoesNotCallApi() {
        val vm = viewModel()

        vm.fill("a", "123")
        vm.onAction(LoginAction.OnSignIn)

        assertEquals(Res.string.error_username_invalid, vm.state.value.usernameError)
        assertEquals(Res.string.error_password_invalid, vm.state.value.passwordError)
        assertFalse(vm.state.value.isLoading)
        assertTrue(auth.signInCalls.isEmpty())
    }

    @Test
    fun typingAfterError_clearsThatFieldError() {
        val vm = viewModel()
        vm.fill("a", "123")
        vm.onAction(LoginAction.OnSignIn)

        vm.onAction(LoginAction.OnUsernameChange("kate_01"))

        assertNull(vm.state.value.usernameError)
        assertEquals(Res.string.error_password_invalid, vm.state.value.passwordError)
    }

    @Test
    fun validCredentials_signInSucceeds_navigatesToMain() = runTest {
        val vm = viewModel()

        vm.fill("kate_01", "secret1")
        vm.onAction(LoginAction.OnSignIn)

        assertEquals(LoginEvent.NavigateToMain, vm.events.first())
        assertEquals(listOf("kate_01" to "secret1"), auth.signInCalls)
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun emailIsAcceptedAsLogin() = runTest {
        val vm = viewModel()

        vm.fill("kate@chnu.edu.ua", "secret1")
        vm.onAction(LoginAction.OnSignIn)

        assertNull(vm.state.value.usernameError)
        assertEquals(LoginEvent.NavigateToMain, vm.events.first())
    }

    @Test
    fun unauthorized_showsCredentialsError() = runTest {
        auth.signInResult = Result.failure(ApiException("Unauthorized", 401))
        val vm = viewModel()

        vm.fill("kate_01", "secret1")
        vm.onAction(LoginAction.OnSignIn)

        assertEquals(LoginEvent.ShowError(Res.string.login_error_credentials), vm.events.first())
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun lockedAccount_showsLockedError() = runTest {
        auth.signInResult = Result.failure(ApiException("Locked", 423))
        val vm = viewModel()

        vm.fill("kate_01", "secret1")
        vm.onAction(LoginAction.OnSignIn)

        assertEquals(LoginEvent.ShowError(Res.string.login_error_locked), vm.events.first())
    }

    @Test
    fun networkFailure_showsNetworkError() = runTest {
        auth.signInResult = Result.failure(IllegalStateException("No internet"))
        val vm = viewModel()

        vm.fill("kate_01", "secret1")
        vm.onAction(LoginAction.OnSignIn)

        assertEquals(LoginEvent.ShowError(Res.string.login_error_network), vm.events.first())
    }
}
