package id.unsri.musiwatch.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.unsri.musiwatch.net.BASE_URL
import id.unsri.musiwatch.net.buildClient
import id.unsri.musiwatch.sync.requestSyncNow
import java.io.IOException
import java.security.GeneralSecurityException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

data class LoginState(val busy: Boolean = false, val error: String? = null)

class AuthViewModel(private val application: Application) : AndroidViewModel(application) {
    val session = AuthSession.state
    private val _login = MutableStateFlow(LoginState())
    val login = _login.asStateFlow()
    private val client = buildClient(withRetry = false)
    private val json = Json { ignoreUnknownKeys = true }

    init {
        viewModelScope.launch(Dispatchers.IO) { AuthSession.load(application) }
    }

    fun signIn(username: String, password: String) {
        if (_login.value.busy || username.isBlank() || password.isEmpty()) return
        _login.value = LoginState(busy = true)
        viewModelScope.launch {
            val error = try {
                withContext(Dispatchers.IO) { login(username.trim(), password) }
            } catch (_: IOException) {
                "Tidak dapat menghubungi API lewat HTTPS."
            } catch (_: SerializationException) {
                "Respons login tidak valid."
            } catch (_: GeneralSecurityException) {
                "Penyimpanan token gagal."
            } catch (_: IllegalStateException) {
                "Penyimpanan token gagal."
            }
            _login.value = LoginState(error = error)
            if (error == null) requestSyncNow(application, afterSignIn = true)
        }
    }

    fun signOut() = AuthSession.signOut(application)

    private fun login(username: String, password: String): String? {
        val body = json.encodeToString(LoginRequest(username, password))
            .toRequestBody("application/json".toMediaType())
        val request = Request.Builder().url("$BASE_URL/v1/auth/login").post(body).build()
        client.newCall(request).execute().use { response ->
            if (response.code == 401) return "Nama pengguna atau kata sandi salah."
            if (!response.isSuccessful) return "Login gagal (HTTP ${response.code})."
            val credentials = json.decodeFromString<Credentials>(response.body!!.string())
            if (credentials.accessToken.isBlank() || credentials.userId.isBlank()) return "Respons login tidak valid."
            AuthSession.signIn(application, credentials)
        }
        return null
    }
}

@Serializable
private data class LoginRequest(val username: String, val password: String)
