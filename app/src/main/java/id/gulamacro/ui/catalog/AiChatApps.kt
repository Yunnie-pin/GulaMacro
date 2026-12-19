package id.gulamacro.ui.catalog

private val aiChatApps = listOf(
    "com.openai.chatgpt",
    "com.anthropic.claude",
    "com.google.android.apps.bard",
    "com.microsoft.copilot",
    "com.deepseek.chat",
    "ai.perplexity.app.android",
    "ai.x.grok",
)

/** Android shows at most two apps ahead of the others in its share menu. */
private const val MAX_FIRST = 2

/** Packages of the AI chat apps to show first, out of those that [canReceive] the text. */
internal fun firstToShareWith(canReceive: (String) -> Boolean): List<String> = aiChatApps.filter(canReceive).take(MAX_FIRST)
