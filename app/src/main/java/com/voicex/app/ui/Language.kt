package com.voicex.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.voicex.app.AppLog
import com.voicex.app.VoiceXApp
import com.voicex.app.model.Accuracy
import com.voicex.app.model.DownloadState
import com.voicex.app.model.Lang
import com.voicex.app.model.ModelFiles
import com.voicex.app.model.ModelSpec
import com.voicex.app.model.SecondEngine
import com.voicex.app.model.SecondLanguages

/** What the language controls show; read from Settings again after every change. */
data class LanguageChoice(val lang: Lang, val second: String, val engine: SecondEngine) {
  companion object {
    fun of(app: VoiceXApp) = LanguageChoice(app.settings.language, app.settings.whisperLanguage, app.settings.secondEngine)
  }
}

/**
 * The language selection used on the home screen, in Settings and in the setup wizard: a switch between English and the
 * second language, and a button that picks which language that is. [onChange] runs after the choice is stored.
 */
@Composable
fun LanguageSelector(app: VoiceXApp, choice: LanguageChoice, onChange: () -> Unit) {
  var picking by remember { mutableStateOf(false) }
  SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
    Lang.entries.forEachIndexed { i, l ->
      SegmentedButton(
        selected = choice.lang == l,
        onClick = { app.switchLanguage(l); onChange() },
        shape = SegmentedButtonDefaults.itemShape(i, Lang.entries.size),
      ) { Text(if (l == Lang.EN) "English" else SecondLanguages.nativeName(choice.second), maxLines = 1) }
    }
  }
  OutlinedButton(onClick = { picking = true }) { Text("Second language: ${SecondLanguages.englishName(choice.second)}") }
  if (picking) {
    LanguageDialog(choice.second, onDismiss = { picking = false }) { code ->
      picking = false
      app.settings.whisperLanguage = code
      app.engine.refreshBenchmark()
      AppLog.i("app", "second language: ${SecondLanguages.englishName(code)}")
      onChange()
    }
  }
}

/** Radio list of the models that know the second language. */
@Composable
fun SecondModelPicker(app: VoiceXApp, choice: LanguageChoice, onChange: () -> Unit) {
  val download by app.downloader.state.collectAsState() // a finished download updates the rows
  val options = SecondEngine.forLanguage(choice.second)
  val current = SecondEngine.usable(choice.engine, choice.second)
  options.forEach { e ->
    val spec = e.modelFor(choice.second) ?: return@forEach
    val pick = {
      app.settings.secondEngine = e
      app.engine.refreshBenchmark()
      AppLog.i("app", "second language model: ${spec.id}")
      onChange()
    }
    Row(
      Modifier.fillMaxWidth().selectable(selected = e == current, role = Role.RadioButton, onClick = pick).padding(vertical = 2.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      RadioButton(selected = e == current, onClick = null, modifier = Modifier.padding(12.dp))
      Column {
        Text(spec.label)
        Muted(blurb(e) + if ((download as? DownloadState.Done)?.spec == spec || ModelFiles.isPresent(app, spec)) "  ·  downloaded" else "")
        Accuracy.label(spec, choice.second)?.let { WerText(it) }
      }
    }
  }
  Accuracy.note(choice.second)?.let { Muted(it) }
}

private fun blurb(e: SecondEngine): String =
  when (e) {
    SecondEngine.WHISPER -> "OpenAI Whisper. One model for about 100 languages; the slowest."
    SecondEngine.COHERE -> "Smaller and faster than Whisper."
    SecondEngine.TINY -> "Telegram's TinyASR. Smallest and fastest. Least memory."
  }

/** Picks the second language: a searchable list, native name first. */
@Composable
private fun LanguageDialog(current: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
  var query by remember { mutableStateOf("") }
  val all = remember { SecondLanguages.sorted }
  val q = query.trim()
  val shown = all.filter { q.isEmpty() || SecondLanguages.displayName(it).contains(q, ignoreCase = true) || it.equals(q, ignoreCase = true) }
  AlertDialog(
    onDismissRequest = onDismiss,
    confirmButton = {},
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    title = { Text("Second language") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = query, onValueChange = { query = it }, singleLine = true, label = { Text("Search") }, modifier = Modifier.fillMaxWidth())
        LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
          items(shown.size) { i ->
            val code = shown[i]
            Row(
              Modifier.fillMaxWidth().selectable(selected = code == current, role = Role.RadioButton, onClick = { onPick(code) }).padding(vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(selected = code == current, onClick = null, modifier = Modifier.padding(12.dp))
              Text(SecondLanguages.displayName(code), modifier = Modifier.weight(1f))
              Muted(SecondLanguages.badge(code))
            }
          }
        }
      }
    },
  )
}
