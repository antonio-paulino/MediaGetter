package pt.paulinoo.mediagetter.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** A dismissible message across the screen, with optional [actions] below the text. */
@Composable
fun Banner(
    message: String,
    onDismiss: () -> Unit,
    container: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    content: Color = MaterialTheme.colorScheme.onSurface,
    maxLines: Int = Int.MAX_VALUE,
    actions: (@Composable RowScope.() -> Unit)? = null
) {
    Surface(
        color = container,
        contentColor = content,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    message,
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(start = 14.dp, top = 14.dp, bottom = 14.dp)
                )
                IconButton(onClick = onDismiss) {
                    Icon(AppIcons.Close, contentDescription = "Fechar aviso", tint = content)
                }
            }
            if (actions != null) Row(modifier = Modifier.padding(start = 4.dp, bottom = 6.dp), content = actions)
        }
    }
}
