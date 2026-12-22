package pt.paulinoo.mediagetter.domain.model

/** A version such as 2.1.0. */
data class AppVersion(val major: Int, val minor: Int, val patch: Int) : Comparable<AppVersion> {

    override fun compareTo(other: AppVersion): Int =
        compareValuesBy(this, other, AppVersion::major, AppVersion::minor, AppVersion::patch)

    override fun toString() = "$major.$minor.$patch"

    companion object {
        private val PATTERN = Regex("""v?(\d{1,5})\.(\d{1,5})(?:\.(\d{1,5}))?""")

        /** Reads "2.1.0", "v2.1.0" or "2.1"; null for anything else, pre-releases included. */
        fun parse(text: String): AppVersion? = PATTERN.matchEntire(text.trim())?.destructured
            ?.let { (major, minor, patch) -> AppVersion(major.toInt(), minor.toInt(), patch.toIntOrNull() ?: 0) }
    }
}
