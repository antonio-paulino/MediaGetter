package pt.paulinoo.mediagetter.ui.browse

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import pt.paulinoo.mediagetter.ui.components.AppIcons

@Composable
fun SearchBar(query: String, onQueryChange: (String) -> Unit, onSubmit: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            leadingIcon = { Icon(AppIcons.Search, contentDescription = null) },
            trailingIcon = if (query.isEmpty()) null else ({ ClearButton(onClick = { onQueryChange("") }) }),
            placeholder = { Text("Pesquisar ou colar URL") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { onSubmit() }),
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(10.dp))
        FilledTonalButton(
            onClick = onSubmit,
            enabled = query.isNotBlank(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.height(56.dp)
        ) {
            Text("Procurar")
        }
    }
}

@Composable
private fun ClearButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(AppIcons.Close, contentDescription = "Limpar pesquisa")
    }
}
