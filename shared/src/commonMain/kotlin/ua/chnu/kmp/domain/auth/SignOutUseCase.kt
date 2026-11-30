package ua.chnu.kmp.domain.auth

class SignOutUseCase(
    private val repository: AuthRepository,
) {
    suspend operator fun invoke() = repository.signOut()
}
