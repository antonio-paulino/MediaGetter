package pt.paulinoo.mediagetter.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pt.paulinoo.mediagetter.domain.model.CookieSource
import pt.paulinoo.mediagetter.domain.model.WebBrowser
import pt.paulinoo.mediagetter.ui.components.DropdownSelector
import pt.paulinoo.mediagetter.ui.components.SecondaryText
import pt.paulinoo.mediagetter.ui.components.SectionCard
import pt.paulinoo.mediagetter.ui.text.label

/** Access to videos that need the user to be signed in. */
@Composable
fun AccountSettings(cookies: CookieSource, onChange: (CookieSource) -> Unit, onPickFile: () -> Unit) {
    val file = cookies as? CookieSource.TextFile ?: CookieSource.TextFile("")
    SectionCard("Conta") {
        Text("Usar a sessão iniciada em", fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(4.dp))
        SecondaryText("Para vídeos privados, só para membros ou com restrição de idade")
        Spacer(Modifier.height(8.dp))
        DropdownSelector(
            options = listOf(CookieSource.None) + WebBrowser.entries.map(CookieSource::Browser) + file,
            selected = cookies,
            label = ::label,
            onSelected = { if (it is CookieSource.TextFile) onPickFile() else onChange(it) }
        )
        val note = when (cookies) {
            CookieSource.None -> return@SectionCard
            is CookieSource.TextFile -> cookies.path
            is CookieSource.Browser ->
                if (cookies.browser == WebBrowser.FIREFOX) "Os cookies são lidos neste computador e só enviados ao site do vídeo."
                else "No Windows, este browser costuma bloquear o acesso. Se falhar, usa o Firefox ou um ficheiro."
        }
        Spacer(Modifier.height(8.dp))
        SecondaryText(note)
        SecondaryText("O site vê os downloads como teus; em excesso, pode limitar a conta.")
    }
}

private fun label(source: CookieSource): String = when (source) {
    CookieSource.None -> "Nenhuma"
    is CookieSource.Browser -> source.browser.label
    is CookieSource.TextFile -> "Ficheiro cookies.txt"
}
