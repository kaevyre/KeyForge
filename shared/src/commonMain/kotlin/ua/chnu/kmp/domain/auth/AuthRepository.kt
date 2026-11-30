package ua.chnu.kmp.domain.auth

import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val sessionExpired: Flow<Unit>
    suspend fun signIn(usernameOrEmail: String, password: String): Result<Unit>
    suspend fun register(username: String, email: String, password: String): Result<Unit>
    fun isSignedIn(): Boolean
    suspend fun signOut()
}
