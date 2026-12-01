package de.pianoflow.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.pianoflow.data.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(repo: SettingsRepository, s: AppSettings, onBack: () -> Unit, onOpenMic: () -> Unit) {
    val scope = rememberCoroutineScope()
    var scale by remember(s.noteScale) { mutableFloatStateOf(s.noteScale) }

    Scaffold(topBar = {
        TopAppBar(title = { Text("Einstellungen") }, navigationIcon = { TextButton(onClick = onBack) { Text("Zurück") } })
    }) { pad ->
        Column(Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Ansicht", style = MaterialTheme.typography.titleMedium)
            DisplayMode.values().forEach { m ->
                RadioRow(m.label, s.displayMode == m) { scope.launch { repo.setDisplayMode(m) } }
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text("Design", style = MaterialTheme.typography.titleMedium)
            ThemeMode.values().forEach { m ->
                RadioRow(m.label, s.themeMode == m) { scope.launch { repo.setThemeMode(m) } }
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text("Notengröße: ${(scale * 100).toInt()} %", style = MaterialTheme.typography.titleMedium)
            Slider(value = scale, onValueChange = { scale = it }, valueRange = 0.6f..2.0f,
                onValueChangeFinished = { scope.launch { repo.setNoteScale(scale) } })
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text("Mikrofon", style = MaterialTheme.typography.titleMedium)
            Button(onClick = onOpenMic) { Text("Mikrofon testen & kalibrieren") }
            Text("Das Mikrofon läuft nur im Lernmodus, im Mikrofontest und bei Aufnahmen, die du selbst startest. Nichts wird gespeichert oder übertragen, außer deinen eigenen Aufnahmen auf diesem Gerät.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
private fun RadioRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().selectable(selected, onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected, onClick = null)
        Spacer(Modifier.width(12.dp))
        Text(label)
    }
}
