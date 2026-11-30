package ua.chnu.kmp.presentation.login

import org.jetbrains.compose.resources.StringResource

sealed class LoginEvent {
    data object NavigateToMain : LoginEvent()
    data class ShowError(val message: StringResource) : LoginEvent()
}
