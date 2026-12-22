package pt.paulinoo.mediagetter.infrastructure.tools

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A JavaScript runtime yt-dlp can use, by the [name] yt-dlp knows it by. */
data class JsRuntime(val name: String, val path: String)

/**
 * Finds a JavaScript runtime, which yt-dlp needs to solve YouTube's challenges;
 * without one some formats go missing. One that is already installed is used for
 * free, and deno can be downloaded on request (it is large).
 */
class JsRuntimes(private val deno: ExternalTool, private val node: ToolSource) {

    suspend fun select(install: Boolean): JsRuntime? =
        deno.find()?.toRuntime("deno")
            ?: if (install) deno.require().toRuntime("deno")
            else withContext(Dispatchers.IO) { node.find() }?.toRuntime("node")

    private fun LocatedTool.toRuntime(name: String) = JsRuntime(name, executable.absolutePath)
}
