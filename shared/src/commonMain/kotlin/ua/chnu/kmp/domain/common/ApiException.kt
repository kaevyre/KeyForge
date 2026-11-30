package ua.chnu.kmp.domain.common

class ApiException(
    message: String,
    val statusCode: Int? = null,
) : Exception(message) {
    val isUnauthorized: Boolean get() = statusCode == 401
}
