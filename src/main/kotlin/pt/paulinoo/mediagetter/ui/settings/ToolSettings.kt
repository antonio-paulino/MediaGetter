package pt.paulinoo.mediagetter.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pt.paulinoo.mediagetter.application.tools.ToolsState
import pt.paulinoo.mediagetter.domain.model.Settings
import pt.paulinoo.mediagetter.ui.components.RowDivider
import pt.paulinoo.mediagetter.ui.components.SecondaryText
import pt.paulinoo.mediagetter.ui.components.SectionCard
import pt.paulinoo.mediagetter.ui.components.SwitchRow

/** The external programs behind the app. */
@Composable
fun ToolSettings(
    settings: Settings,
    tools: ToolsState,
    onChange: ((Settings) -> Settings) -> Unit,
    onUpdateYtDlp: () -> Unit
) {
    SectionCard("Ferramentas") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("yt-dlp", fontWeight = FontWeight.Medium)
                SecondaryText(tools.ytDlpVersion?.let { "Versão $it" } ?: "Versão desconhecida")
            }
            Spacer(Modifier.width(8.dp))
            UpdateButton(tools.updating, onUpdateYtDlp)
        }
        RowDivider()
        SwitchRow(
            title = "Atualizar automaticamente",
            subtitle = "Os sites mudam muito; um yt-dlp antigo deixa de funcionar",
            checked = settings.autoUpdateYtDlp,
            onCheckedChange = { on -> onChange { it.copy(autoUpdateYtDlp = on) } }
        )
        RowDivider()
        SwitchRow(
            title = "Descarregar runtime JavaScript",
            subtitle = when {
                tools.jsRuntime != null -> "O YouTube precisa de um. Em uso: ${tools.jsRuntime}"
                settings.installJsRuntime -> "A preparar o deno..."
                else -> "Recomendado: sem um, faltam formatos no YouTube. Obtém o deno (~100 MB)"
            },
            checked = settings.installJsRuntime,
            onCheckedChange = { on -> onChange { it.copy(installJsRuntime = on) } }
        )
    }
}

@Composable
private fun UpdateButton(updating: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = !updating, shape = RoundedCornerShape(12.dp)) {
        if (updating) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
            Text("A atualizar")
        } else {
            Text("Atualizar")
        }
    }
}
