package pt.paulinoo.mediagetter.ui.components

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

/** An icon button that explains itself when hovered. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HintedIconButton(icon: ImageVector, hint: String, onClick: () -> Unit) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(hint) } },
        state = rememberTooltipState()
    ) {
        IconButton(onClick = onClick) { Icon(icon, contentDescription = hint) }
    }
}
