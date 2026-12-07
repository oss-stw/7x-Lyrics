package com.aalyrics

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.aalyrics.lyrics.Lyrics
import com.aalyrics.source.NowPlayingTracker
import com.aalyrics.ui.AppDialog
import com.aalyrics.ui.ButtonStyle
import com.aalyrics.ui.Glyph
import com.aalyrics.ui.Ui
import com.aalyrics.ui.add
import com.aalyrics.update.Updater
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** Phone-side setup screen and a preview of what the car will show. */
class MainActivity : ComponentActivity() {
    private lateinit var ui: Ui

    private lateinit var accessCard: View
    private lateinit var source: TextView
    private lateinit var track: TextView
    private lateinit var status: TextView
    private lateinit var preview: View
    private lateinit var current: TextView
    private lateinit var next: TextView
    private lateinit var warningRow: View
    private lateinit var syncSection: View
    private lateinit var syncValue: TextView

    private lateinit var autoGlyph: Glyph
    private lateinit var autoState: TextView
    private lateinit var autoCard: View
    private lateinit var autoTitle: TextView
    private lateinit var autoReinstall: Button
    private lateinit var autoInstall: Button

    private lateinit var updateCard: View
    private lateinit var updateTitle: TextView
    private lateinit var updateNotes: TextView
    private lateinit var updateButton: Button
    private lateinit var updateProgress: ProgressBar
    private lateinit var updateStatus: TextView

    private lateinit var errorCard: View
    private lateinit var errorText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashLog.install(this)
        AppSettings.load(this)
        ui = Ui(this)
        build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        requestMicIfAsked(intent)
        setUpUpdates()

        LyricsEngine.start(this)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(NowPlayingTracker.state, LyricsEngine.display, ::Pair).collect { (src, display) ->
                    render(src, display)
                }
            }
        }
    }

    // ---- Layout ----

    private fun build() {
        val body = ui.page(this)
        body.addView(header())
        // First, because nothing shows in the car until it's done, and every update undoes it.
        autoCard = androidAutoCard().also { body.add(it, top = 12) }
        accessCard = accessCard().also { body.add(it, top = 12) }
        updateCard = updateCard().also { body.add(it, top = 12) }
        body.add(nowPlayingCard(), top = 12)
        body.add(carScreenCard(), top = 12)
        body.add(updatesCard(), top = 12)
        errorCard = errorCard().also { body.add(it, top = 12) }
    }

    private fun header() = ui.row().apply {
        setPadding(ui.dp(4), ui.dp(8), ui.dp(4), ui.dp(8))
        addView(ImageView(context).apply { setImageResource(R.drawable.ic_lyrics_view) }, LinearLayout.LayoutParams(ui.dp(44), ui.dp(44)))
        addView(ui.column().apply {
            addView(ui.label(getString(R.string.app_name), 24))
            addView(ui.label(getString(R.string.about_link), 13, ui.colors.primary).apply {
                setPadding(0, ui.dp(2), ui.dp(12), ui.dp(2))
                setOnClickListener { showAbout() }
            }, LinearLayout.LayoutParams(-2, -2))
        }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = ui.dp(14) })
    }

    private fun accessCard() = ui.card(tonal = true).apply {
        visibility = View.GONE
        addView(ui.label(getString(R.string.access_title), 17, ui.colors.onSelection, medium = true))
        add(ui.label(getString(R.string.access_explainer), 14, ui.colors.onSelection), top = 6)
        add(ui.button(getString(R.string.grant_access), ButtonStyle.Filled) {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }, top = 14, width = -2)
    }

    private fun nowPlayingCard() = ui.card().apply {
        source = ui.label(sp = 14, color = ui.colors.muted)
        addView(ui.heading("music", getString(R.string.now_playing), source))
        track = ui.label(sp = 17, medium = true).also { add(it, top = 18) }
        status = ui.label(sp = 13, color = ui.colors.muted).also { add(it, top = 2) }

        // What the car is showing right now.
        current = ui.label(sp = 24, medium = true)
        next = ui.label(sp = 16, color = ui.colors.muted)
        preview = ui.column().apply {
            setPadding(ui.dp(18), ui.dp(18), ui.dp(18), ui.dp(18))
            background = ui.shape(ui.colors.surface, 20)
            addView(current)
            add(next, top = 8)
        }.also { add(it, top = 16) }

        warningRow = ui.row().apply {
            visibility = View.GONE
            addView(ui.label(getString(R.string.timing_warning), 14, ui.colors.error), LinearLayout.LayoutParams(0, -2, 1f))
            addView(ui.button(getString(R.string.timing_dismiss), ButtonStyle.Text) { LyricsEngine.dismissTimingWarning() })
        }.also { add(it, top = 12) }

        syncSection = ui.column().apply {
            visibility = View.GONE
            addView(ui.label(getString(R.string.sync_title), 13, ui.colors.muted))
            syncValue = ui.label(sp = 17, medium = true).also { add(it, top = 2) }
            add(ui.row().apply {
                val earlier = ui.button(getString(R.string.sync_earlier)) { LyricsEngine.nudge(LyricsEngine.SYNC_STEP_MS) }
                val later = ui.button(getString(R.string.sync_later)) { LyricsEngine.nudge(-LyricsEngine.SYNC_STEP_MS) }
                val reset = ui.button(getString(R.string.sync_reset), ButtonStyle.Text) { LyricsEngine.resetOffset() }
                addView(earlier, LinearLayout.LayoutParams(0, ui.dp(48), 1f))
                addView(later, LinearLayout.LayoutParams(0, ui.dp(48), 1f).apply { marginStart = ui.dp(8) })
                addView(reset, LinearLayout.LayoutParams(-2, ui.dp(48)).apply { marginStart = ui.dp(4) })
            }, top = 10)
        }.also { add(it, top = 18) }

        add(ui.button(getString(R.string.sync_editor_open)) {
            startActivity(Intent(this@MainActivity, SyncEditorActivity::class.java))
        }, top = 18, width = -2)
    }

    /** Shown only while a newer release is known. */
    private fun updateCard() = ui.card(tonal = true).apply {
        visibility = View.GONE
        updateTitle = ui.label(sp = 17, color = ui.colors.onSelection, medium = true).also { addView(it) }
        updateNotes = ui.label(sp = 14, color = ui.colors.onSelection).apply {
            maxLines = 12
            ellipsize = android.text.TextUtils.TruncateAt.END
        }.also { add(it, top = 6) }
        updateProgress = ui.progressBar().apply { visibility = View.GONE }.also { add(it, top = 14, height = 4) }
        updateButton = ui.button(getString(R.string.update_button), ButtonStyle.Filled) { startUpdate() }.also { add(it, top = 14, width = -2) }
    }

    private fun carScreenCard() = ui.card().apply {
        addView(ui.heading("tune", getString(R.string.car_screen_title)))
        add(ui.switchRow(getString(R.string.karaoke_title), null, AppSettings.karaoke.value) {
            AppSettings.setKaraoke(this@MainActivity, it)
        }, top = 14)

        // Car-screen look, shared with the renderer's preferences (it applies changes live).
        val viewPrefs = getSharedPreferences("lyrics_view", MODE_PRIVATE)
        val scales = listOf(0.85f, 1f, 1.2f)
        val saved = viewPrefs.getFloat("text_scale", 1f)
        add(ui.label(getString(R.string.lyrics_size_title), 16), top = 14)
        add(ui.segmented(
            listOf(getString(R.string.size_small), getString(R.string.size_medium), getString(R.string.size_large)),
            scales.indices.minByOrNull { kotlin.math.abs(scales[it] - saved) }!!,
        ) { viewPrefs.edit().putFloat("text_scale", scales[it]).apply() }, top = 10)
        add(ui.switchRow(getString(R.string.moving_background_title), null, viewPrefs.getBoolean("moving_background", true)) {
            viewPrefs.edit().putBoolean("moving_background", it).apply()
        }, top = 12)
    }

    /** A red error while the car would hide the app; one quiet row once it's installed for Android Auto. */
    private fun androidAutoCard() = ui.card().apply {
        autoGlyph = Glyph(context)
        autoState = ui.label(sp = 14, color = ui.colors.muted)
        autoTitle = ui.label(getString(R.string.aa_title), 18)
        addView(ui.row().apply {
            addView(autoGlyph, LinearLayout.LayoutParams(ui.dp(44), ui.dp(44)).apply { marginEnd = ui.dp(16) })
            addView(ui.column().apply {
                addView(autoTitle)
                add(autoState, top = 2)
            }, LinearLayout.LayoutParams(0, -2, 1f))
            autoReinstall = ui.button(getString(R.string.aa_reinstall), ButtonStyle.Text) { AutoInstaller.installForAndroidAuto(this@MainActivity) }
            addView(autoReinstall)
        })
        autoInstall = ui.button(getString(R.string.aa_install_button), ButtonStyle.Filled) { AutoInstaller.installForAndroidAuto(this@MainActivity) }.apply {
            setTextColor(ui.colors.errorContainer)
            background = ui.shape(ui.colors.onErrorContainer, 24)
        }.also { add(it, top = 16, width = -2) }
    }

    private fun updatesCard() = ui.card().apply {
        updateStatus = ui.label(sp = 14, color = ui.colors.muted)
        addView(ui.heading("update", getString(R.string.updates_title), updateStatus))
        add(ui.switchRow(getString(R.string.update_auto), null, Updater.autoCheck(this@MainActivity)) {
            Updater.setAutoCheck(this@MainActivity, it)
        }, top = 14)
        add(ui.button(getString(R.string.update_check_now)) { checkForUpdate(force = true) }, top = 8, width = -2)
    }

    private fun errorCard() = ui.card().apply {
        visibility = View.GONE
        addView(ui.heading("error", getString(R.string.last_error_title)))
        errorText = ui.label(sp = 11).apply {
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
            setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12))
            background = ui.shape(ui.colors.surface, 16)
        }.also { add(it, top = 14) }
        add(ui.button(getString(R.string.clear_error), ButtonStyle.Text) {
            CrashLog.clear()
            showLastError()
        }, top = 8, width = -2)
    }

    /** Who made this, what it is based on, and the licence: the notices the GPL asks an app to show. */
    private fun showAbout() {
        fun open(url: String) = runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        AppDialog(this)
            .content(null, getString(R.string.about_title), getString(R.string.about_text, Updater.installedVersion(this)))
            .action(getString(R.string.about_source), ButtonStyle.Tonal) { open("https://github.com/oss-stw/7x-Lyrics") }
            .action(getString(R.string.about_licence)) { open("https://www.gnu.org/licenses/gpl-3.0.html") }
            .action(getString(R.string.about_original)) { open("https://github.com/c9hama/7x-Lyrics") }
            .action(getString(R.string.close))
            .show()
    }

    // ---- State ----

    private fun showLastError() {
        val text = CrashLog.read()
        errorCard.visibility = if (text == null) View.GONE else View.VISIBLE
        errorText.text = text.orEmpty()
    }

    private fun showAndroidAuto() {
        // Read from Android's install record each time, so an update that reset it shows up here.
        val shown = AutoInstaller.source(this).shownInCar
        autoGlyph.symbol = if (shown) "done" else "error"
        autoState.setText(if (shown) R.string.aa_shown else R.string.aa_hidden)
        autoCard.background = ui.shape(if (shown) ui.colors.panel else ui.colors.errorContainer, 28)
        autoTitle.setTextColor(if (shown) ui.colors.text else ui.colors.onErrorContainer)
        autoState.setTextColor(if (shown) ui.colors.muted else ui.colors.onErrorContainer)
        autoReinstall.visibility = if (shown) View.VISIBLE else View.GONE
        autoInstall.visibility = if (shown) View.GONE else View.VISIBLE
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        requestMicIfAsked(intent)
        if (intent.getBooleanExtra(Updater.EXTRA_SHOW_UPDATE, false)) Updater.known(this)?.let(::showUpdate)
    }

    // ---- Updates ----

    private var checking = false

    private fun setUpUpdates() {
        updateStatus.text = getString(R.string.update_version, Updater.installedVersion(this))
        Updater.schedule(this)
        Updater.known(this)?.let(::showUpdate)
        if (Updater.autoCheck(this)) checkForUpdate(force = false)
    }

    private fun checkForUpdate(force: Boolean) {
        if (checking) return
        checking = true
        val version = getString(R.string.update_version, Updater.installedVersion(this))
        if (force) updateStatus.text = getString(R.string.update_checking)
        lifecycleScope.launch {
            runCatching { Updater.check(this@MainActivity, force) }
                .onSuccess { release ->
                    if (release != null) {
                        showUpdate(release)
                        updateStatus.text = version
                    } else {
                        updateCard.visibility = View.GONE
                        updateStatus.text = if (force) "$version · ${getString(R.string.update_latest)}" else version
                    }
                }
                .onFailure { if (force) updateStatus.text = getString(R.string.update_failed, it.message ?: it.javaClass.simpleName) }
            checking = false
        }
    }

    private var pendingRelease: Updater.Release? = null

    private fun showUpdate(release: Updater.Release) {
        pendingRelease = release
        updateCard.visibility = View.VISIBLE
        updateTitle.text = getString(R.string.update_available, release.version)
        updateNotes.text = release.notes
            .replace(Regex("(?m)^#+\\s*"), "").replace("**", "") // plain text from the Markdown notes
    }

    /** One tap: download the release APK and hand it to Android's installer. */
    private fun startUpdate() {
        val release = pendingRelease ?: return
        updateButton.isEnabled = false
        updateProgress.progress = 0
        updateProgress.visibility = View.VISIBLE
        lifecycleScope.launch {
            runCatching {
                Updater.download(this@MainActivity, release) { f ->
                    updateProgress.progress = (f * 100).toInt()
                    updateButton.text = getString(R.string.update_downloading, (f * 100).toInt())
                }
            }.onSuccess { apk ->
                updateStatus.text = getString(R.string.update_installing)
                AutoInstaller.install(this@MainActivity, apk)
            }.onFailure {
                updateStatus.text = it.message ?: getString(R.string.update_failed, it.javaClass.simpleName)
            }
            updateProgress.visibility = View.GONE
            updateButton.setText(R.string.update_button)
            updateButton.isEnabled = true
        }
    }

    /** Opened from Dash Browser's "allow the microphone" notification. */
    private fun requestMicIfAsked(intent: Intent?) {
        if (intent?.getBooleanExtra(com.aalyrics.car.browser.BrowserInput.EXTRA_REQUEST_MIC, false) != true) return
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 2)
        }
    }

    override fun onResume() {
        super.onResume()
        showLastError()
        showAndroidAuto()
        val granted = NowPlayingTracker.ensureStarted(this)
        accessCard.visibility = if (granted) View.GONE else View.VISIBLE
    }

    private fun render(src: NowPlayingTracker.Source, display: LyricsEngine.Display) {
        source.text = src.controller?.packageName?.let { getString(R.string.source_format, it) }
            ?: getString(R.string.waiting_subtitle)
        val song = display.track?.let { listOf(it.title, it.artist).filter(String::isNotBlank).joinToString(" · ") }.orEmpty()
        track.text = song
        track.visibility = if (song.isEmpty()) View.GONE else View.VISIBLE
        val state = when (val s = display.status) {
            LyricsEngine.Status.Idle -> ""
            LyricsEngine.Status.Loading -> getString(R.string.status_loading)
            is LyricsEngine.Status.Failed -> getString(R.string.status_failed) + " (${s.message})"
            is LyricsEngine.Status.Ready -> when (s.lyrics) {
                is Lyrics.Synced -> getString(R.string.status_synced, s.lyrics.lines.size)
                is Lyrics.Plain -> getString(R.string.status_unsynced)
                Lyrics.Instrumental -> getString(R.string.status_instrumental)
                Lyrics.NotFound -> getString(R.string.status_not_found)
            }
        }
        status.text = state
        status.visibility = if (state.isEmpty()) View.GONE else View.VISIBLE
        current.text = display.currentLine.orEmpty()
        next.text = display.nextLine.orEmpty()
        current.visibility = if (display.currentLine.isNullOrEmpty()) View.GONE else View.VISIBLE
        next.visibility = if (display.nextLine.isNullOrEmpty()) View.GONE else View.VISIBLE
        preview.visibility = if (display.currentLine.isNullOrEmpty() && display.nextLine.isNullOrEmpty()) View.GONE else View.VISIBLE

        val hasSynced = (display.status as? LyricsEngine.Status.Ready)?.lyrics is Lyrics.Synced
        warningRow.visibility = if (display.timingMayBeOff) View.VISIBLE else View.GONE
        syncSection.visibility = if (hasSynced) View.VISIBLE else View.GONE
        val seconds = "%.1f".format(kotlin.math.abs(display.offsetMs) / 1000f)
        syncValue.text = when {
            display.offsetMs == 0L -> getString(R.string.sync_in_sync)
            display.offsetMs > 0 -> getString(R.string.sync_shown_earlier, seconds)
            else -> getString(R.string.sync_shown_later, seconds)
        }
    }
}
