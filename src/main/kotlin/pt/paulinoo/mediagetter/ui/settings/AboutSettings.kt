package pt.paulinoo.mediagetter.ui.settings

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import pt.paulinoo.mediagetter.domain.model.AppVersion
import pt.paulinoo.mediagetter.domain.model.Settings
import pt.paulinoo.mediagetter.ui.components.RowDivider
import pt.paulinoo.mediagetter.ui.components.SecondaryText
import pt.paulinoo.mediagetter.ui.components.SectionCard
import pt.paulinoo.mediagetter.ui.components.SwitchRow

@Composable
fun AboutSettings(version: AppVersion?, settings: Settings, onChange: ((Settings) -> Settings) -> Unit) {
    SectionCard("Sobre") {
        Text("MediaGetter", fontWeight = FontWeight.Medium)
        SecondaryText(version?.let { "Versão $it" } ?: "Versão de desenvolvimento")
        RowDivider()
        SwitchRow(
            title = "Avisar de novas versões",
            subtitle = "Consulta o GitHub ao abrir a app; não instala nada sozinha",
            checked = settings.announceNewVersions,
            onCheckedChange = { on -> onChange { it.copy(announceNewVersions = on) } }
        )
    }
}
