package ua.chnu.kmp.presentation.register

import androidx.compose.runtime.Immutable
import org.jetbrains.compose.resources.StringResource

@Immutable
internal data class RegisterState(
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val usernameError: StringResource? = null,
    val emailError: StringResource? = null,
    val passwordError: StringResource? = null,
    val formError: StringResource? = null,
    val isLoading: Boolean = false,
    val isRegistered: Boolean = false,
)
