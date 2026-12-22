package pt.paulinoo.mediagetter.infrastructure.platform

enum class Os { WINDOWS, MACOS, LINUX }

/** The operating system and CPU family; everything that varies per platform asks here. */
data class Platform(val os: Os, val isArm: Boolean) {

    val isWindows: Boolean get() = os == Os.WINDOWS

    /** The file name of the program called [name]. */
    fun executable(name: String): String = if (isWindows) "$name.exe" else name

    companion object {
        val current: Platform by lazy {
            detect(System.getProperty("os.name"), System.getProperty("os.arch"))
        }

        fun detect(osName: String, arch: String): Platform {
            val name = osName.lowercase()
            val os = when {
                // Checked first, as "darwin" also contains "win".
                "mac" in name || "darwin" in name -> Os.MACOS
                "win" in name -> Os.WINDOWS
                else -> Os.LINUX
            }
            return Platform(os, isArm = arch.lowercase().let { "aarch64" in it || "arm" in it })
        }
    }
}
