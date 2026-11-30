package ua.chnu.kmp.domain.auth.validation

private val NEW_PASSWORD_REGEX = Regex("""^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)\S{8,}$""")

internal class ValidateNewPasswordUseCase {

    operator fun invoke(password: String): Boolean {
        return NEW_PASSWORD_REGEX.matches(password)
    }
}
