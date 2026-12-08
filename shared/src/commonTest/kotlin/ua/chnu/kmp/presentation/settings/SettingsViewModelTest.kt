package ua.chnu.kmp.presentation.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import ua.chnu.kmp.domain.auth.SignOutUseCase
import ua.chnu.kmp.domain.language.change.ChangeLanguageUseCase
import ua.chnu.kmp.domain.settings.model.AppLanguage
import ua.chnu.kmp.domain.settings.model.ThemeMode
import ua.chnu.kmp.domain.settings.model.UserPreferences
import ua.chnu.kmp.testutil.FakeAuthRepository
import ua.chnu.kmp.testutil.FakePreferencesRepository
import ua.chnu.kmp.testutil.MainDispatcherTest

class SettingsViewModelTest : MainDispatcherTest() {

    private val preferences = FakePreferencesRepository(UserPreferences(onboardingCompleted = true))
    private val auth = FakeAuthRepository().apply { signedIn = true }

    private fun viewModel() = SettingsViewModel(
        preferencesRepository = preferences,
        changeLanguageUseCase = ChangeLanguageUseCase(preferences),
        signOutUseCase = SignOutUseCase(auth),
    )

    @Test
    fun changes_areSavedToPreferences() {
        val vm = viewModel()

        vm.onLanguageSelected(AppLanguage.ENGLISH)
        vm.onThemeSelected(ThemeMode.DARK)
        vm.onNotificationsChanged(false)

        assertEquals(
            UserPreferences(
                language = AppLanguage.ENGLISH,
                themeMode = ThemeMode.DARK,
                notificationsEnabled = false,
                onboardingCompleted = true,
            ),
            vm.preferences.value,
        )
    }

    @Test
    fun showOnboardingAgain_resetsFlag() {
        val vm = viewModel()

        vm.onShowOnboardingAgain()

        assertFalse(vm.preferences.value.onboardingCompleted)
    }

    @Test
    fun signOut_callsRepository_thenCallback() {
        val vm = viewModel()
        var callbackCalled = false

        vm.onSignOut { callbackCalled = true }

        assertEquals(1, auth.signOutCalls)
        assertFalse(auth.signedIn)
        assertTrue(callbackCalled)
    }
}
