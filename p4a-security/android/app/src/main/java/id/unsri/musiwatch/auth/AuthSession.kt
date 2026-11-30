package id.unsri.musiwatch.auth

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Credentials(
    @SerialName("access_token") val accessToken: String,
    @SerialName("user_id") val userId: String,
)

data class SessionState(val loaded: Boolean = false, val credentials: Credentials? = null)

object AuthSession {
    private val current = MutableStateFlow(SessionState())
    val state = current.asStateFlow()

    @Synchronized
    fun load(context: Context): Credentials? {
        if (!current.value.loaded) {
            current.value = SessionState(loaded = true, credentials = TokenStore.load(context))
        }
        return current.value.credentials
    }

    @Synchronized
    fun signIn(context: Context, credentials: Credentials) {
        TokenStore.save(context, credentials)
        current.value = SessionState(loaded = true, credentials = credentials)
    }

    @Synchronized
    fun reject(context: Context, accessToken: String) {
        if (current.value.credentials?.accessToken == accessToken) signOut(context)
    }

    @Synchronized
    fun signOut(context: Context) {
        TokenStore.clear(context)
        current.value = SessionState(loaded = true)
    }
}
