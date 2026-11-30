package ua.chnu.kmp.presentation.register

sealed class RegisterAction {
    data class OnUsernameChange(val username: String) : RegisterAction()
    data class OnEmailChange(val email: String) : RegisterAction()
    data class OnPasswordChange(val password: String) : RegisterAction()
    data object OnRegister : RegisterAction()
}
