package pl.rodzina.planzywienia.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.serialization.Serializable
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import pl.rodzina.planzywienia.BuildConfig
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

@Serializable
data class DriveFile(
    val id: String,
    val name: String,
    val mimeType: String = "",
    val modifiedTime: String = "",
)

@Serializable
private data class DriveList(val files: List<DriveFile> = emptyList())

/**
 * Odczyt publicznego folderu przez Google Drive API v3 z kluczem API.
 * Klucz jest ograniczony do tej aplikacji (pakiet + odcisk SHA-1), dlatego każde
 * zapytanie niesie nagłówki X-Android-Package i X-Android-Cert.
 */
class DriveClient(private val context: Context) {

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val certSha1: String? by lazy { signingSha1(context) }

    val hasKey: Boolean get() = BuildConfig.DRIVE_API_KEY.isNotBlank()

    fun listFolder(folderId: String): List<DriveFile> {
        val url = "https://www.googleapis.com/drive/v3/files".toHttpUrl().newBuilder()
            .addQueryParameter("q", "'$folderId' in parents and trashed = false")
            .addQueryParameter("fields", "files(id,name,mimeType,modifiedTime)")
            .addQueryParameter("pageSize", "200")
            .addQueryParameter("key", BuildConfig.DRIVE_API_KEY)
            .build()
        val body = get(url.toString())
        return PlanJson.decodeFromString(DriveList.serializer(), body).files
    }

    fun download(fileId: String): String {
        val url = "https://www.googleapis.com/drive/v3/files/$fileId".toHttpUrl().newBuilder()
            .addQueryParameter("alt", "media")
            .addQueryParameter("key", BuildConfig.DRIVE_API_KEY)
            .build()
        return get(url.toString())
    }

    /** Pobiera plik binarny (np. APK) do wskazanego pliku; zapis przez plik tymczasowy. */
    fun downloadTo(fileId: String, cel: java.io.File) {
        val url = "https://www.googleapis.com/drive/v3/files/$fileId".toHttpUrl().newBuilder()
            .addQueryParameter("alt", "media")
            .addQueryParameter("key", BuildConfig.DRIVE_API_KEY)
            .build()
        val builder = Request.Builder().url(url).header("X-Android-Package", context.packageName)
        certSha1?.let { builder.header("X-Android-Cert", it) }
        http.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Dysk Google: błąd ${response.code} przy pobieraniu aktualizacji")
            val tmp = java.io.File(cel.path + ".tmp")
            response.body?.byteStream()?.use { wej -> tmp.outputStream().use { wej.copyTo(it) } }
                ?: throw IOException("Pusta odpowiedź Dysku")
            if (!tmp.renameTo(cel)) throw IOException("Nie udało się zapisać pliku aktualizacji")
        }
    }

    private fun get(url: String): String {
        val builder = Request.Builder().url(url)
            .header("X-Android-Package", context.packageName)
        certSha1?.let { builder.header("X-Android-Cert", it) }
        http.newCall(builder.build()).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("Dysk Google: błąd ${response.code}. ${text.take(200)}")
            }
            return text
        }
    }

    companion object {
        fun signingSha1(context: Context): String? = try {
            val pm = context.packageManager
            val signatures = if (Build.VERSION.SDK_INT >= 28) {
                pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                    .signingInfo?.apkContentsSigners
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures
            }
            val first = signatures?.firstOrNull()
            if (first == null) null else {
                MessageDigest.getInstance("SHA-1").digest(first.toByteArray())
                    .joinToString("") { "%02X".format(it) }
            }
        } catch (e: Exception) {
            null
        }
    }
}
