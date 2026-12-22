package pt.paulinoo.mediagetter.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import kotlinx.coroutines.flow.collectLatest
import pt.paulinoo.mediagetter.AppContainer
import pt.paulinoo.mediagetter.application.Notifications
import pt.paulinoo.mediagetter.domain.model.AppTheme
import pt.paulinoo.mediagetter.ui.browse.BrowseScreen
import pt.paulinoo.mediagetter.ui.queue.QueueScreen
import pt.paulinoo.mediagetter.ui.settings.SettingsScreen
import pt.paulinoo.mediagetter.ui.theme.MediaGetterTheme
import java.io.File

@Composable
fun App(container: AppContainer) {
    val settings by container.settingsViewModel.settings.collectAsState()
    val screen by container.navigator.screen.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    ShowNotifications(container.notifications, snackbar, onOpenFolder = container.queueViewModel::open)

    MediaGetterTheme(darkTheme = settings.theme == AppTheme.DARK) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                when (screen) {
                    Screen.BROWSE -> BrowseTopBar(container)
                    Screen.QUEUE -> SubScreenTopBar("Fila de downloads", container.navigator::back)
                    Screen.SETTINGS -> SubScreenTopBar("Definições", container.navigator::back)
                }
            }
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().background(backdrop()).padding(padding)) {
                when (screen) {
                    Screen.BROWSE -> Column {
                        UpdateBanner(container.updates)
                        BrowseScreen(container.browseViewModel)
                    }
                    Screen.QUEUE -> QueueScreen(container.queueViewModel)
                    Screen.SETTINGS -> SettingsScreen(container.settingsViewModel)
                }
            }
        }
    }
}

@Composable
private fun backdrop() = Brush.verticalGradient(
    listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surface)
)

@Composable
private fun ShowNotifications(
    notifications: Notifications,
    snackbar: SnackbarHostState,
    onOpenFolder: (File) -> Unit
) {
    LaunchedEffect(notifications) {
        // collectLatest, so a batch of downloads doesn't queue up minutes of snackbars.
        notifications.messages.collectLatest { message ->
            val result = snackbar.showSnackbar(
                message = message.text,
                actionLabel = message.folder?.let { "Abrir pasta" },
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) message.folder?.let(onOpenFolder)
        }
    }
}
