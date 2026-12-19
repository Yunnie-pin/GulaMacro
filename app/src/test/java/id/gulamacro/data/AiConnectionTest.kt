package id.gulamacro.data

import java.io.File
import java.security.GeneralSecurityException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AiConnectionTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val file: File get() = File(folder.root, "connection")
    private val openAi = AiConnection(AiProvider.OPENAI, AiProvider.OPENAI.address, "some-model", "sk-secret")
    private val atHome = AiConnection(AiProvider.CUSTOM, "http://192.168.1.5:11434/v1", "llama", "")

    private object Reversed : TextCipher {
        override fun encrypt(text: String) = text.reversed().toByteArray()
        override fun decrypt(bytes: ByteArray): String =
            String(bytes).reversed().also { if (!it.startsWith("{")) throw GeneralSecurityException() }
    }

    private object Broken : TextCipher {
        override fun encrypt(text: String) = throw GeneralSecurityException()
        override fun decrypt(bytes: ByteArray) = throw GeneralSecurityException()
    }

    @Test
    fun `the connection is written encrypted and read back`() {
        assertTrue(AiConnectionStore(file, Reversed).save(openAi))

        assertFalse("sk-secret" in file.readText())
        val reopened = AiConnectionStore(file, Reversed)
        assertEquals(openAi, reopened.read())
        assertTrue(reopened.hasConnection.value)
    }

    @Test
    fun `removing the connection deletes the file`() {
        val store = AiConnectionStore(file, Reversed).apply { save(openAi) }

        store.delete()

        assertFalse(file.exists() || store.hasConnection.value)
        assertEquals(null, store.read())
    }

    @Test
    fun `a key that cannot be protected is not saved`() {
        val store = AiConnectionStore(file, Broken)

        assertFalse(store.save(openAi))
        assertFalse(file.exists() || store.hasConnection.value)
    }

    @Test
    fun `an unreadable file reads as none`() = listOf("broken", Reversed.encrypt("{}").decodeToString()).forEach {
        file.writeText(it)

        assertEquals(null, AiConnectionStore(file, Reversed).read())
    }

    @Test
    fun `the key never shows up in a log`() = assertFalse("sk-secret" in "$openAi")

    @Test
    fun `a service needs a key and a model, a server at home only a model`() {
        assertTrue(openAi.isComplete && atHome.isComplete)
        listOf(openAi.copy(key = ""), openAi.copy(key = "a\nb"), openAi.copy(model = ""), atHome.copy(address = ""), atHome.copy(key = "é"))
            .forEach { assertFalse("$it", it.isComplete) }
    }

    @Test
    fun `plain http is only for servers at home`() {
        listOf("https://example.com/v1", "http://localhost:1234/v1", "http://10.0.0.2", "http://172.20.1.1:8080", "http://pc.local/v1")
            .forEach { assertTrue(it, AiConnection.isSafeAddress(it)) }
        listOf("http://example.com/v1", "http://10.example.com", "http://172.40.1.1", "ftp://10.0.0.2", "example.com", "https://", "http://a b")
            .forEach { assertFalse(it, AiConnection.isSafeAddress(it)) }
    }

    @Test
    fun `every ready-made service has a safe address and a place to get a key`() =
        AiProvider.entries.filter { it != AiProvider.CUSTOM }.forEach {
            assertTrue(it.name, it.address.startsWith("https://") && AiConnection.isSafeAddress(it.address) && it.website.isNotEmpty())
        }
}
