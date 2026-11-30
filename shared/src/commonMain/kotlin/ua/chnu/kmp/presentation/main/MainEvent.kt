package ua.chnu.kmp.presentation.main

sealed class MainEvent {
    data object NavigateToOnboarding : MainEvent()
    data object NavigateToLogin : MainEvent()
}
