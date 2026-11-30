package ua.chnu.kmp.di

import com.russhwolf.settings.Settings
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import ua.chnu.kmp.data.auth.AuthApi
import ua.chnu.kmp.data.auth.AuthRepositoryImpl
import ua.chnu.kmp.data.auth.SessionEvents
import ua.chnu.kmp.data.auth.SessionStorage
import ua.chnu.kmp.data.auth.createKSafe
import ua.chnu.kmp.data.cart.InMemoryCartRepository
import ua.chnu.kmp.data.catalog.LocalProductRepository
import ua.chnu.kmp.data.common.createHttpClient
import ua.chnu.kmp.data.products.ProductsApi
import ua.chnu.kmp.data.products.ProductsRepositoryImpl
import ua.chnu.kmp.data.settings.AppPreferencesRepository
import ua.chnu.kmp.domain.auth.AuthRepository
import ua.chnu.kmp.domain.auth.CheckSessionUseCase
import ua.chnu.kmp.domain.auth.ObserveSessionExpiredUseCase
import ua.chnu.kmp.domain.auth.RegisterUseCase
import ua.chnu.kmp.domain.auth.SignInUseCase
import ua.chnu.kmp.domain.auth.SignOutUseCase
import ua.chnu.kmp.domain.auth.login.LoginUseCase
import ua.chnu.kmp.domain.auth.validation.ValidateEmailUseCase
import ua.chnu.kmp.domain.auth.validation.ValidateNewPasswordUseCase
import ua.chnu.kmp.domain.auth.validation.ValidatePasswordUseCase
import ua.chnu.kmp.domain.auth.validation.ValidateUsernameUseCase
import ua.chnu.kmp.domain.cart.CartRepository
import ua.chnu.kmp.domain.catalog.ProductRepository
import ua.chnu.kmp.domain.language.change.ChangeLanguageUseCase
import ua.chnu.kmp.domain.language.obtain.ObtainLanguageUseCase
import ua.chnu.kmp.domain.onboarding.check.CheckOnboardingUseCase
import ua.chnu.kmp.domain.onboarding.complete.CompleteOnboardingUseCase
import ua.chnu.kmp.domain.products.GetProductsPageUseCase
import ua.chnu.kmp.domain.products.ProductsRepository
import ua.chnu.kmp.domain.settings.PreferencesRepository
import ua.chnu.kmp.presentation.RootViewModel
import ua.chnu.kmp.presentation.builder.BuilderViewModel
import ua.chnu.kmp.presentation.cart.CartViewModel
import ua.chnu.kmp.presentation.login.LoginViewModel
import ua.chnu.kmp.presentation.main.MainViewModel
import ua.chnu.kmp.presentation.onboarding.OnboardingViewModel
import ua.chnu.kmp.presentation.products.ProductsViewModel
import ua.chnu.kmp.presentation.register.RegisterViewModel
import ua.chnu.kmp.presentation.settings.SettingsViewModel

val networkModule = module {
    single { createHttpClient(get(), get()) }
}
val domainModule = module {
    factoryOf(::CompleteOnboardingUseCase)
    factoryOf(::CheckOnboardingUseCase)
    factoryOf(::ValidateUsernameUseCase)
    factoryOf(::ValidatePasswordUseCase)
    factoryOf(::ValidateEmailUseCase)
    factoryOf(::ValidateNewPasswordUseCase)
    factoryOf(::LoginUseCase)
    factoryOf(::RegisterUseCase)
    factoryOf(::SignInUseCase)
    factoryOf(::CheckSessionUseCase)
    factoryOf(::SignOutUseCase)
    factoryOf(::ObserveSessionExpiredUseCase)
    factoryOf(::GetProductsPageUseCase)
    factoryOf(::ChangeLanguageUseCase)
    factoryOf(::ObtainLanguageUseCase)
}

val dataModule = module {
    single<Settings> { Settings() }
    singleOf(::AppPreferencesRepository) { bind<PreferencesRepository>() }
    singleOf(::LocalProductRepository) { bind<ProductRepository>() }
    singleOf(::InMemoryCartRepository) { bind<CartRepository>() }
    single { createKSafe() }
    singleOf(::SessionEvents)
    singleOf(::SessionStorage)
    singleOf(::AuthApi)
    singleOf(::ProductsApi)
    singleOf(::AuthRepositoryImpl) { bind<AuthRepository>() }
    singleOf(::ProductsRepositoryImpl) { bind<ProductsRepository>() }
}

val appModule = module {
    includes(networkModule, domainModule, dataModule)
    viewModelOf(::RootViewModel)
    viewModelOf(::MainViewModel)
    viewModelOf(::OnboardingViewModel)
    viewModelOf(::LoginViewModel)
    viewModelOf(::RegisterViewModel)
    viewModelOf(::ProductsViewModel)
    viewModelOf(::BuilderViewModel)
    viewModelOf(::CartViewModel)
    viewModelOf(::SettingsViewModel)
}
