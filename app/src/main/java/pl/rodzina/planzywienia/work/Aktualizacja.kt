package pl.rodzina.planzywienia.work

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pl.rodzina.planzywienia.BuildConfig
import pl.rodzina.planzywienia.data.DriveClient
import pl.rodzina.planzywienia.data.Prefs
import java.io.File

/**
 * Samoaktualizacja (od 1.0.8).
 * 1. Synchronizacja znajduje w folderze „apk” nowszy PlanZywienia-1.0.N.apk.
 * 2. AktualizacjaWorker pobiera go w tle i instaluje przez PackageInstaller z USER_ACTION_NOT_REQUIRED.
 * 3. Android instaluje bez pytania, gdy ta aplikacja jest „instalatorem z rejestru” poprzedniej wersji
 *    (czyli od drugiej aktualizacji przez aplikację). W innym razie prosi o potwierdzenie –
 *    pokazujemy wtedy powiadomienie „Zainstaluj”.
 */
object Aktualizacja {
    private const val PRACA = "aktualizacja"
    const val ID_POWIADOMIENIA = 9100

    fun zaplanuj(context: Context) {
        val nowa = Prefs(context).nowaWersja() ?: return
        if (nowa.kod <= BuildConfig.VERSION_CODE || nowa.id.isBlank()) return
        val req = OneTimeWorkRequestBuilder<AktualizacjaWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(PRACA, ExistingWorkPolicy.KEEP, req)
    }

    /** Czy użytkownik zezwolił tej aplikacji na instalowanie aplikacji (jednorazowa zgoda). */
    fun mozeInstalowac(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    fun intencjaZgody(context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun katalog(context: Context) = File(context.cacheDir, "aktualizacja").apply { mkdirs() }

    /** Przekazuje plik APK instalatorowi systemu. */
    fun zainstaluj(context: Context, apk: File, nazwa: String) {
        val instalator = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            setSize(apk.length())
            if (Build.VERSION.SDK_INT >= 31) {
                setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            }
        }
        val sesjaId = instalator.createSession(params)
        instalator.openSession(sesjaId).use { sesja ->
            apk.inputStream().use { wej ->
                sesja.openWrite("plan_zywienia.apk", 0, apk.length()).use { wyj ->
                    wej.copyTo(wyj)
                    sesja.fsync(wyj)
                }
            }
            val intent = Intent(context, InstalacjaReceiver::class.java).putExtra("nazwa", nazwa)
            val flagi = PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            val pi = PendingIntent.getBroadcast(context, sesjaId, intent, flagi)
            sesja.commit(pi.intentSender)
        }
    }
}

class AktualizacjaWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val ctx = applicationContext
        val nowa = Prefs(ctx).nowaWersja() ?: return@withContext Result.success()
        if (nowa.kod <= BuildConfig.VERSION_CODE || nowa.id.isBlank()) return@withContext Result.success()

        if (!Aktualizacja.mozeInstalowac(ctx)) {
            val pi = PendingIntent.getActivity(ctx, 9101, Aktualizacja.intencjaZgody(ctx), PendingIntent.FLAG_IMMUTABLE)
            Powiadomienia.pokazZAkcja(
                ctx, Powiadomienia.KANAL_AKTUALIZACJE, Aktualizacja.ID_POWIADOMIENIA,
                "Nowa wersja aplikacji ${nowa.nazwa.removePrefix("PlanZywienia-").removeSuffix(".apk")}",
                "Stuknij i włącz „Zezwalaj z tego źródła” – kolejne wersje będą się instalować same.", pi,
            )
            return@withContext Result.success()
        }
        try {
            val katalog = Aktualizacja.katalog(ctx)
            // Usuń stare pobrania
            katalog.listFiles().orEmpty().filter { it.name != nowa.nazwa }.forEach { it.delete() }
            val plik = File(katalog, nowa.nazwa)
            if (!plik.exists() || plik.length() == 0L) DriveClient(ctx).downloadTo(nowa.id, plik)
            Aktualizacja.zainstaluj(ctx, plik, nowa.nazwa)
            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}

/** Wynik instalacji z PackageInstaller. */
class InstalacjaReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val nazwa = intent.getStringExtra("nazwa").orEmpty()
        val wersja = nazwa.removePrefix("PlanZywienia-").removeSuffix(".apk")
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val potwierdz = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
                potwierdz.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                // Gdy aplikacja jest na ekranie, okno instalatora pojawi się od razu;
                // w tle Android może je zablokować – wtedy zostaje powiadomienie.
                runCatching { context.startActivity(potwierdz) }
                val pi = PendingIntent.getActivity(
                    context, 9102, potwierdz, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                Powiadomienia.pokazZAkcja(
                    context, Powiadomienia.KANAL_AKTUALIZACJE, Aktualizacja.ID_POWIADOMIENIA,
                    "Zainstaluj wersję $wersja", "Stuknij, aby potwierdzić aktualizację aplikacji Plan żywienia.", pi,
                )
            }
            PackageInstaller.STATUS_SUCCESS -> {
                Prefs(context).zapiszNowaWersje(null)
                Powiadomienia.pokaz(context, Powiadomienia.KANAL_AKTUALIZACJE, Aktualizacja.ID_POWIADOMIENIA,
                    "Zaktualizowano aplikację", "Plan żywienia – wersja $wersja.")
            }
            else -> {
                val opis = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "nieznany błąd"
                Powiadomienia.pokaz(context, Powiadomienia.KANAL_AKTUALIZACJE, Aktualizacja.ID_POWIADOMIENIA,
                    "Aktualizacja nieudana", "Wersja $wersja: $opis. Można ją zainstalować ręcznie z folderu apk.")
            }
        }
    }
}
