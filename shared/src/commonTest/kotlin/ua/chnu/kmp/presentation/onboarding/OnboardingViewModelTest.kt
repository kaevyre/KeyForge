package ua.chnu.kmp.presentation.onboarding

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import ua.chnu.kmp.domain.language.change.ChangeLanguageUseCase
import ua.chnu.kmp.domain.language.obtain.ObtainLanguageUseCase
import ua.chnu.kmp.domain.onboarding.complete.CompleteOnboardingUseCase
import ua.chnu.kmp.domain.settings.model.AppLanguage
import ua.chnu.kmp.domain.settings.model.UserPreferences
import ua.chnu.kmp.testutil.FakePreferencesRepository
import ua.chnu.kmp.testutil.MainDispatcherTest

class OnboardingViewModelTest : MainDispatcherTest() {

    private val preferences = FakePreferencesRepository(UserPreferences(language = AppLanguage.UKRAINIAN))

    private fun viewModel() = OnboardingViewModel(
        completeOnboardingUseCase = CompleteOnboardingUseCase(preferences),
        changeLanguageUseCase = ChangeLanguageUseCase(preferences),
        obtainLanguageUseCase = ObtainLanguageUseCase(preferences),
    )

    @Test
    fun init_readsSavedLanguage() {
        assertEquals(AppLanguage.UKRAINIAN, viewModel().state.value.language)
    }

    @Test
    fun pageChange_updatesCurrentPage() {
        val vm = viewModel()

        vm.onAction(OnboardingAction.OnPageChanged(2))

        assertEquals(2, vm.state.value.currentPage)
    }

    @Test
    fun languageSelected_savesItAndStateFollows() {
        val vm = viewModel()

        vm.onAction(OnboardingAction.OnLanguageSelected(AppLanguage.ENGLISH))

        assertEquals(AppLanguage.ENGLISH, preferences.preferences.value.language)
        assertEquals(AppLanguage.ENGLISH, vm.state.value.language)
    }

    @Test
    fun finish_marksOnboardingCompleted_andNavigatesToLogin() = runTest {
        val vm = viewModel()

        vm.onAction(OnboardingAction.OnFinish)

        assertTrue(preferences.preferences.value.onboardingCompleted)
        assertEquals(OnboardingEvent.NavigateToLogin, vm.events.first())
    }
}
