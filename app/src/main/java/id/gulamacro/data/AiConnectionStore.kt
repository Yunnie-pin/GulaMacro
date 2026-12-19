package id.gulamacro.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.ProviderException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface TextCipher {
    fun encrypt(text: String): ByteArray

    /** @throws GeneralSecurityException when [bytes] cannot be decrypted. */
    fun decrypt(bytes: ByteArray): String
}

/** The user's own AI service with its key. Only its encrypted form is written to [file]. */
class AiConnectionStore(private val file: File, private val cipher: TextCipher) {

    private val saved = MutableStateFlow(file.exists())
    val hasConnection: StateFlow<Boolean> = saved.asStateFlow()

    /** Returns false when the phone cannot protect the key; nothing is saved then. */
    fun save(connection: AiConnection): Boolean = try {
        file.writeAtomically(cipher.encrypt(StorageJson.encodeToString(AiConnection.serializer(), connection)))
        saved.value = true
        true
    } catch (e: GeneralSecurityException) {
        false
    } catch (e: IOException) {
        false
    }

    /** Slow: call off the main thread. */
    fun read(): AiConnection? = try {
        StorageJson.decodeFromString(AiConnection.serializer(), cipher.decrypt(file.readBytes()))
    } catch (e: GeneralSecurityException) {
        null
    } catch (e: IOException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }

    fun delete() {
        file.delete()
        saved.value = false
    }
}

/** Encrypts with a key that never leaves Android Keystore. The random start value goes in front of the result. */
class KeystoreCipher : TextCipher {

    override fun encrypt(text: String): ByteArray = checkingProvider {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, secretKey()) }
        cipher.iv + cipher.doFinal(text.toByteArray())
    }

    override fun decrypt(bytes: ByteArray): String = checkingProvider {
        if (bytes.size <= IV_BYTES) throw GeneralSecurityException("Too short")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(TAG_BITS, bytes, 0, IV_BYTES))
        String(cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES))
    }

    /** Android Keystore reports broken hardware with an unchecked exception. */
    private fun <T> checkingProvider(block: () -> T): T = try {
        block()
    } catch (e: ProviderException) {
        throw GeneralSecurityException(e)
    }

    private fun secretKey(): SecretKey {
        val store = KeyStore.getInstance(PROVIDER).apply { load(null) }
        return store.getKey(ALIAS, null) as SecretKey? ?: createKey()
    }

    private fun createKey(): SecretKey {
        val spec = KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER).apply { init(spec) }.generateKey()
    }

    private companion object {
        const val PROVIDER = "AndroidKeyStore"
        const val ALIAS = "ai-connection"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
    }
}
