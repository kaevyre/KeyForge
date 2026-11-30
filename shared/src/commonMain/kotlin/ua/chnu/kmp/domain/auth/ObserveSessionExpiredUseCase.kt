package ua.chnu.kmp.domain.auth

import kotlinx.coroutines.flow.Flow

class ObserveSessionExpiredUseCase(
    private val repository: AuthRepository,
) {
    operator fun invoke(): Flow<Unit> = repository.sessionExpired
}
