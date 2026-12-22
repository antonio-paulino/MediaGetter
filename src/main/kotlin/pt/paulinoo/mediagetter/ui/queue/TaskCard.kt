package pt.paulinoo.mediagetter.ui.queue

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pt.paulinoo.mediagetter.domain.model.DownloadTask
import pt.paulinoo.mediagetter.domain.model.TaskStatus
import pt.paulinoo.mediagetter.ui.components.AppCard
import pt.paulinoo.mediagetter.ui.components.AppIcons
import pt.paulinoo.mediagetter.ui.components.SecondaryText
import pt.paulinoo.mediagetter.ui.components.Thumbnail
import pt.paulinoo.mediagetter.ui.text.label
import pt.paulinoo.mediagetter.ui.text.summary
import pt.paulinoo.mediagetter.ui.theme.onSuccessContainer
import pt.paulinoo.mediagetter.ui.theme.successContainer

@Composable
fun TaskCard(task: DownloadTask, viewModel: QueueViewModel) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Thumbnail(task.thumbnail, corner = 8.dp, modifier = Modifier.size(96.dp, 54.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        task.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusChip(task.status)
                        Spacer(Modifier.width(8.dp))
                        SecondaryText(task.summary, maxLines = 1)
                    }
                }
            }
            task.outputFile?.let { file ->
                Spacer(Modifier.height(8.dp))
                SecondaryText(file.name, maxLines = 1)
            }

            if (task.status == TaskStatus.DOWNLOADING) {
                Spacer(Modifier.height(10.dp))
                TaskProgress(task.progress)
            }
            if (task.status == TaskStatus.FAILED && task.error != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    task.error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(8.dp))
            TaskActions(task, viewModel)
        }
    }
}

@Composable
private fun TaskActions(task: DownloadTask, viewModel: QueueViewModel) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        when (task.status) {
            TaskStatus.QUEUED, TaskStatus.DOWNLOADING ->
                TaskAction("Cancelar", AppIcons.Close) { viewModel.cancel(task) }
            TaskStatus.COMPLETED -> task.outputFile?.let { file ->
                TaskAction("Abrir", AppIcons.PlayArrow) { viewModel.open(file) }
                TaskAction("Pasta", AppIcons.FolderOpen) { viewModel.open(file.absoluteFile.parentFile) }
            }
            TaskStatus.FAILED, TaskStatus.CANCELLED ->
                TaskAction("Tentar de novo", AppIcons.Refresh) { viewModel.retry(task) }
        }
        if (!task.isActive) TaskAction("Remover", AppIcons.Delete) { viewModel.remove(task) }
    }
}

@Composable
private fun TaskAction(text: String, icon: ImageVector, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(text)
    }
}

@Composable
private fun StatusChip(status: TaskStatus) {
    val colors = MaterialTheme.colorScheme
    val (container, content) = when (status) {
        TaskStatus.DOWNLOADING -> colors.primaryContainer to colors.onPrimaryContainer
        TaskStatus.COMPLETED -> colors.successContainer to colors.onSuccessContainer
        TaskStatus.FAILED -> colors.errorContainer to colors.onErrorContainer
        TaskStatus.QUEUED, TaskStatus.CANCELLED -> colors.surfaceContainerHigh to colors.onSurfaceVariant
    }
    Surface(color = container, shape = RoundedCornerShape(6.dp)) {
        Text(
            status.label,
            style = MaterialTheme.typography.labelSmall,
            color = content,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
