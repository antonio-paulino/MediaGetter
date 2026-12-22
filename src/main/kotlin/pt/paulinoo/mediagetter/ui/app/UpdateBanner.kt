package pt.paulinoo.mediagetter.ui.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pt.paulinoo.mediagetter.application.update.AppUpdates
import pt.paulinoo.mediagetter.domain.attempt
import pt.paulinoo.mediagetter.ui.components.Banner

/** Announces a new version of the app, when there is one. */
@Composable
fun UpdateBanner(updates: AppUpdates) {
    val version by updates.available.collectAsState()
    val scope = rememberCoroutineScope()
    version?.let {
        Box(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp)) {
            Banner("A versão $it do MediaGetter já saiu", onDismiss = updates::dismiss) {
                TextButton(onClick = { scope.launch { attempt { updates.openDownloadPage() } } }) {
                    Text("Ver no GitHub")
                }
            }
        }
    }
}
