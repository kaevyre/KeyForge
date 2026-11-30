package ua.chnu.kmp.data.common

internal expect fun platformApiBaseUrl(): String

internal object ApiConfig {
    val baseUrl: String = platformApiBaseUrl()
}
