package id.gulamacro.ui.catalog

import org.junit.Assert.assertEquals
import org.junit.Test

class AiChatAppsTest {

    @Test
    fun `only installed AI chat apps come first`() {
        val installed = setOf("com.whatsapp", "com.anthropic.claude", "com.openai.chatgpt")

        assertEquals(listOf("com.openai.chatgpt", "com.anthropic.claude"), firstToShareWith { it in installed })
    }

    @Test
    fun `no more than Android shows`() = assertEquals(2, firstToShareWith { true }.size)

    @Test
    fun `none without an AI chat app`() = assertEquals(emptyList<String>(), firstToShareWith { false })
}
