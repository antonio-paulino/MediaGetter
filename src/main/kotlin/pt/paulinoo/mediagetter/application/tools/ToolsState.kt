package pt.paulinoo.mediagetter.application.tools

import pt.paulinoo.mediagetter.application.port.ToolProgress

data class ToolsState(
    val readiness: Readiness = Readiness.Preparing(),
    val ytDlpVersion: String? = null,
    val updating: Boolean = false,
    /** Name of the JavaScript runtime in use, if any. */
    val jsRuntime: String? = null
)

sealed interface Readiness {
    /** Includes the [download] under way, which normally only happens on the first launch. */
    data class Preparing(val download: ToolProgress? = null) : Readiness
    data object Ready : Readiness
    data class Failed(val reason: String) : Readiness
}
