package ua.chnu.kmp.presentation.login

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import ua.chnu.kmp.domain.auth.SignInUseCase
import ua.chnu.kmp.domain.auth.login.LoginUseCase
import ua.chnu.kmp.domain.common.ApiException
import ua.chnu.kmp.resources.Res
import ua.chnu.kmp.resources.error_password_invalid
import ua.chnu.kmp.resources.error_username_invalid
import ua.chnu.kmp.resources.login_error_credentials
import ua.chnu.kmp.resources.login_error_locked
import ua.chnu.kmp.resources.login_error_network

@Stable
class LoginViewModel internal constructor(
    private val loginUseCase: LoginUseCase,
    private val signInUseCase: SignInUseCase,
) : ViewModel() {

    private val logger = Logger.withTag("Login")

    private val _state = MutableStateFlow(LoginState())
    internal val state: StateFlow<LoginState> = _state.asStateFlow()

    private val _events = Channel<LoginEvent>(capacity = Channel.BUFFERED)
    val events: Flow<LoginEvent> = _events.receiveAsFlow()

    fun onAction(action: LoginAction) {
        when (action) {
            is LoginAction.OnUsernameChange -> changeUsername(action.username)
            is LoginAction.OnPasswordChange -> changePassword(action.password)
            LoginAction.OnSignIn -> login()
        }
    }

    private fun changeUsername(username: String) {
        _state.update { it.copy(username = username, usernameError = null) }
    }

    private fun changePassword(password: String) {
        _state.update { it.copy(password = password, passwordError = null) }
    }

    private fun login() {
        if (_state.value.isLoading) return

        val username = _state.value.username
        val password = _state.value.password
        val result = loginUseCase(username, password)
        _state.update {
            it.copy(
                usernameError = if (result.isUsernameValid) null else Res.string.error_username_invalid,
                passwordError = if (result.isPasswordValid) null else Res.string.error_password_invalid,
            )
        }
        if (!result.isSuccess) return

        _state.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            signInUseCase(username, password)
                .onSuccess {
                    logger.i { "Signed in as $username" }
                    _state.update { it.copy(isLoading = false) }
                    _events.trySend(LoginEvent.NavigateToMain)
                }
                .onFailure { error ->
                    logger.w { "Sign in failed: ${error.message}" }
                    _state.update { it.copy(isLoading = false) }
                    _events.trySend(LoginEvent.ShowError(error.toFormError()))
                }
        }
    }

    private fun Throwable.toFormError(): StringResource = when ((this as? ApiException)?.statusCode) {
        401 -> Res.string.login_error_credentials
        403, 423 -> Res.string.login_error_locked
        else -> Res.string.login_error_network
    }
}
