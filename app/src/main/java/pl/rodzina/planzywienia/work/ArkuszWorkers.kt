package pl.rodzina.planzywienia.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pl.rodzina.planzywienia.data.Arkusz
import pl.rodzina.planzywienia.data.LokalnyArkusz
import pl.rodzina.planzywienia.data.Prefs
import java.util.concurrent.TimeUnit

/** Wysyła kolejkę (uwagi, oceny, odhaczenia) do arkusza; bez internetu czeka i ponawia. */
class WysylkaWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        if (!Arkusz.wlaczony) return@withContext Result.success()
        val lok = LokalnyArkusz(applicationContext)
        val ops = lok.wczytaj()
        if (ops.isEmpty()) return@withContext Result.success()
        try {
            ops.chunked(50).forEach { paczka ->
                Arkusz.wyslij(paczka)
                lok.usunPierwsze(paczka.size)
            }
            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 20) Result.retry() else Result.failure()
        }
    }

    companion object {
        fun zaplanuj(context: Context) {
            if (!Arkusz.wlaczony) return
            val req = OneTimeWorkRequestBuilder<WysylkaWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            // APPEND_OR_REPLACE: operacja dodana w trakcie wysyłki pójdzie w następnym przebiegu.
            WorkManager.getInstance(context).enqueueUniqueWork("wysylka", ExistingWorkPolicy.APPEND_OR_REPLACE, req)
        }
    }
}

/** Pobiera wspólny stan z arkusza i łączy z odhaczeniami na telefonie. Zwraca nowy zbiór odhaczeń albo null. */
suspend fun pobierzWspolnyStan(context: Context): Set<String>? = withContext(Dispatchers.IO) {
    if (!Arkusz.wlaczony) return@withContext null
    val s = runCatching { Arkusz.pobierzStan() }.getOrNull() ?: return@withContext null
    if (!s.ok) return@withContext null
    val lok = LokalnyArkusz(context)
    lok.zapiszStan(s)
    val prefs = Prefs(context)
    val nowe = lok.polacz(prefs.odhaczone, s)
    prefs.odhaczone = nowe
    nowe
}
