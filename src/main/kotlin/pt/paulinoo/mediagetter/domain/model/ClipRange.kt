package pt.paulinoo.mediagetter.domain.model

/** The part of a video to keep, as typed by the user. A blank end is left open. */
data class ClipRange(val start: String = "", val end: String = "") {

    val isWholeVideo: Boolean get() = start.isBlank() && end.isBlank()
    val isValid: Boolean get() = isValidTime(start) && isValidTime(end)

    companion object {
        private val TIME = Regex("""(\d+:)?([0-5]?\d:)?[0-5]?\d(\.\d+)?|\d+(\.\d+)?""")

        /** Whether [value] is blank or a time such as "90", "1:30" or "1:05:20". */
        fun isValidTime(value: String): Boolean = value.isBlank() || TIME.matches(value.trim())
    }
}
