package pt.paulinoo.mediagetter.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** A setting that can be turned on or off. */
@Composable
fun SwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium)
            SecondaryText(subtitle)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** Shows the destination [folder] (null = the default one) and lets the user change it. */
@Composable
fun FolderRow(folder: String?, onPick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SecondaryText(folder ?: "Downloads (predefinido)", maxLines = 1, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        OutlinedButton(onClick = onPick, shape = RoundedCornerShape(12.dp)) {
            Icon(AppIcons.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Mudar")
        }
    }
}

@Composable
fun RowDivider() = HorizontalDivider(Modifier.padding(vertical = 10.dp))
