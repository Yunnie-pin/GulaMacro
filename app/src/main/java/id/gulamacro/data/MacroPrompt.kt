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

/** Asks why a macro failed. [macro] is its text, [run] what the log says about the run. */
fun whyPrompt(macro: String, run: String, language: String): String =
    "GulaMacro is an Android app that runs macros: a trigger starts a list of actions, if the constraints allow it. This is one " +
        "macro, and how its run went:\n\n$macro\n\n$run\n\nThe last step is the one that failed. Stand-ins such as PRIVATE1 hide " +
        "private values and are not the cause. Explain in $language, in at most five short sentences of plain text for someone " +
        "who is not a programmer, what most likely went wrong and what to change in the macro or in the phone's settings. " +
        "Say so if the cause is not certain."
