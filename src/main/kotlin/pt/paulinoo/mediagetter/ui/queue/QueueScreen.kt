package pt.paulinoo.mediagetter.ui.queue

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pt.paulinoo.mediagetter.domain.model.DownloadTask
import pt.paulinoo.mediagetter.ui.components.SecondaryText

@Composable
fun QueueScreen(viewModel: QueueViewModel) {
    val tasks by viewModel.tasks.collectAsState()

    if (tasks.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            SecondaryText("A fila está vazia", style = MaterialTheme.typography.bodyLarge)
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        QueueSummary(tasks, onClearFinished = viewModel::clearFinished)
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp)
        ) {
            items(tasks, key = { it.id }) { task -> TaskCard(task, viewModel) }
        }
    }
}

@Composable
private fun QueueSummary(tasks: List<DownloadTask>, onClearFinished: () -> Unit) {
    val active = tasks.count { it.isActive }
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SecondaryText(
            if (active > 0) "$active em curso"
            else if (tasks.size == 1) "1 terminado" else "${tasks.size} terminados",
            style = MaterialTheme.typography.titleSmall
        )
        TextButton(onClick = onClearFinished, enabled = active < tasks.size) {
            Text("Limpar concluídos")
        }
    }
}
