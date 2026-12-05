package ua.krykhta.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private const val UPDATE_SITE = "https://byhaskell.github.io/krykhta/"
private const val APK_MIME = "application/vnd.android.package-archive"
private val json = Json { ignoreUnknownKeys = true }

@Serializable
data class LatestVersion(val versionCode: Long, val versionName: String)

fun parseLatestVersion(text: String): LatestVersion = json.decodeFromString(text)

suspend fun fetchLatestVersion(): LatestVersion = withContext(Dispatchers.IO) {
    parseLatestVersion(URL(UPDATE_SITE + "version.json").readText())
}

fun installedVersionCode(context: Context): Long =
    PackageInfoCompat.getLongVersionCode(context.packageManager.getPackageInfo(context.packageName, 0))

suspend fun downloadApk(target: File, onProgress: (Float) -> Unit) = withContext(Dispatchers.IO) {
    val connection = URL(UPDATE_SITE + "krykhta.apk").openConnection() as HttpURLConnection
    try {
        val total = connection.contentLengthLong
        connection.inputStream.use { input ->
            target.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                var received = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    output.write(buffer, 0, read)
                    received += read
                    onProgress(received.toFloat() / total)
                }
            }
        }
    } finally {
        connection.disconnect()
    }
}

fun installApk(context: Context, apk: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
    context.startActivity(
        Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, APK_MIME)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}
