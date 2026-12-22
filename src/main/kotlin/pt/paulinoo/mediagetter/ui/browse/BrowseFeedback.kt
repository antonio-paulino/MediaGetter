package pt.paulinoo.mediagetter.ui.browse

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pt.paulinoo.mediagetter.application.tools.Readiness
import pt.paulinoo.mediagetter.domain.model.BrowseRequest
import pt.paulinoo.mediagetter.ui.components.AppLogo
import pt.paulinoo.mediagetter.ui.components.Banner

@Composable
fun ErrorBanner(message: String, onDismiss: () -> Unit) = Banner(
    message = message,
    onDismiss = onDismiss,
    container = MaterialTheme.colorScheme.errorContainer,
    content = MaterialTheme.colorScheme.onErrorContainer
)

/** Offers to use the link the user has just copied. */
@Composable
fun CopiedLinkBanner(
    url: String,
    quickLabel: String,
    onOpen: () -> Unit,
    onQuickDownload: () -> Unit,
    onDismiss: () -> Unit
) = Banner(message = "Link copiado: ${url.substringAfter("://")}", onDismiss = onDismiss, maxLines = 1) {
    TextButton(onClick = onOpen) { Text("Abrir") }
    // A playlist needs choices made first.
    if (BrowseRequest.parse(url) is BrowseRequest.Video) {
        TextButton(onClick = onQuickDownload) { Text("Descarregar já • $quickLabel") }
    }
}

@Composable
fun LoadingState(onCancel: () -> Unit) = Centered {
    CircularProgressIndicator()
    Spacer(Modifier.height(16.dp))
    TextButton(onClick = onCancel) { Text("Cancelar") }
}

/** Shown before the first search; also where problems with the tools surface. */
@Composable
fun WelcomeState(readiness: Readiness, onRetry: () -> Unit) = Centered {
    AppLogo(size = 72.dp)
    Spacer(Modifier.height(20.dp))
    Text(
        when (readiness) {
            is Readiness.Preparing -> readiness.download
                ?.let { "Primeira utilização: a descarregar o ${it.tool} (${it.percent}%)" }
                ?: "A preparar as ferramentas..."
            Readiness.Ready -> "Pesquisa um vídeo ou cola um URL para começar"
            is Readiness.Failed -> readiness.reason
        },
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(20.dp))
    when (readiness) {
        is Readiness.Preparing -> readiness.download
            ?.let { LinearProgressIndicator(progress = { it.percent / 100f }) }
            ?: CircularProgressIndicator()
        Readiness.Ready -> Unit
        is Readiness.Failed -> Button(onClick = onRetry) { Text("Tentar de novo") }
    }
}

@Composable
private fun Centered(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content
    )
}
