package ro.biologie.ochiul.update

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.FileProvider
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.LinearProgressIndicator
import ro.biologie.ochiul.data.AppReleaseInfo
import ro.biologie.ochiul.data.UpdateLogic
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Checks GitHub Releases for newer signed APKs, downloads into app cache,
 * and launches Android's package installer via FileProvider.
 */
class AppUpdater(private val activity: Activity) {

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingAfterPermission: AppReleaseInfo? = null
    private var isDownloading = false

    fun currentVersionName(): String {
        return try {
            activity.packageManager.getPackageInfo(activity.packageName, 0).versionName ?: "1.0.0"
        } catch (_: Exception) {
            "1.0.0"
        }
    }

    fun cleanCachedApks() {
        val dir = File(activity.cacheDir, "updates")
        if (dir.exists()) dir.deleteRecursively()
    }

    fun resumePendingInstallIfPermitted() {
        val release = pendingAfterPermission ?: return
        if (canInstallPackages()) {
            pendingAfterPermission = null
            downloadAndInstall(release)
        }
    }

    fun checkForUpdates(manual: Boolean, onStatusMessage: ((String) -> Unit)? = null) {
        if (isDownloading) {
            if (manual) onStatusMessage?.invoke("Descărcarea este deja în curs...")
            return
        }
        if (manual) onStatusMessage?.invoke("Se verifică pe GitHub...")

        executor.execute {
            val release = fetchLatestRelease()
            mainHandler.post {
                if (activity.isFinishing || activity.isDestroyed) return@post
                if (release == null) {
                    if (manual) onStatusMessage?.invoke("Nu s-a putut verifica (verifică internetul).")
                    return@post
                }
                val current = currentVersionName()
                if (UpdateLogic.isNewerVersion(release.tagName, current)) {
                    onStatusMessage?.invoke("Versiune nouă disponibilă: ${release.tagName}")
                    showUpdateDialog(release, current)
                } else {
                    if (manual) onStatusMessage?.invoke("✓ Ai deja ultima versiune (v$current)!")
                }
            }
        }
    }

    private fun fetchLatestRelease(): AppReleaseInfo? {
        var conn: HttpURLConnection? = null
        return try {
            conn = openHttpsConnection(UpdateLogic.LATEST_RELEASE_API).apply {
                setRequestProperty("Accept", "application/vnd.github+json")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            UpdateLogic.parseReleaseJson(body)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun showUpdateDialog(release: AppReleaseInfo, currentVersion: String) {
        val sizeMb = if (release.sizeBytes > 0) {
            String.format(Locale.US, " (%.1f MB)", release.sizeBytes / (1024f * 1024f))
        } else {
            ""
        }
        val notesBlock = if (release.notes.isNotBlank()) "\n\nNoutăți:\n${release.notes}" else ""
        MaterialAlertDialogBuilder(activity)
            .setTitle("🎉 Actualizare disponibilă: ${release.tagName}")
            .setMessage("Versiunea ta: v$currentVersion\nVersiune nouă: ${release.tagName}$sizeMb$notesBlock")
            .setNegativeButton("Mai târziu", null)
            .setPositiveButton("Actualizează") { _, _ -> startInstallFlow(release) }
            .show()
    }

    private fun startInstallFlow(release: AppReleaseInfo) {
        if (!canInstallPackages()) {
            pendingAfterPermission = release
            MaterialAlertDialogBuilder(activity)
                .setTitle("Permisiune instalare necesară")
                .setMessage("Pentru a instala actualizarea din aplicație, activează „Permite din această sursă” în Setări, apoi revino aici.")
                .setNegativeButton("Anulează") { _, _ -> pendingAfterPermission = null }
                .setPositiveButton("Deschide Setări") { _, _ ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:${activity.packageName}")
                        )
                        activity.startActivity(intent)
                    }
                }
                .show()
            return
        }
        downloadAndInstall(release)
    }

    private fun canInstallPackages(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            activity.packageManager.canRequestPackageInstalls()
    }

    private fun downloadAndInstall(release: AppReleaseInfo) {
        if (isDownloading) return
        isDownloading = true

        val pad = (activity.resources.displayMetrics.density * 20).toInt()
        val box = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        val tvStatus = TextView(activity).apply {
            text = "Se descarcă ${release.tagName}..."
            textSize = 14f
        }
        val progressBar = LinearProgressIndicator(activity).apply {
            max = 100
            progress = 0
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = pad / 2 }
        }
        box.addView(tvStatus)
        box.addView(progressBar)

        val dialog: AlertDialog = MaterialAlertDialogBuilder(activity)
            .setTitle("Actualizare Ochiul Magic")
            .setView(box)
            .setCancelable(false)
            .show()

        executor.execute {
            val apkFile = downloadApkWithRedirects(release.apkUrl) { percent ->
                mainHandler.post {
                    if (percent >= 0) {
                        progressBar.isIndeterminate = false
                        progressBar.setProgressCompat(percent, true)
                        tvStatus.text = "Se descarcă ${release.tagName}... $percent%"
                    } else {
                        progressBar.isIndeterminate = true
                    }
                }
            }
            mainHandler.post {
                isDownloading = false
                if (activity.isFinishing || activity.isDestroyed) return@post
                dialog.dismiss()
                if (apkFile != null && apkFile.length() > 100_000L) {
                    launchPackageInstaller(apkFile)
                } else {
                    MaterialAlertDialogBuilder(activity)
                        .setTitle("Descărcarea a eșuat")
                        .setMessage("Verifică conexiunea la internet și încearcă din nou.")
                        .setPositiveButton("OK", null)
                        .show()
                }
            }
        }
    }

    private fun downloadApkWithRedirects(
        startUrl: String,
        onProgress: (Int) -> Unit
    ): File? {
        var currentUrl = startUrl
        var conn: HttpURLConnection? = null
        try {
            for (hop in 0 until 6) {
                if (!currentUrl.startsWith("https://")) return null
                val c = openHttpsConnection(currentUrl)
                conn = c
                val code = c.responseCode
                if (code in 300..399) {
                    val loc = c.getHeaderField("Location") ?: return null
                    c.disconnect()
                    currentUrl = URL(URL(currentUrl), loc).toString()
                    continue
                }
                if (code != HttpURLConnection.HTTP_OK) return null

                val dir = File(activity.cacheDir, "updates").apply { mkdirs() }
                val outFile = File(dir, "OchiulMagic-update.apk")
                if (outFile.exists()) outFile.delete()

                val total = c.contentLengthLong
                var downloaded = 0L
                val buf = ByteArray(16 * 1024)
                c.inputStream.use { input ->
                    FileOutputStream(outFile).use { output ->
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            downloaded += read
                            if (total > 0) {
                                onProgress(((downloaded * 100L) / total).toInt().coerceIn(0, 100))
                            } else {
                                onProgress(-1)
                            }
                        }
                    }
                }
                return outFile
            }
            return null
        } catch (_: Exception) {
            return null
        } finally {
            conn?.disconnect()
        }
    }

    private fun openHttpsConnection(urlStr: String): HttpURLConnection {
        return (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 20_000
            instanceFollowRedirects = false
            setRequestProperty("User-Agent", "OchiulMagic-Android/${currentVersionName()}")
        }
    }

    private fun launchPackageInstaller(apkFile: File) {
        val uri = FileProvider.getUriForFile(
            activity,
            "${activity.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        activity.startActivity(intent)
    }

    fun shutdown() {
        executor.shutdownNow()
    }
}
