package ua.chnu.kmp.presentation.register

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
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

@Stable
class RegisterViewModel internal constructor(
    private val validateUsername: ValidateUsernameUseCase,
    private val validateEmail: ValidateEmailUseCase,
    private val validateNewPassword: ValidateNewPasswordUseCase,
    private val registerUseCase: RegisterUseCase,
) : ViewModel() {

    private val logger = Logger.withTag("Register")

    private val _state = MutableStateFlow(RegisterState())
    internal val state: StateFlow<RegisterState> = _state.asStateFlow()

    fun onAction(action: RegisterAction) {
        when (action) {
            is RegisterAction.OnUsernameChange -> _state.update { it.copy(username = action.username, usernameError = null, formError = null) }
            is RegisterAction.OnEmailChange -> _state.update { it.copy(email = action.email, emailError = null, formError = null) }
            is RegisterAction.OnPasswordChange -> _state.update { it.copy(password = action.password, passwordError = null, formError = null) }
            RegisterAction.OnRegister -> register()
        }
    }

    private fun register() {
        val current = _state.value
        if (current.isLoading) return

        val usernameValid = validateUsername(current.username)
        val emailValid = validateEmail(current.email)
        val passwordValid = validateNewPassword(current.password)
        _state.update {
            it.copy(
                usernameError = if (usernameValid) null else Res.string.error_username_register_invalid,
                emailError = if (emailValid) null else Res.string.error_email_invalid,
                passwordError = if (passwordValid) null else Res.string.error_register_password_invalid,
                formError = null,
            )
        }
        if (!usernameValid || !emailValid || !passwordValid) return

        _state.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            registerUseCase(current.username, current.email, current.password)
                .onSuccess {
                    logger.i { "Registered ${current.username}" }
                    _state.update { it.copy(isLoading = false, isRegistered = true) }
                }
                .onFailure { error ->
                    logger.w { "Registration failed: ${error.message}" }
                    _state.update { it.copy(isLoading = false, formError = error.toFormError()) }
                }
        }
    }

    private fun Throwable.toFormError(): StringResource = when ((this as? ApiException)?.statusCode) {
        400, 409, 422 -> Res.string.register_error_rejected
        else -> Res.string.login_error_network
    }
}
