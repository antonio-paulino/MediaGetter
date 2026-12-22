package pt.paulinoo.mediagetter.infrastructure.tools

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/** An executable and where it came from. */
data class LocatedTool(val executable: File, val origin: Origin) {

    enum class Origin {
        /** Shipped inside the app. */
        BUNDLED,
        /** Installed by the user, found on the PATH. */
        SYSTEM,
        /** Downloaded by us into the app's folder. */
        MANAGED
    }
}

/** A place a tool may be found in. */
fun interface ToolSource {
    fun find(): LocatedTool?
}

/** A command-line program, taken from the first of [sources] that has it. */
class ExternalTool(
    private val sources: List<ToolSource>,
    private val install: (onProgress: (percent: Int) -> Unit) -> LocatedTool
) {
    private val lock = Mutex()

    @Volatile
    private var located: LocatedTool? = null

    /** Looks for the tool without downloading anything. */
    suspend fun find(): LocatedTool? = withContext(Dispatchers.IO) {
        lock.withLock { locate() }
    }

    /** Finds the tool, downloading it if it is nowhere to be found. */
    suspend fun require(onProgress: (percent: Int) -> Unit = {}): LocatedTool = withContext(Dispatchers.IO) {
        lock.withLock { locate() ?: install(onProgress).also { located = it } }
    }

    private fun locate(): LocatedTool? =
        located?.takeIf { it.executable.exists() }
            ?: sources.firstNotNullOfOrNull { it.find() }.also { located = it }
}
