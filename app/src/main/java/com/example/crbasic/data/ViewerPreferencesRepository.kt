package com.example.crbasic.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.crbasic.model.LoggerType
import com.example.crbasic.model.RecentFileEntry
import com.example.crbasic.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.viewerDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "crbasic_viewer_prefs"
)

data class ViewerSettings(
  val themeMode: ThemeMode = ThemeMode.DARK_IDE,
  val fontSizeSp: Int = 13,
  val wordWrap: Boolean = false,
  val tapHintDismissed: Boolean = false,
  val recentFiles: List<RecentFileEntry> = emptyList()
)

class ViewerPreferencesRepository(private val context: Context) {

  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val FONT_SIZE_SP = intPreferencesKey("font_size_sp")
    val WORD_WRAP = booleanPreferencesKey("word_wrap")
    val TAP_HINT_DISMISSED = booleanPreferencesKey("tap_hint_dismissed")
    val RECENT_FILES = stringPreferencesKey("recent_files_v1")
  }

  val settingsFlow: Flow<ViewerSettings> = context.viewerDataStore.data.map { prefs ->
    val theme = prefs[Keys.THEME_MODE]
      ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
      ?: ThemeMode.DARK_IDE
    val fontSize = (prefs[Keys.FONT_SIZE_SP] ?: 13).coerceIn(10, 20)
    val wordWrap = prefs[Keys.WORD_WRAP] ?: false
    val hintDismissed = prefs[Keys.TAP_HINT_DISMISSED] ?: false
    val recents = decodeRecents(prefs[Keys.RECENT_FILES].orEmpty())
    ViewerSettings(
      themeMode = theme,
      fontSizeSp = fontSize,
      wordWrap = wordWrap,
      tapHintDismissed = hintDismissed,
      recentFiles = recents
    )
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.viewerDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setFontSizeSp(sizeSp: Int) {
    context.viewerDataStore.edit { it[Keys.FONT_SIZE_SP] = sizeSp.coerceIn(10, 20) }
  }

  suspend fun setWordWrap(enabled: Boolean) {
    context.viewerDataStore.edit { it[Keys.WORD_WRAP] = enabled }
  }

  suspend fun dismissTapHint() {
    context.viewerDataStore.edit { it[Keys.TAP_HINT_DISMISSED] = true }
  }

  suspend fun recordRecentFile(entry: RecentFileEntry) {
    context.viewerDataStore.edit { prefs ->
      val current = decodeRecents(prefs[Keys.RECENT_FILES].orEmpty())
        .filterNot { it.uriString == entry.uriString }
      val updated = (listOf(entry) + current).take(12)
      prefs[Keys.RECENT_FILES] = encodeRecents(updated)
    }
  }

  suspend fun removeRecentFile(uriString: String) {
    context.viewerDataStore.edit { prefs ->
      val updated = decodeRecents(prefs[Keys.RECENT_FILES].orEmpty())
        .filterNot { it.uriString == uriString }
      prefs[Keys.RECENT_FILES] = encodeRecents(updated)
    }
  }

  private fun encodeRecents(entries: List<RecentFileEntry>): String {
    return entries.joinToString("\n") { entry ->
      val safeUri = entry.uriString.replace("\t", " ").replace("\n", "")
      val safeName = entry.fileName.replace("\t", " ").replace("\n", "")
      "${safeUri}\t${safeName}\t${entry.loggerType.name}\t${entry.lastOpenedEpochMs}\t${entry.lineCount}"
    }
  }

  private fun decodeRecents(raw: String): List<RecentFileEntry> {
    if (raw.isBlank()) return emptyList()
    return raw.lines().mapNotNull { line ->
      val parts = line.split('\t')
      if (parts.size < 5) return@mapNotNull null
      val logger = runCatching { LoggerType.valueOf(parts[2]) }.getOrDefault(LoggerType.UNKNOWN)
      val ts = parts[3].toLongOrNull() ?: 0L
      val count = parts[4].toIntOrNull() ?: 0
      RecentFileEntry(
        uriString = parts[0],
        fileName = parts[1],
        loggerType = logger,
        lastOpenedEpochMs = ts,
        lineCount = count
      )
    }
  }
}
