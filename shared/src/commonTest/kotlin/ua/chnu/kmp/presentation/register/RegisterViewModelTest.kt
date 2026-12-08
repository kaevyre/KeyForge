package ua.chnu.kmp.presentation.register

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import ua.chnu.kmp.domain.auth.RegisterUseCase
import ua.chnu.kmp.domain.auth.validation.ValidateEmailUseCase
import ua.chnu.kmp.domain.auth.validation.ValidateNewPasswordUseCase
import ua.chnu.kmp.domain.auth.validation.ValidateUsernameUseCase
import ua.chnu.kmp.domain.common.ApiException
import ua.chnu.kmp.resources.Res
import ua.chnu.kmp.resources.error_email_invalid
import ua.chnu.kmp.resources.error_register_password_invalid
import ua.chnu.kmp.resources.error_username_register_invalid
import ua.chnu.kmp.resources.login_error_network
import ua.chnu.kmp.resources.register_error_rejected
import ua.chnu.kmp.testutil.FakeAuthRepository
import ua.chnu.kmp.testutil.MainDispatcherTest

class RegisterViewModelTest : MainDispatcherTest() {

    private val auth = FakeAuthRepository()

    private fun viewModel() = RegisterViewModel(
        validateUsername = ValidateUsernameUseCase(),
        validateEmail = ValidateEmailUseCase(),
        validateNewPassword = ValidateNewPasswordUseCase(),
        registerUseCase = RegisterUseCase(auth),
    )

    private fun RegisterViewModel.fill(username: String, email: String, password: String) {
        onAction(RegisterAction.OnUsernameChange(username))
        onAction(RegisterAction.OnEmailChange(email))
        onAction(RegisterAction.OnPasswordChange(password))
    }

    @Test
    fun invalidInput_showsAllFieldErrors_andDoesNotCallApi() {
        val vm = viewModel()

        vm.fill("a", "not-an-email", "weak")
        vm.onAction(RegisterAction.OnRegister)

        with(vm.state.value) {
            assertEquals(Res.string.error_username_register_invalid, usernameError)
            assertEquals(Res.string.error_email_invalid, emailError)
            assertEquals(Res.string.error_register_password_invalid, passwordError)
            assertFalse(isRegistered)
        }
        assertTrue(auth.registerCalls.isEmpty())
    }

    @Test
    fun validInput_registers() {
        val vm = viewModel()

        vm.fill("kate_01", "kate@chnu.edu.ua", "Secret123")
        vm.onAction(RegisterAction.OnRegister)

        assertEquals(listOf(Triple("kate_01", "kate@chnu.edu.ua", "Secret123")), auth.registerCalls)
        assertTrue(vm.state.value.isRegistered)
        assertFalse(vm.state.value.isLoading)
        assertNull(vm.state.value.formError)
    }

    @Test
    fun conflict_showsRejectedError() {
        auth.registerResult = Result.failure(ApiException("User exists", 409))
        val vm = viewModel()

        vm.fill("kate_01", "kate@chnu.edu.ua", "Secret123")
        vm.onAction(RegisterAction.OnRegister)

        assertEquals(Res.string.register_error_rejected, vm.state.value.formError)
        assertFalse(vm.state.value.isRegistered)
    }

    @Test
    fun serverError_showsNetworkError_andTypingClearsIt() {
        auth.registerResult = Result.failure(ApiException("Server error", 500))
        val vm = viewModel()
        vm.fill("kate_01", "kate@chnu.edu.ua", "Secret123")
        vm.onAction(RegisterAction.OnRegister)
        assertEquals(Res.string.login_error_network, vm.state.value.formError)

        vm.onAction(RegisterAction.OnEmailChange("other@chnu.edu.ua"))

        assertNull(vm.state.value.formError)
    }
}
