package ua.chnu.kmp.domain.auth

class SignInUseCase(
    private val repository: AuthRepository,
) {
    suspend operator fun invoke(usernameOrEmail: String, password: String): Result<Unit> =
        repository.signIn(usernameOrEmail.trim(), password)
}
