package de.pianoflow.ui.learn

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import de.pianoflow.audio.*
import de.pianoflow.data.*
import de.pianoflow.domain.*
import de.pianoflow.learn.LearnSession
import de.pianoflow.ui.keyboard.PianoKeyboard
import de.pianoflow.ui.sheet.SheetView
import de.pianoflow.ui.sheet.measureBeats
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

private class UiState {
    var confirmed by mutableStateOf(setOf<NoteEvent>())
    var index by mutableIntStateOf(0)
    var detected by mutableStateOf(setOf<Int>())
    var lastWrong by mutableStateOf("")
    var mistakes by mutableIntStateOf(0)
    var finished by mutableStateOf(false)
    var skipped by mutableIntStateOf(0)
    var timing by mutableStateOf("")
}

/** MODUS B: Lernmodus. Mikrofon nur nach Start-Knopf; "Zurück" führt zum normalen Notenblatt. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearnScreen(song: Song, s: AppSettings, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var hands by remember { mutableStateOf(setOf(Hand.RIGHT, Hand.LEFT)) }
    val session = remember(hands, song) { LearnSession(song, hands, beatsPerMeasure = measureBeats(song.timeSig)) }
    val ui = remember(session) { UiState() }
    val engine = remember { MicEngine() }
    var running by remember { mutableStateOf(false) }
    var autoScroll by remember { mutableStateOf(true) }
    var hint by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var metro by remember { mutableStateOf(false) }
    var loop by remember { mutableStateOf(false) }
    val hot = remember(song.id) { Stats.all.value[song.id]?.hot?.filter { it.value >= 2 }?.keys?.map { it - 1 }?.toSet() ?: emptySet() }
    var bpm by remember { mutableIntStateOf(song.bpm) }
    val gateState by rememberUpdatedState(s.noiseFloorDb + (12.0 - 8.0 * s.micSensitivity))
    val sesState by rememberUpdatedState(session)
    val uiState by rememberUpdatedState(ui)
    val clock = remember { longArrayOf(0L) }
    val lastDb = remember { doubleArrayOf(-100.0) }
    fun recordNow() {
        if (clock[0] == 0L) return
        val secs = (System.currentTimeMillis() - clock[0]) / 1000; clock[0] = 0L
        if (secs < 3) return
        val ses = sesState; val mb = measureBeats(song.timeSig)
        val hot = ses.mistakes.groupingBy { floor(ses.steps[it.first].beat / mb).toInt() + 1 }.eachCount()
        Stats.record(song.id, secs, ses.finished, uiState.mistakes, hot)
    }

    fun handle(f: MicFrame) {
        val ses = sesState; val u = uiState
        val all = f.notes.map { it.midi }.toSet()
        val strong = f.notes.filter { it.strength >= 0.35 }.map { it.midi }.toSet()
        u.detected = all
        ses.tempoBpm = bpm
        val onset = f.rmsDb - lastDb[0] > 6.0 && f.rmsDb > gateState   // Lautstärkesprung = neuer Anschlag
        lastDb[0] = f.rmsDb
        val r = ses.onFrame(all, strong, if (metro) System.currentTimeMillis() else -1L, onset)
        if (r.advanced) { u.confirmed = ses.confirmed.toSet(); u.index = ses.index }
        u.skipped = ses.skipped
        u.timing = if (!metro) "" else ses.lastTiming?.let { d -> if (d > 0.5) "zu spät" else if (d < -0.5) "zu früh" else "pünktlich" } ?: ""
        if (r.mistakes.isNotEmpty()) { u.mistakes += r.mistakes.size; u.lastWrong = r.mistakes.joinToString(" ") { midiName(it) } }
        u.finished = ses.finished
    }
    fun start() {
        error = ""
        running = engine.start({ gateState }) { handle(it) }
        if (!running) error = "Mikrofon konnte nicht gestartet werden." else clock[0] = System.currentTimeMillis()
    }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) start() else error = "Ohne Mikrofon-Berechtigung ist der Lernmodus nicht möglich."
    }
    DisposableEffect(Unit) { onDispose { recordNow(); engine.stop(); Metronome.stop() } }
    LaunchedEffect(metro, bpm) { if (metro) Metronome.start(bpm) else Metronome.stop() }

    val scroll = rememberScrollState()
    var cursorY by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(cursorY, autoScroll) { if (autoScroll) scroll.animateScrollTo(max(0, cursorY.toInt() - 40)) }
    val step = session.steps.getOrNull(ui.index)
    val minMidi = song.notes.minOf { it.midi }; val maxMidi = song.notes.maxOf { it.midi }
    val first = (minMidi / 12) * 12; val last = max(first + 35, (maxMidi / 12) * 12 + 11)
    val curMeasure = if (ui.index >= 0) session.currentMeasure() else 0   // liest ui.index -> Anzeige aktualisiert sich
    val keyHi = ui.detected.intersect(step?.midis ?: emptySet()) + (if (hint) step?.midis ?: emptySet() else emptySet())

    Scaffold(topBar = {
        TopAppBar(title = { Text("Lernmodus: ${song.title}") },
            navigationIcon = { TextButton(onClick = { recordNow(); engine.stop(); onBack() }) { Text("Normal") } })
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!running) Button(onClick = {
                        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) start()
                        else perm.launch(Manifest.permission.RECORD_AUDIO)
                    }) { Text("Üben starten") }
                    else OutlinedButton(onClick = { recordNow(); engine.stop(); running = false; ui.detected = emptySet() }) { Text("Mikrofon aus") }
                    OutlinedButton(onClick = { session.skip(); ui.index = session.index; ui.confirmed = session.confirmed.toSet(); ui.skipped = session.skipped; ui.finished = session.finished }) { Text("Überspringen") }
                    OutlinedButton(onClick = { session.restart(); ui.confirmed = emptySet(); ui.index = 0; ui.mistakes = 0; ui.lastWrong = ""; ui.finished = false; ui.skipped = 0; ui.timing = ""; loop = false }) { Text("Neu") }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(hands == setOf(Hand.RIGHT), { hands = setOf(Hand.RIGHT) }, label = { Text("Rechte Hand") })
                    FilterChip(hands == setOf(Hand.LEFT), { hands = setOf(Hand.LEFT) }, label = { Text("Linke Hand") })
                    FilterChip(hands.size == 2, { hands = setOf(Hand.RIGHT, Hand.LEFT) }, label = { Text("Beide") })
                    FilterChip(autoScroll, { autoScroll = !autoScroll }, label = { Text("Auto-Scroll") })
                    FilterChip(hint, { hint = !hint }, label = { Text("Tastenhilfe") })
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    FilterChip(metro, { metro = !metro }, label = { Text("Metronom") })
                    OutlinedButton(onClick = { bpm = (bpm - 5).coerceAtLeast(30) }) { Text("−") }
                    Text("♩=$bpm")
                    OutlinedButton(onClick = { bpm = (bpm + 5).coerceAtMost(240) }) { Text("+") }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    fun jump(m: Int) {
                        session.seekMeasure(m); ui.index = session.index; ui.confirmed = session.confirmed.toSet(); ui.finished = session.finished
                        if (loop) session.loopMeasure = session.currentMeasure()
                    }
                    OutlinedButton(onClick = { jump(session.currentMeasure() - 1) }) { Text("◀ Takt") }
                    Text("Takt ${curMeasure + 1}/${session.maxMeasure() + 1}")
                    OutlinedButton(onClick = { jump(session.currentMeasure() + 1) }) { Text("Takt ▶") }
                    FilterChip(loop, { loop = !loop; session.loopMeasure = if (loop) session.currentMeasure() else null }, label = { Text("Takt wiederholen") })
                }
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                Text(
                    if (ui.finished) "Lied geschafft! Fehler: ${ui.mistakes} · übersprungen: ${ui.skipped}"
                    else "Schritt ${min(ui.index + 1, session.steps.size)}/${session.steps.size} · erwartet: ${step?.midis?.sorted()?.joinToString(" ") { midiName(it) } ?: "–"} · Fehler: ${ui.mistakes}" +
                        (if (ui.lastWrong.isNotEmpty()) " (zuletzt: ${ui.lastWrong})" else "") +
                        (if (ui.skipped > 0) " · übersprungen: ${ui.skipped}" else "") + (if (ui.timing.isNotEmpty()) " · ${ui.timing}" else ""),
                    style = MaterialTheme.typography.bodySmall)
                if (!running) Text("Mikrofon ist aus. Starte „Üben“ und spiele die markierte Stelle auf deinem Keyboard. Tipp: vorher unter Einstellungen → Mikrofon kalibrieren.",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            }
            if (s.displayMode != DisplayMode.KEYS)
                Box(Modifier.weight(1f).verticalScroll(scroll)) {
                    SheetView(song, s.noteScale, highlighted = ui.confirmed, currentBeat = step?.beat, hotMeasures = hot, onCursorY = { cursorY = it })
                }
            if (s.displayMode != DisplayMode.SHEET)
                PianoKeyboard(Modifier.fillMaxWidth().then(if (s.displayMode == DisplayMode.KEYS) Modifier.weight(1f) else Modifier.height(140.dp)).padding(8.dp),
                    first = first, last = last, highlighted = keyHi, onKey = {})
        }
    }
}
