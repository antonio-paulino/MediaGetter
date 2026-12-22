package pt.paulinoo.mediagetter.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pt.paulinoo.mediagetter.domain.model.AudioOutputFormat
import pt.paulinoo.mediagetter.domain.model.RateLimit
import pt.paulinoo.mediagetter.domain.model.Settings
import pt.paulinoo.mediagetter.ui.components.DropdownSelector
import pt.paulinoo.mediagetter.ui.components.FolderRow
import pt.paulinoo.mediagetter.ui.components.SectionCard
import pt.paulinoo.mediagetter.ui.components.SegmentedSelector
import pt.paulinoo.mediagetter.ui.text.label

/** Where downloads go and how many resources they take. */
@Composable
fun DownloadSettings(
    settings: Settings,
    onChange: ((Settings) -> Settings) -> Unit,
    onPickFolder: () -> Unit
) {
    SectionCard("Downloads") {
        Label("Pasta de destino predefinida")
        FolderRow(settings.defaultOutputDir, onPickFolder)

        Spacer(Modifier.height(16.dp))
        Label("Formato de áudio predefinido")
        DropdownSelector(
            AudioOutputFormat.entries, settings.defaultAudioFormat,
            label = { it.label },
            onSelected = { format -> onChange { it.copy(defaultAudioFormat = format) } }
        )

        Spacer(Modifier.height(16.dp))
        RateLimitField(settings.rateLimit, onChange = { limit -> onChange { it.copy(rateLimit = limit) } })

        Spacer(Modifier.height(16.dp))
        Label("Downloads em simultâneo")
        SegmentedSelector(
            Settings.CONCURRENT_DOWNLOADS.toList(), settings.concurrentDownloads,
            label = { "$it" },
            onSelected = { count -> onChange { it.copy(concurrentDownloads = count) } }
        )
    }
}

@Composable
private fun RateLimitField(limit: RateLimit, onChange: (RateLimit) -> Unit) {
    OutlinedTextField(
        value = limit.text,
        onValueChange = { onChange(RateLimit(it)) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        label = { Text("Limite de velocidade (ex.: 2M, 500K)") },
        isError = !limit.isValid,
        supportingText = if (limit.isValid) null
        else ({ Text("Valor inválido; sem efeito até ser corrigido") }),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun Label(text: String) {
    Text(text, fontWeight = FontWeight.Medium)
    Spacer(Modifier.height(8.dp))
}
