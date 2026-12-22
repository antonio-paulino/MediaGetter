package pt.paulinoo.mediagetter.ui.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pt.paulinoo.mediagetter.AppContainer
import pt.paulinoo.mediagetter.domain.model.AppTheme
import pt.paulinoo.mediagetter.ui.components.AppIcons
import pt.paulinoo.mediagetter.ui.components.AppLogo

/** Top bar of the main screen: logo or back button, plus the global actions. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseTopBar(container: AppContainer) {
    val browse by container.browseViewModel.state.collectAsState()
    val settings by container.settingsViewModel.settings.collectAsState()
    val tasks by container.queueViewModel.tasks.collectAsState()

    CenterAlignedTopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!browse.canGoBack) {
                    AppLogo(size = 28.dp)
                    Spacer(Modifier.width(10.dp))
                }
                Title("MediaGetter")
            }
        },
        navigationIcon = {
            if (browse.canGoBack) BackButton(container.browseViewModel::goBack)
        },
        actions = {
            QueueButton(
                activeCount = tasks.count { it.isActive },
                onClick = { container.navigator.open(Screen.QUEUE) }
            )
            ThemeButton(settings.theme, onClick = container.settingsViewModel::toggleTheme)
            IconButton(onClick = { container.navigator.open(Screen.SETTINGS) }) {
                Icon(AppIcons.Settings, contentDescription = "Definições")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubScreenTopBar(title: String, onBack: () -> Unit) {
    CenterAlignedTopAppBar(title = { Title(title) }, navigationIcon = { BackButton(onBack) })
}

@Composable
private fun Title(text: String) = Text(text, fontWeight = FontWeight.SemiBold)

@Composable
private fun BackButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(AppIcons.ArrowBack, contentDescription = "Voltar")
    }
}

@Composable
private fun QueueButton(activeCount: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        BadgedBox(badge = { if (activeCount > 0) Badge { Text("$activeCount") } }) {
            Icon(AppIcons.PlaylistPlay, contentDescription = "Fila")
        }
    }
}

@Composable
private fun ThemeButton(theme: AppTheme, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            if (theme == AppTheme.DARK) AppIcons.LightMode else AppIcons.DarkMode,
            contentDescription = "Alternar tema"
        )
    }
}
