package com.aalyrics

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Binder
import android.os.ParcelFileDescriptor
import android.os.Process
import android.provider.OpenableColumns
import androidx.core.content.pm.PackageInfoCompat
import java.io.File

/**
 * Read-only handoff of one APK (a downloaded update, else this app's own installed APK) to the
 * system package installer. It has to be exported: the install is started by ADB's shell (see
 * [AutoInstaller]), which can't be granted access to a private FileProvider. Only the shell, root
 * and the system installer may read it.
 */
class ApkHandoffProvider : ContentProvider() {
    override fun onCreate() = true

    private fun check(uri: Uri) {
        if (uri.path != "/apk") throw SecurityException("Unknown file")
        val uid = Binder.getCallingUid()
        if (uid == Process.SHELL_UID || uid == Process.ROOT_UID || uid == Process.myUid()) return
        val callers = context!!.packageManager.getPackagesForUid(uid).orEmpty()
        if (callers.none { it in AutoInstaller.SYSTEM_INSTALLERS }) {
            throw SecurityException("Only the system installer may read this APK")
        }
    }

    override fun getType(uri: Uri) = "application/vnd.android.package-archive"

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, args: Array<String>?, order: String?): Cursor {
        check(uri)
        val columns = projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        val apk = apkToInstall(context!!)
        return MatrixCursor(columns).apply {
            addRow(columns.map {
                when (it) {
                    OpenableColumns.DISPLAY_NAME -> "Dash-Lyrics.apk"
                    OpenableColumns.SIZE -> apk.length()
                    else -> null
                }
            })
        }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        check(uri)
        if (mode != "r") throw SecurityException("Read only")
        return ParcelFileDescriptor.open(apkToInstall(context!!), ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = throw UnsupportedOperationException()
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<String>?): Int = throw UnsupportedOperationException()
    override fun delete(uri: Uri, selection: String?, args: Array<String>?): Int = throw UnsupportedOperationException()

    companion object {
        /** The newest downloaded update that is newer than this install, else the installed APK itself. */
        fun apkToInstall(context: Context): File {
            val pm = context.packageManager
            val installed = PackageInfoCompat.getLongVersionCode(pm.getPackageInfo(context.packageName, 0))
            val update = File(context.cacheDir, "updates").listFiles { f -> f.name.endsWith(".apk") }.orEmpty()
                .mapNotNull { f ->
                    val info = pm.getPackageArchiveInfo(f.path, 0)?.takeIf { it.packageName == context.packageName }
                    val code = info?.let(PackageInfoCompat::getLongVersionCode) ?: 0
                    if (code > installed) f to code else null
                }
                .maxByOrNull { it.second }?.first
            return update ?: File(context.applicationInfo.sourceDir)
        }
    }
}
