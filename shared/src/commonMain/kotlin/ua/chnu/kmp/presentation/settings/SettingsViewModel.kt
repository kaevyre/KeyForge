package ua.chnu.kmp.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import ua.chnu.kmp.domain.auth.SignOutUseCase
import ua.chnu.kmp.domain.language.change.ChangeLanguageUseCase
import ua.chnu.kmp.domain.settings.PreferencesRepository
import ua.chnu.kmp.domain.settings.model.AppLanguage
import ua.chnu.kmp.domain.settings.model.ThemeMode
import ua.chnu.kmp.domain.settings.model.UserPreferences

class SettingsViewModel internal constructor(
    private val preferencesRepository: PreferencesRepository,
    private val changeLanguageUseCase: ChangeLanguageUseCase,
    private val signOutUseCase: SignOutUseCase,
) : ViewModel() {

    private val logger = Logger.withTag("Settings")

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences

    fun onLanguageSelected(language: AppLanguage) = changeLanguageUseCase(language)

    fun onThemeSelected(mode: ThemeMode) = preferencesRepository.setThemeMode(mode)

    fun onNotificationsChanged(enabled: Boolean) = preferencesRepository.setNotificationsEnabled(enabled)

    fun onSignOut(onSignedOut: () -> Unit) {
        viewModelScope.launch {
            signOutUseCase()
            logger.i { "User signed out" }
            onSignedOut()
        }
    }

    fun onShowOnboardingAgain() {
        logger.i { "User asked to see onboarding again" }
        preferencesRepository.setOnboardingCompleted(false)
    }
}
