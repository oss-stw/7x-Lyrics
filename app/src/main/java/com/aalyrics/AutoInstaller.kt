package com.aalyrics

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import com.aalyrics.ui.AppDialog
import com.aalyrics.ui.ButtonStyle
import rikka.shizuku.Shizuku
import java.io.File
import kotlin.concurrent.thread

/**
 * Makes Android's install record for this app say "Play Store", which is what Android Auto checks
 * before it shows a sideloaded car screen.
 *
 * An ordinary app can't do that any more: on recent Android the Play Store tag it asks for is
 * dropped, and the record names the system package installer instead, so the car keeps hiding the
 * app. The tag is kept when the installer is started by ADB's shell. So the install is handed off:
 * [ApkHandoffProvider] offers the APK, and the shell (through Shizuku on the phone, or
 * tools/install-for-android-auto from a computer) starts the system installer on it. That leaves
 * installer = Play Store, initiator = system package installer, which Android Auto accepts.
 */
object AutoInstaller {
    private const val PLAY_STORE = "com.android.vending"
    private const val GOOGLE_INSTALLER = "com.google.android.packageinstaller"
    val SYSTEM_INSTALLERS = listOf(GOOGLE_INSTALLER, "com.android.packageinstaller")
    private const val SHIZUKU = "moe.shizuku.privileged.api"
    private const val SHIZUKU_REQUEST = 71

    /** Who Android recorded as installing this app. */
    data class Source(val installer: String?, val initiator: String?) {
        /**
         * The same test Android Auto runs: it reads the initiating package, except that for the
         * Google package installer it reads the installing package instead.
         */
        val shownInCar: Boolean
            get() = (if (initiator == null || initiator == GOOGLE_INSTALLER) installer else initiator) == PLAY_STORE
    }

    fun source(context: Context): Source {
        val pm = context.packageManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val info = pm.getInstallSourceInfo(context.packageName)
            Source(info.installingPackageName, info.initiatingPackageName)
        } else {
            @Suppress("DEPRECATION")
            Source(pm.getInstallerPackageName(context.packageName), null)
        }
    }

    /** One line for the phone screen: is the car going to show the app, and why not. */
    fun statusText(context: Context): String {
        val s = source(context)
        return if (s.shownInCar) context.getString(R.string.aa_status_ok)
        else context.getString(R.string.aa_status_hidden, s.initiator ?: s.installer ?: context.getString(R.string.aa_status_unknown))
    }

    /** The command ADB's shell has to run (after "adb shell") to start the handoff install. */
    fun shellCommand(context: Context): String {
        val pm = context.packageManager
        val installer = SYSTEM_INSTALLERS.firstOrNull { runCatching { pm.getPackageInfo(it, 0) }.isSuccess } ?: GOOGLE_INSTALLER
        return "am start --user ${Process.myUid() / 100000} -a android.intent.action.INSTALL_PACKAGE" +
            " -d content://${context.packageName}.handoff/apk" +
            " -t application/vnd.android.package-archive" +
            " -p $installer" +
            " --es android.intent.extra.INSTALLER_PACKAGE_NAME $PLAY_STORE" +
            " --ez android.intent.extra.NOT_UNKNOWN_SOURCE true"
    }

    /**
     * Installs the pending update, or re-installs this app, so that the car shows it. Uses Shizuku
     * when it's running; otherwise explains the other ways.
     */
    fun installForAndroidAuto(activity: Activity) {
        if (!shizukuRunning()) {
            showOptions(activity)
            return
        }
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            runAsShell(activity)
            return
        }
        Shizuku.addRequestPermissionResultListener(object : Shizuku.OnRequestPermissionResultListener {
            override fun onRequestPermissionResult(requestCode: Int, grantResult: Int) {
                if (requestCode != SHIZUKU_REQUEST) return
                Shizuku.removeRequestPermissionResultListener(this)
                if (grantResult == PackageManager.PERMISSION_GRANTED) runAsShell(activity)
            }
        })
        Shizuku.requestPermission(SHIZUKU_REQUEST)
    }

    private fun shizukuRunning() = runCatching { Shizuku.pingBinder() && !Shizuku.isPreV11() }.getOrDefault(false)

    /** Runs [shellCommand] with the shell's identity through Shizuku; Android then shows its install screen. */
    private fun runAsShell(activity: Activity) {
        val command = shellCommand(activity)
        thread {
            val result = runCatching {
                // Shizuku keeps this method private, but it is the supported way to run one command.
                val newProcess = Shizuku::class.java.getDeclaredMethod(
                    "newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java,
                ).apply { isAccessible = true }
                val process = newProcess.invoke(null, arrayOf("sh", "-c", "$command 2>&1"), null, null) as java.lang.Process
                val output = process.inputStream.bufferedReader().readText()
                process.waitFor()
                // "am" reports most failures in its output, with exit code 0.
                if (process.exitValue() != 0 || output.contains("Error", ignoreCase = true)) error(output.trim())
            }
            activity.runOnUiThread {
                val message = result.exceptionOrNull()?.let { e ->
                    activity.getString(R.string.aa_install_failed, (e.cause ?: e).message ?: e.javaClass.simpleName)
                } ?: activity.getString(R.string.update_installing)
                Toast.makeText(activity, message, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showOptions(activity: Activity) {
        val shizukuInstalled = runCatching { activity.packageManager.getPackageInfo(SHIZUKU, 0) }.isSuccess
        AppDialog(activity)
            .content("car", activity.getString(R.string.aa_install_button), activity.getString(R.string.aa_options))
            .action(activity.getString(R.string.aa_copy_command), ButtonStyle.Filled) {
                activity.getSystemService(ClipboardManager::class.java)
                    .setPrimaryClip(ClipData.newPlainText("adb", "adb shell ${shellCommand(activity)}"))
                Toast.makeText(activity, R.string.aa_command_copied, Toast.LENGTH_LONG).show()
            }
            .action(activity.getString(if (shizukuInstalled) R.string.aa_open_shizuku else R.string.aa_get_shizuku), ButtonStyle.Tonal) {
                val open = activity.packageManager.getLaunchIntentForPackage(SHIZUKU)
                    ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/"))
                runCatching { activity.startActivity(open) }
            }
            .action(activity.getString(R.string.aa_plain_install)) { installPlain(activity, ApkHandoffProvider.apkToInstall(activity)) }
            .action(activity.getString(R.string.close))
            .show()
    }

    /** Android asks once to allow this app to install apps; false (and opens that screen) until it's allowed. */
    fun canInstall(activity: Activity): Boolean {
        if (activity.packageManager.canRequestPackageInstalls()) return true
        activity.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${activity.packageName}")))
        return false
    }

    /**
     * Installs a downloaded update ([apk], in the cache's updates folder, which is also what
     * [ApkHandoffProvider] offers). Through Shizuku the car keeps showing the app; without it the
     * update still installs, and the phone screen then says the handoff has to be run again.
     */
    fun install(activity: Activity, apk: File) {
        if (shizukuRunning() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) runAsShell(activity)
        else installPlain(activity, apk)
    }

    /**
     * The old way: this app starts the installer itself and asks for the Play Store tag. Enough on
     * older Android; newer versions ignore the tag from an ordinary app.
     */
    private fun installPlain(activity: Activity, source: File) {
        if (!canInstall(activity)) return
        val updates = File(activity.cacheDir, "updates").apply { mkdirs() }
        // FileProvider only shares the updates folder, so the installed APK is copied there first.
        val apk = if (source.parentFile == updates) source else source.copyTo(File(updates, "self.apk"), overwrite = true)
        val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.files", apk)

        @Suppress("DEPRECATION") // still the only way to pass the installer package name
        val intent = Intent(Intent.ACTION_INSTALL_PACKAGE)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .putExtra(Intent.EXTRA_INSTALLER_PACKAGE_NAME, PLAY_STORE)
            .putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
        activity.startActivity(intent)
    }
}
