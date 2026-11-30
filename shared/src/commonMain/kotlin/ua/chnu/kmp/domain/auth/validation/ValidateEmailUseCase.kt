package ua.chnu.kmp.domain.auth.validation

private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

internal class ValidateEmailUseCase {

    operator fun invoke(email: String): Boolean {
        return EMAIL_REGEX.matches(email)
    }
}
