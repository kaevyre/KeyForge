package ua.chnu.kmp.domain.auth

class RegisterUseCase(
    private val repository: AuthRepository,
) {
    suspend operator fun invoke(username: String, email: String, password: String): Result<Unit> =
        repository.register(username.trim(), email.trim(), password)
}
