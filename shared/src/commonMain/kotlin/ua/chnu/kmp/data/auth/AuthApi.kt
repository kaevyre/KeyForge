package ua.chnu.kmp.data.auth

import io.ktor.client.HttpClient
import io.ktor.client.plugins.auth.AuthCircuitBreaker
import io.ktor.client.plugins.auth.authProvider
import io.ktor.client.plugins.auth.providers.BearerAuthProvider
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import ua.chnu.kmp.data.common.ApiConfig
import ua.chnu.kmp.data.common.NetworkResult
import ua.chnu.kmp.data.common.handleResponse
import ua.chnu.kmp.data.common.map
import ua.chnu.kmp.data.common.safeRequest

@Serializable
internal data class LoginRequestDto(
    val usernameOrEmail: String,
    val password: String,
)

@Serializable
internal data class RegisterRequestDto(
    val username: String,
    val email: String,
    val password: String,
)

@Serializable
internal data class RevokeRequestDto(
    val token: String,
)

@Serializable
internal data class AuthResponseDto(
    val accessToken: String,
    val tokenType: String = "Bearer",
    val expiresInSeconds: Int = 0,
)

internal data class AuthSession(
    val tokens: AuthResponseDto,
    val refreshToken: String?,
)

internal const val REFRESH_COOKIE = "refreshToken"

internal fun HttpResponse.refreshTokenCookie(): String? =
    headers.getAll(HttpHeaders.SetCookie)?.firstNotNullOfOrNull { header ->
        val pair = header.substringBefore(';').trim()
        if (pair.startsWith("$REFRESH_COOKIE=")) pair.substringAfter('=').ifEmpty { null } else null
    }

internal class AuthApi(private val client: HttpClient) {

    suspend fun login(usernameOrEmail: String, password: String): NetworkResult<AuthSession> =
        try {
            val response = client.post("${ApiConfig.baseUrl}/auth/login") {
                contentType(ContentType.Application.Json)
                setBody(LoginRequestDto(usernameOrEmail, password))
                attributes.put(AuthCircuitBreaker, Unit)
            }
            response.handleResponse<AuthResponseDto>().map { AuthSession(it, response.refreshTokenCookie()) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            NetworkResult.Failure("Network error: ${e.message}")
        }

    suspend fun register(username: String, email: String, password: String): NetworkResult<Unit> =
        client.safeRequest<Unit> {
            post("${ApiConfig.baseUrl}/auth/register") {
                contentType(ContentType.Application.Json)
                setBody(RegisterRequestDto(username, email, password))
                attributes.put(AuthCircuitBreaker, Unit)
            }
        }

    suspend fun revoke(refreshToken: String): NetworkResult<Unit> =
        client.safeRequest<Unit> {
            post("${ApiConfig.baseUrl}/auth/revoke-token") {
                contentType(ContentType.Application.Json)
                setBody(RevokeRequestDto(refreshToken))
                attributes.put(AuthCircuitBreaker, Unit)
            }
        }

    fun resetCachedTokens() {
        client.authProvider<BearerAuthProvider>()?.clearToken()
    }
}
