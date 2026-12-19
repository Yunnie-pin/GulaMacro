package id.gulamacro.data

/** The text that asks any AI chat for a macro in the format [MacroText] reads. [template] is res/raw/macro_prompt.txt. */
class MacroPrompt(private val template: String) {

    /** The request goes in last, so that braces in it are never taken for a placeholder. */
    fun ask(request: String, language: String): String =
        template.replace("{language}", language).replace("{request}", request.trim())

    /** [macro] is the text of the macro as it is now. */
    fun change(macro: String, request: String, language: String): String = ask(
        "Change this macro:\n$macro\n\nChange only what is asked below, and answer with the whole macro. Keep its name, its " +
            "texts and all other parts exactly as they are, also stand-ins such as PRIVATE1, which hide private values.\n\n${request.trim()}",
        language,
    )
}
