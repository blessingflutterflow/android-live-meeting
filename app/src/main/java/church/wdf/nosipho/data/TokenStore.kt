package church.wdf.nosipho.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Refresh-token storage backed by Android Keystore directly, not
 * androidx.security:security-crypto — Google deprecated that library in 2025
 * over keyset-corruption crashes and pointed apps at Keystore directly
 * (https://developer.android.com/jetpack/androidx/releases/security).
 *
 * The AES key never leaves the secure keystore; only ciphertext touches disk.
 */
class TokenStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("wdf_tokens", Context.MODE_PRIVATE)

    private val signOutEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val signOutSignal: SharedFlow<Unit> = signOutEvents.asSharedFlow()

    fun save(access: String, refresh: String) {
        prefs.edit()
            .putString(KEY_ACCESS, encrypt(access))
            .putString(KEY_REFRESH, encrypt(refresh))
            .apply()
    }

    fun accessToken(): String? = prefs.getString(KEY_ACCESS, null)?.let(::decrypt)
    fun refreshToken(): String? = prefs.getString(KEY_REFRESH, null)?.let(::decrypt)

    fun clear() {
        prefs.edit().remove(KEY_ACCESS).remove(KEY_REFRESH).apply()
    }

    /** Called when a refresh attempt fails outright — the session is dead. */
    suspend fun signalSignedOut() {
        clear()
        signOutEvents.emit(Unit)
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    private fun encrypt(plaintext: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, secretKey()) }
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        // IV is not secret — store it alongside the ciphertext, GCM needs it to decrypt.
        val combined = cipher.iv + ciphertext
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(blob: String): String? = runCatching {
        val combined = Base64.decode(blob, Base64.NO_WRAP)
        val iv = combined.copyOfRange(0, IV_LENGTH_BYTES)
        val ciphertext = combined.copyOfRange(IV_LENGTH_BYTES, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        }
        String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }.getOrNull()

    private companion object {
        const val KEY_ALIAS = "wdf_token_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_LENGTH_BYTES = 12
        const val GCM_TAG_LENGTH_BITS = 128
        const val KEY_ACCESS = "access_enc"
        const val KEY_REFRESH = "refresh_enc"
    }
}
