package id.gulamacro.plugins.triggers

import id.gulamacro.core.model.TriggerConfig

/** The configs whose params hold all of [expected]; typed names may carry stray spaces. */
fun Set<TriggerConfig>.matching(expected: Map<String, String>): List<TriggerConfig> =
    filter { config -> expected.all { (key, value) -> config.params[key]?.trim() == value.trim() } }
