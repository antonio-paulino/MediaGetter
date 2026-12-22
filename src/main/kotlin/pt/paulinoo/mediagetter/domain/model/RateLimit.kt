package pt.paulinoo.mediagetter.domain.model

/** A download speed cap as typed by the user, e.g. "2M" or "500K"; blank means unlimited. */
@JvmInline
value class RateLimit(val text: String) {

    val isValid: Boolean get() = text.isBlank() || PATTERN.matches(text.trim())

    /** The limit to apply, or null when there is none or it makes no sense. */
    val effective: String? get() = text.trim().takeIf { it.isNotEmpty() && isValid }

    private companion object {
        val PATTERN = Regex("""\d+(\.\d+)?[KMG]?""", RegexOption.IGNORE_CASE)
    }
}
