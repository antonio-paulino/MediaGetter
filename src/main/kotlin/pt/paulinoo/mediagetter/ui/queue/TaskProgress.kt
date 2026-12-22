package pt.paulinoo.mediagetter.ui.queue

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import pt.paulinoo.mediagetter.domain.model.DownloadProgress
import pt.paulinoo.mediagetter.ui.components.SecondaryText
import pt.paulinoo.mediagetter.ui.text.joinNotBlank
import pt.paulinoo.mediagetter.ui.text.label

@Composable
fun TaskProgress(progress: DownloadProgress?) {
    val percent = progress?.percent
    val fraction by animateFloatAsState((percent ?: 0f) / 100f, label = "progress")
    val bar = Modifier.fillMaxWidth().height(6.dp)

    Column {
        if (percent != null) {
            LinearProgressIndicator(progress = { fraction }, strokeCap = StrokeCap.Round, modifier = bar)
        } else {
            LinearProgressIndicator(strokeCap = StrokeCap.Round, modifier = bar)
        }
        if (progress != null) {
            Spacer(Modifier.height(6.dp))
            SecondaryText(
                listOf(
                    progress.phase.label,
                    percent?.let { "${it.toInt()}%" },
                    progress.speed,
                    progress.eta.takeIf { it.isNotBlank() }?.let { "ETA $it" }
                ).joinNotBlank()
            )
        }
    }
}
