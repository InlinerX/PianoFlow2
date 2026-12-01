package de.pianoflow.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private data class Tile(val title: String, val phase: Int?)

// phase = null -> bereits funktionsfähig; sonst Phase, in der das Feature entsteht.
private val tiles = listOf(
    Tile("Weitermachen", 0), Tile("Alle Lieder", 0), Tile("Leichte Lieder", 0),
    Tile("Mittlere Lieder", 0), Tile("Schwere Lieder", 0), Tile("Neue Lieder", 0),
    Tile("Genres entdecken", 0), Tile("Meine Favoriten", 0), Tile("Eigene Noten importieren", 0), Tile("Online-Suche", 0),
    Tile("Fortschritt", 0), Tile("Meine Aufnahmen", 0), Tile("Lied erstellen", 0), Tile("Einstellungen", null),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(onOpenSettings: () -> Unit, onOpenPlanned: (String, String) -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text("PianoFlow") }) }) { pad ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(150.dp),
            modifier = Modifier.padding(pad).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(tiles) { t ->
                Card(
                    modifier = Modifier.fillMaxWidth().height(96.dp).clickable {
                        if (t.phase == null) onOpenSettings() else onOpenPlanned(t.title, t.phase.toString())
                    },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Text(t.title, style = MaterialTheme.typography.titleMedium)
                        if (t.phase != null && t.phase != 0) {
                            Text("Geplant: Phase ${t.phase}", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlannedScreen(title: String, phase: String, onBack: () -> Unit) {
    Scaffold(topBar = {
        TopAppBar(title = { Text(title) }, navigationIcon = { TextButton(onClick = onBack) { Text("Zurück") } })
    }) { pad ->
        Box(Modifier.padding(pad).padding(24.dp)) {
            Text("Diese Funktion ist noch nicht umgesetzt (geplant in Phase $phase). Siehe PLAN.md.")
        }
    }
}
