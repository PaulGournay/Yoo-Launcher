package com.perso.launcher

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.UnknownHostException

private const val LatestRelease = "https://api.github.com/repos/PaulGournay/Yoo-Launcher/releases/latest"

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val version: String, val apkUrl: String) : UpdateState
    data class NeedsPermission(val version: String, val apkUrl: String) : UpdateState
    data class Downloading(val version: String, val progress: Float) : UpdateState
    data object Installing : UpdateState
    data class Failed(val message: String) : UpdateState
}

object Updater {
    var state by mutableStateOf<UpdateState>(UpdateState.Idle)

    fun installedVersion(context: Context): String =
        context.packageManager.getPackageInfo(context.packageName, 0).versionName!!

    fun check(context: Context, scope: CoroutineScope) {
        state = UpdateState.Checking
        scope.launch {
            state = try {
                val latest = withContext(Dispatchers.IO) { JSONObject(get(URL(LatestRelease)).bufferedReader().use { it.readText() }) }
                val version = latest.getString("tag_name").removePrefix("v")
                if (!isNewer(version, installedVersion(context))) {
                    UpdateState.UpToDate
                } else {
                    val assets = latest.getJSONArray("assets")
                    val name = "${Flavor.apkPrefix}$version.apk"
                    val apk = (0 until assets.length()).map(assets::getJSONObject).firstOrNull { it.getString("name") == name }
                    if (apk == null) UpdateState.Failed("La version $version n'a pas de fichier APK sur GitHub")
                    else UpdateState.Available(version, apk.getString("browser_download_url"))
                }
            } catch (e: IOException) {
                UpdateState.Failed(networkMessage(e))
            } catch (e: JSONException) {
                UpdateState.Failed("Réponse de GitHub illisible : ${e.message}")
            }
        }
    }

    fun install(context: Context, scope: CoroutineScope, version: String, apkUrl: String) {
        if (!context.packageManager.canRequestPackageInstalls()) {
            state = UpdateState.NeedsPermission(version, apkUrl)
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            return
        }
        state = UpdateState.Downloading(version, 0f)
        scope.launch {
            try {
                val apk = File(context.cacheDir, "yoo-update.apk")
                withContext(Dispatchers.IO) { download(URL(apkUrl), apk) { state = UpdateState.Downloading(version, it) } }
                state = UpdateState.Installing
                withContext(Dispatchers.IO) { commit(context, apk) }
            } catch (e: IOException) {
                state = UpdateState.Failed(networkMessage(e))
            }
        }
    }

    private fun get(url: URL): java.io.InputStream {
        val connection = url.openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        connection.setRequestProperty("User-Agent", "YooLauncher")
        val code = connection.responseCode
        if (code != HttpURLConnection.HTTP_OK) throw IOException("GitHub répond $code" + if (code == 404) " (aucune version publiée)" else "")
        return connection.inputStream
    }

    private fun download(url: URL, dest: File, onProgress: (Float) -> Unit) {
        val connection = url.openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.setRequestProperty("User-Agent", "YooLauncher")
        val code = connection.responseCode
        if (code != HttpURLConnection.HTTP_OK) throw IOException("Téléchargement refusé par GitHub ($code)")
        val total = connection.contentLengthLong
        connection.inputStream.use { input ->
            dest.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                var done = 0L
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    output.write(buffer, 0, n)
                    done += n
                    if (total > 0) onProgress(done.toFloat() / total)
                }
            }
        }
    }

    private fun commit(context: Context, apk: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            setSize(apk.length())
            setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            apk.inputStream().use { input ->
                session.openWrite("yoo.apk", 0, apk.length()).use { output ->
                    input.copyTo(output)
                    session.fsync(output)
                }
            }
            val status = Intent(context, InstallReceiver::class.java)
            val pending = PendingIntent.getBroadcast(context, id, status, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
            session.commit(pending.intentSender)
        }
    }

    private fun networkMessage(e: IOException) = when (e) {
        is UnknownHostException -> "Pas de connexion internet"
        else -> e.message ?: e.javaClass.simpleName
    }
}

/** Compare des versions « 0.6.1 » et « 0.7 » chiffre par chiffre, les manquants valant 0. */
fun isNewer(remote: String, local: String): Boolean {
    fun parts(v: String) = v.split('.').map { part -> part.takeWhile(Char::isDigit).ifEmpty { "0" }.toInt() }
    val a = parts(remote)
    val b = parts(local)
    for (i in 0 until maxOf(a.size, b.size)) {
        val x = a.getOrElse(i) { 0 }
        val y = b.getOrElse(i) { 0 }
        if (x != y) return x > y
    }
    return false
}

class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
                context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            PackageInstaller.STATUS_SUCCESS -> Updater.state = UpdateState.UpToDate
            else -> Updater.state = UpdateState.Failed(installMessage(status, intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)))
        }
    }

    private fun installMessage(status: Int, detail: String?) = when (status) {
        PackageInstaller.STATUS_FAILURE_ABORTED -> "Installation annulée"
        PackageInstaller.STATUS_FAILURE_CONFLICT -> "Installation impossible : la version installée est signée avec une autre clé"
        PackageInstaller.STATUS_FAILURE_STORAGE -> "Pas assez de place sur le téléphone"
        PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "APK incompatible avec ce téléphone"
        PackageInstaller.STATUS_FAILURE_INVALID -> "APK invalide ou abîmé"
        PackageInstaller.STATUS_FAILURE_BLOCKED -> "Installation bloquée par Android"
        else -> "Installation échouée"
    } + (detail?.let { " ($it)" } ?: "")
}
