package id.unsri.musiwatch.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.serialization.json.Json

internal object TokenStore {
    private const val ALIAS = "musiwatch_token_key"
    private const val KEY = "session"
    private const val IV_BYTES = 12

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return generator.generateKey()
    }

    fun save(context: Context, credentials: Credentials) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
        val payload = Json.encodeToString(credentials).encodeToByteArray()
        val encrypted = Base64.encodeToString(cipher.iv + cipher.doFinal(payload), Base64.NO_WRAP)
        check(prefs(context).edit().putString(KEY, encrypted).commit())
    }

    fun load(context: Context): Credentials? {
        val encoded = prefs(context).getString(KEY, null) ?: return null
        return try {
            val blob = Base64.decode(encoded, Base64.NO_WRAP)
            require(blob.size > IV_BYTES)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, blob, 0, IV_BYTES))
            Json.decodeFromString<Credentials>(cipher.doFinal(blob, IV_BYTES, blob.size - IV_BYTES).decodeToString())
        } catch (_: GeneralSecurityException) {
            clear(context)
            null
        } catch (_: IllegalArgumentException) {
            clear(context)
            null
        }
    }

    fun clear(context: Context) = prefs(context).edit().remove(KEY).apply()

    private fun prefs(context: Context) = context.getSharedPreferences("auth", Context.MODE_PRIVATE)
}
