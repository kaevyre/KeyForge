package ua.chnu.kmp.data.common

import co.touchlab.kermit.Logger as KermitLogger
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import ua.chnu.kmp.data.auth.AuthResponseDto
import ua.chnu.kmp.data.auth.REFRESH_COOKIE
import ua.chnu.kmp.data.auth.SessionEvents
import ua.chnu.kmp.data.auth.SessionStorage
import ua.chnu.kmp.data.auth.refreshTokenCookie

private val log = KermitLogger.withTag("Auth")

internal fun createHttpClient(session: SessionStorage, sessionEvents: SessionEvents): HttpClient =
    HttpClient {
        install(HttpTimeout) {
            connectTimeoutMillis = 10_000
            requestTimeoutMillis = 15_000
        }
        install(Logging) {
            level = LogLevel.HEADERS
            sanitizeHeader { it == HttpHeaders.Authorization || it == HttpHeaders.Cookie || it == HttpHeaders.SetCookie }
            logger = object : Logger {
                private val httpLog = KermitLogger.withTag("Ktor")
                override fun log(message: String) {
                    httpLog.d { message }
                }
            }
        }
        install(ContentNegotiation) {
            json(Json {
                prettyPrint = true
                isLenient = true
                ignoreUnknownKeys = true
            })
        }
        install(Auth) {
            bearer {
                loadTokens { session.toBearerTokens() }
                refreshTokens { refreshSession(session, sessionEvents) }
                sendWithoutRequest { true }
            }
        }
    }

private fun SessionStorage.toBearerTokens(): BearerTokens? {
    val access = accessToken ?: return null
    return BearerTokens(access, refreshToken)
}

private suspend fun io.ktor.client.plugins.auth.providers.RefreshTokensParams.refreshSession(
    session: SessionStorage,
    sessionEvents: SessionEvents,
): BearerTokens? {
    val refreshToken = session.refreshToken
    if (refreshToken == null) {
        log.w { "No refresh token, session is over" }
        session.clear()
        sessionEvents.expire()
        return null
    }

    val response: HttpResponse = try {
        client.post("${ApiConfig.baseUrl}/auth/refresh-token") {
            markAsRefreshTokenRequest()
            header(HttpHeaders.Cookie, "$REFRESH_COOKIE=$refreshToken")
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        log.w { "Refresh failed, no network: ${e.message}" }
        return null
    }

    if (response.status == HttpStatusCode.Unauthorized || response.status == HttpStatusCode.Forbidden) {
        log.i { "Refresh token rejected (${response.status.value}), session is over" }
        session.clear()
        sessionEvents.expire()
        return null
    }
    if (!response.status.isSuccess()) return null

    val tokens = response.body<AuthResponseDto>()
    session.save(tokens.accessToken, response.refreshTokenCookie() ?: refreshToken, tokens.expiresInSeconds)
    log.i { "Access token refreshed" }
    return session.toBearerTokens()
}
