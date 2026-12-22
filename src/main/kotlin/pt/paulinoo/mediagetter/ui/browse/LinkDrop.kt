package pt.paulinoo.mediagetter.ui.browse

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.awtTransferable
import pt.paulinoo.mediagetter.domain.model.MediaUrl
import java.awt.datatransfer.DataFlavor

/** Accepts links dragged in from a browser. */
@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
fun Modifier.acceptDroppedLinks(onLink: (String) -> Unit): Modifier {
    val currentOnLink by rememberUpdatedState(onLink)
    val target = remember {
        object : DragAndDropTarget {
            override fun onDrop(event: DragAndDropEvent): Boolean {
                val text = runCatching { event.awtTransferable.getTransferData(DataFlavor.stringFlavor) as? String }
                val link = text.getOrNull()?.let(MediaUrl::fromText) ?: return false
                currentOnLink(link)
                return true
            }
        }
    }
    return dragAndDropTarget(
        shouldStartDragAndDrop = { it.awtTransferable.isDataFlavorSupported(DataFlavor.stringFlavor) },
        target = target
    )
}
