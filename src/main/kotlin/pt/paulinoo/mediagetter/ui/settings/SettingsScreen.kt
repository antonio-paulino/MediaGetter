package pt.paulinoo.mediagetter.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pt.paulinoo.mediagetter.domain.model.AppTheme
import pt.paulinoo.mediagetter.domain.model.Settings
import pt.paulinoo.mediagetter.ui.components.RowDivider
import pt.paulinoo.mediagetter.ui.components.SectionCard
import pt.paulinoo.mediagetter.ui.components.SegmentedSelector
import pt.paulinoo.mediagetter.ui.components.SwitchRow
import pt.paulinoo.mediagetter.ui.text.label

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val settings by viewModel.settings.collectAsState()
    val tools by viewModel.tools.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionCard("Aparência") {
            SegmentedSelector(
                AppTheme.entries, settings.theme,
                label = { it.label },
                onSelected = { theme -> viewModel.update { it.copy(theme = theme) } }
            )
        }
        DownloadSettings(settings, viewModel::update, viewModel::pickDefaultFolder)
        DefaultOptions(settings, viewModel::update)
        AccountSettings(
            cookies = settings.cookies,
            onChange = { cookies -> viewModel.update { it.copy(cookies = cookies) } },
            onPickFile = viewModel::pickCookiesFile
        )
        ToolSettings(settings, tools, viewModel::update, viewModel::updateYtDlp)
        AboutSettings(viewModel.appVersion, settings, viewModel::update)
    }
}

/** Defaults applied to every new download. */
@Composable
private fun DefaultOptions(settings: Settings, onChange: ((Settings) -> Settings) -> Unit) {
    SectionCard("Predefinições de download") {
        SwitchRow(
            title = "Máxima compatibilidade",
            subtitle = "Prefere H.264/AAC (MP4) para tocar em mais dispositivos",
            checked = settings.preferCompatible,
            onCheckedChange = { on -> onChange { it.copy(preferCompatible = on) } }
        )
        RowDivider()
        SwitchRow(
            title = "Remover patrocínios por defeito",
            subtitle = "Aplica SponsorBlock a novos downloads",
            checked = settings.sponsorBlockByDefault,
            onCheckedChange = { on -> onChange { it.copy(sponsorBlockByDefault = on) } }
        )
        RowDivider()
        SwitchRow(
            title = "Embutir legendas por defeito",
            subtitle = "Inclui legendas em novos downloads de vídeo",
            checked = settings.embedSubtitlesByDefault,
            onCheckedChange = { on -> onChange { it.copy(embedSubtitlesByDefault = on) } }
        )
    }
}
