package pt.paulinoo.mediagetter.ui.app

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class Screen { BROWSE, QUEUE, SETTINGS }

/** Which screen is showing. The queue and settings open on top of browsing. */
class Navigator {
    private val _screen = MutableStateFlow(Screen.BROWSE)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    fun open(screen: Screen) {
        _screen.value = screen
    }

    fun back() = open(Screen.BROWSE)
}
