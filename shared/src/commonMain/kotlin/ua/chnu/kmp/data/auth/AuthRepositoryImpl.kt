package ua.chnu.kmp.data.auth

import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withTimeoutOrNull
import ua.chnu.kmp.data.common.NetworkResult
import ua.chnu.kmp.domain.auth.AuthRepository
import ua.chnu.kmp.domain.common.ApiException

internal class AuthRepositoryImpl(
    private val api: AuthApi,
    private val session: SessionStorage,
    sessionEvents: SessionEvents,
) : AuthRepository {

    private val logger = Logger.withTag("AuthRepository")

    override val sessionExpired: Flow<Unit> = sessionEvents.expired

    override fun isSignedIn(): Boolean = session.isSignedIn

    override suspend fun signIn(usernameOrEmail: String, password: String): Result<Unit> =
        when (val result = api.login(usernameOrEmail, password)) {
            is NetworkResult.Success -> {
                val (tokens, refreshToken) = result.data
                session.save(tokens.accessToken, refreshToken, tokens.expiresInSeconds)
                api.resetCachedTokens()
                Result.success(Unit)
            }
            is NetworkResult.Failure -> Result.failure(ApiException(result.errorMessage, result.code))
        }

    override suspend fun register(username: String, email: String, password: String): Result<Unit> =
        when (val result = api.register(username, email, password)) {
            is NetworkResult.Success -> Result.success(Unit)
            is NetworkResult.Failure -> Result.failure(ApiException(result.errorMessage, result.code))
        }

    override suspend fun signOut() {
        session.refreshToken?.let { refreshToken ->
            val revoked = withTimeoutOrNull(REVOKE_TIMEOUT_MS) { api.revoke(refreshToken) }
            logger.d { "Revoke on server: ${revoked ?: "timeout"}" }
        }
        session.clear()
        api.resetCachedTokens()
    }

    private companion object {
        const val REVOKE_TIMEOUT_MS = 3_000L
    }
}
