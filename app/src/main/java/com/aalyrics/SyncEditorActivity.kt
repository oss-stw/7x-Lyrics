package com.aalyrics

import android.media.session.PlaybackState
import android.os.Bundle
import android.os.SystemClock
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.aalyrics.lyrics.LyricLine
import com.aalyrics.lyrics.Lyrics
import com.aalyrics.source.NowPlayingTracker
import com.aalyrics.ui.ButtonStyle
import com.aalyrics.ui.Ui
import com.aalyrics.ui.add
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Tap-to-sync: for songs no source has synced lyrics for. Paste (or keep the pre-filled) text,
 * press Start, and tap once as each line begins; the song plays from the start while you tap.
 * The result is saved on the phone and used before any other source.
 */
class SyncEditorActivity : ComponentActivity() {
    private lateinit var title: String
    private lateinit var artist: String
    /** Timed entries so far: text lines in order, plus empty ones where a music break was marked. */
    private val entries = mutableListOf<LyricLine>()
    private val timedLines get() = entries.count { it.text.isNotEmpty() }
    private var lines: List<String> = emptyList()

    private lateinit var editStep: View
    private lateinit var tapStep: View
    private lateinit var textBox: EditText
    private lateinit var linkBox: EditText
    private lateinit var progress: TextView
    private lateinit var previousLine: TextView
    private lateinit var nextLine: TextView
    private lateinit var afterLine: TextView
    private lateinit var tapButton: Button
    private lateinit var breakButton: Button
    private lateinit var breakState: TextView
    private lateinit var saveButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val track = LyricsEngine.display.value.track
        if (track == null) {
            Toast.makeText(this, R.string.sync_editor_no_song, Toast.LENGTH_LONG).show()
            finish()
            return
        }
        title = track.title
        artist = track.artist
        buildLayout()
        textBox.setText(initialText())
    }

    /** Unsynced text from a source, else the text of whatever synced lyrics exist. */
    private fun initialText(): String {
        LyricsEngine.repository.plainTextFor(title, artist)?.let { return it.trim() }
        val ready = (LyricsEngine.display.value.status as? LyricsEngine.Status.Ready)?.lyrics
        return when (ready) {
            is Lyrics.Plain -> ready.text.trim()
            is Lyrics.Synced -> ready.lines.map { it.text }.filter { it.isNotBlank() }.joinToString("\n")
            else -> ""
        }
    }

    /** Loads lyrics text from a pasted LyricsTranslate song link into the text box. */
    private fun loadLink() {
        val url = linkBox.text.toString().trim()
        if (url.isEmpty()) return
        lifecycleScope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching { LyricsEngine.repository.lyricsTranslateFromLink(title, artist, url) }.getOrNull()
            }
            if (text == null) {
                Toast.makeText(this@SyncEditorActivity, R.string.sync_editor_link_failed, Toast.LENGTH_LONG).show()
            } else {
                textBox.setText(text)
                linkBox.setText("")
            }
        }
    }

    private fun startSyncing() {
        lines = textBox.text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) {
            Toast.makeText(this, R.string.sync_editor_empty, Toast.LENGTH_SHORT).show()
            return
        }
        entries.clear()
        editStep.visibility = View.GONE
        tapStep.visibility = View.VISIBLE
        controls()?.seekTo(0)
        controls()?.play()
        render()
    }

    /** People tap a little after they hear something start; take that back off. */
    private fun stampNow() = (positionNow() - REACTION_MS).coerceAtLeast(entries.lastOrNull()?.timeMs ?: 0L)

    private fun tap() {
        val n = timedLines
        if (n >= lines.size) return
        entries += LyricLine(stampNow(), lines[n])
        render()
    }

    /** Marks where the singing stops for an instrumental part; shown as ♪ in the car. */
    private fun markBreak() {
        if (entries.isEmpty() || entries.last().text.isEmpty() || timedLines >= lines.size) return
        entries += LyricLine(stampNow(), "")
        render()
    }

    private fun undo() {
        if (entries.isEmpty()) return
        val removed = entries.removeAt(entries.lastIndex)
        // Replay from a few seconds before it so it can be tapped again.
        controls()?.seekTo((removed.timeMs - 3_000).coerceAtLeast(0))
        render()
    }

    private fun save() {
        LyricsEngine.repository.saveUserLyrics(title, artist, entries.toList())
        LyricsEngine.reload()
        Toast.makeText(this, R.string.sync_editor_saved, Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun render() {
        val n = timedLines
        progress.text = getString(R.string.sync_editor_progress, n, lines.size)
        previousLine.text = lines.getOrNull(n - 1).orEmpty()
        nextLine.text = lines.getOrNull(n) ?: getString(R.string.sync_editor_done)
        afterLine.text = lines.getOrNull(n + 1).orEmpty()
        tapButton.isEnabled = n < lines.size
        breakButton.isEnabled = n in 1 until lines.size && entries.last().text.isNotEmpty()
        breakState.visibility = if (entries.lastOrNull()?.text?.isEmpty() == true) View.VISIBLE else View.GONE
        saveButton.visibility = if (n == lines.size) View.VISIBLE else View.GONE
    }

    private fun controls() = NowPlayingTracker.state.value.controller?.transportControls

    private fun positionNow(): Long {
        val pb = NowPlayingTracker.state.value.playback ?: return 0L
        if (pb.state != PlaybackState.STATE_PLAYING) return pb.position
        return pb.position + ((SystemClock.elapsedRealtime() - pb.lastPositionUpdateTime) * pb.playbackSpeed).toLong()
    }

    private fun buildLayout() {
        val ui = Ui(this)
        val body = ui.page(this)
        body.addView(ui.label(getString(R.string.sync_editor_title), 13, ui.colors.primary, medium = true).apply { setPadding(ui.dp(4), ui.dp(12), ui.dp(4), 0) })
        body.add(ui.label("$title · $artist", 24).apply { setPadding(ui.dp(4), 0, ui.dp(4), 0) }, top = 4)

        // Step 1: the lyrics text, one line per row.
        editStep = ui.column().apply {
            add(ui.card().apply {
                addView(ui.label(getString(R.string.sync_editor_paste_hint), 14, ui.colors.muted))
                textBox = ui.field().apply {
                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
                    gravity = Gravity.TOP or Gravity.START
                    minLines = 10
                }
                add(textBox, top = 14, height = 0, weight = 1f)
                // Fallback when no source found the text: paste the song's LyricsTranslate link.
                add(ui.row().apply {
                    linkBox = ui.field(getString(R.string.sync_editor_link_hint)).apply {
                        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
                        isSingleLine = true
                    }
                    addView(linkBox, LinearLayout.LayoutParams(0, -2, 1f))
                    addView(ui.button(getString(R.string.sync_editor_link_load), ButtonStyle.Text) { loadLink() })
                }, top = 12)
            }, top = 16, height = 0, weight = 1f)
            add(ui.button(getString(R.string.sync_editor_start), ButtonStyle.Filled) { startSyncing() }, top = 16, height = 56)
            if (LyricsEngine.repository.hasUserLyrics(title, artist)) {
                add(ui.button(getString(R.string.sync_editor_delete), ButtonStyle.Text) {
                    LyricsEngine.repository.deleteUserLyrics(title, artist)
                    LyricsEngine.reload()
                    finish()
                }.apply { setTextColor(ui.colors.error) }, top = 4)
            }
        }
        body.add(editStep, height = 0, weight = 1f)

        // Step 2: tap as each line starts.
        tapStep = ui.column().apply {
            visibility = View.GONE
            add(ui.card().apply {
                progress = ui.label(sp = 13, color = ui.colors.primary, medium = true).apply { fontFeatureSettings = "tnum" }
                previousLine = ui.label(sp = 16, color = ui.colors.muted).apply { alpha = .6f }
                nextLine = ui.label(sp = 26, medium = true)
                afterLine = ui.label(sp = 16, color = ui.colors.muted)
                addView(progress)
                add(previousLine, top = 20)
                add(ui.label(getString(R.string.sync_editor_tap_hint), 13, ui.colors.muted), top = 16)
                add(nextLine, top = 4)
                add(afterLine, top = 10)
            }, top = 16)
            add(View(context), height = 0, weight = 1f)
            breakState = ui.label(getString(R.string.sync_editor_break_on), 14, ui.colors.muted).apply {
                visibility = View.GONE
                gravity = Gravity.CENTER
            }
            add(breakState, top = 16)
            breakButton = ui.button(getString(R.string.sync_editor_break)) { markBreak() }
            add(breakButton, top = 12, height = 56)
            tapButton = ui.button(getString(R.string.sync_editor_tap), ButtonStyle.Filled) { tap() }.apply {
                textSize = 24f
                ui.style(this, ButtonStyle.Filled, radius = 36)
            }
            add(tapButton, top = 12, height = 148)
            add(ui.row().apply {
                addView(ui.button(getString(R.string.sync_editor_undo), ButtonStyle.Text) { undo() }, LinearLayout.LayoutParams(0, ui.dp(52), 1f))
                saveButton = ui.button(getString(R.string.sync_editor_save), ButtonStyle.Filled) { save() }.apply { visibility = View.GONE }
                addView(saveButton, LinearLayout.LayoutParams(0, ui.dp(52), 1f).apply { marginStart = ui.dp(8) })
            }, top = 12)
        }
        body.add(tapStep, height = 0, weight = 1f)
    }

    private companion object {
        const val REACTION_MS = 200L
    }
}
