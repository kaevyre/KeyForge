package ua.chnu.kmp.domain.auth

class CheckSessionUseCase(
    private val repository: AuthRepository,
) {
    operator fun invoke(): Boolean = repository.isSignedIn()
}
