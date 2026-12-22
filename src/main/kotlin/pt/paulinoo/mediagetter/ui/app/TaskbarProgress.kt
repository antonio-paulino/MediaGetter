package pt.paulinoo.mediagetter.ui.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import pt.paulinoo.mediagetter.application.download.QueueActivity
import java.awt.Taskbar
import java.awt.Window

/** Mirrors the progress of the queue on the app's taskbar button, where the system can show it. */
@Composable
fun TaskbarProgress(window: Window, activity: Flow<QueueActivity>) {
    LaunchedEffect(window, activity) {
        if (!Taskbar.isTaskbarSupported()) return@LaunchedEffect
        val taskbar = Taskbar.getTaskbar()
        activity.map { it.percent }.distinctUntilChanged().collect { percent -> taskbar.show(window, percent) }
    }
}

private fun Taskbar.show(window: Window, percent: Int?) {
    if (isSupported(Taskbar.Feature.PROGRESS_STATE_WINDOW)) {
        setWindowProgressState(window, if (percent == null) Taskbar.State.OFF else Taskbar.State.NORMAL)
    }
    when {
        isSupported(Taskbar.Feature.PROGRESS_VALUE_WINDOW) -> percent?.let { setWindowProgressValue(window, it) }
        // macOS has a single icon for the whole app; -1 clears it.
        isSupported(Taskbar.Feature.PROGRESS_VALUE) -> setProgressValue(percent ?: -1)
    }
}
