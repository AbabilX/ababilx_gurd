package com.ababilx.guard.profile

/** Checks what the person types on the profile step. Pure, so it is tested off the phone. */
object ProfileRules {

    private const val MIN_AGE = 5
    private const val MAX_AGE = 120
    private const val MAX_NAME = 40
    private val ageText = Regex("^[0-9]{1,3}$")
    // Direction overrides and zero-width characters can disguise a name; drop them.
    private val hidden = Regex("[\\u200B-\\u200F\\u202A-\\u202E\\u2066-\\u2069\\uFEFF]")

    /** The age as a number, or null when it is missing or not a sensible age. */
    fun age(input: String): Int? {
        val text = input.trim()
        if (!ageText.matches(text)) return null
        return text.toInt().takeIf { it in MIN_AGE..MAX_AGE }
    }

    fun name(input: String): String =
        input.replace(hidden, "").trim().replace(Regex("\\s+"), " ").take(MAX_NAME).trim()

    fun greeting(timeOfDay: String, fullName: String): String {
        val first = fullName.trim().substringBefore(' ')
        return if (first.isEmpty()) timeOfDay else "$timeOfDay, $first"
    }
}
