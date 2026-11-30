package ua.chnu.kmp.data.auth

import eu.anifantakis.lib.ksafe.KSafe
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

internal class SessionStorage(
    private val ksafe: KSafe,
) {
    val accessToken: String?
        get() = ksafe.getDirect(KEY_ACCESS, "").ifEmpty { null }

    val refreshToken: String?
        get() = ksafe.getDirect(KEY_REFRESH, "").ifEmpty { null }

    val isSignedIn: Boolean
        get() = refreshToken != null || (accessToken != null && !isAccessExpired())

    fun save(accessToken: String, refreshToken: String?, expiresInSeconds: Int) {
        val lifetime = (if (expiresInSeconds > 0) expiresInSeconds else DEFAULT_LIFETIME_SECONDS) - EXPIRY_MARGIN_SECONDS
        ksafe.putDirect(KEY_ACCESS, accessToken)
        ksafe.putDirect(KEY_EXPIRES_AT, (nowMillis() + lifetime.coerceAtLeast(0) * 1000L).toString())
        if (refreshToken != null) ksafe.putDirect(KEY_REFRESH, refreshToken) else ksafe.deleteDirect(KEY_REFRESH)
    }

    fun clear() {
        ksafe.deleteDirect(KEY_ACCESS)
        ksafe.deleteDirect(KEY_REFRESH)
        ksafe.deleteDirect(KEY_EXPIRES_AT)
    }

    private fun isAccessExpired(): Boolean {
        val expiresAt = ksafe.getDirect(KEY_EXPIRES_AT, "").toLongOrNull() ?: return true
        return nowMillis() >= expiresAt
    }

    @OptIn(ExperimentalTime::class)
    private fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

    private companion object {
        const val KEY_ACCESS = "access_token"
        const val KEY_REFRESH = "refresh_token"
        const val KEY_EXPIRES_AT = "access_token_expires_at"
        const val DEFAULT_LIFETIME_SECONDS = 900
        const val EXPIRY_MARGIN_SECONDS = 30
    }
}
