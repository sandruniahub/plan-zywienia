package pl.rodzina.planzywienia.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import pl.rodzina.planzywienia.MainActivity
import pl.rodzina.planzywienia.R
import pl.rodzina.planzywienia.data.PlanRepository
import pl.rodzina.planzywienia.data.Prefs
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object Powiadomienia {
    const val KANAL_PRZYPOMNIENIA = "przypomnienia"
    const val KANAL_AKTUALIZACJE = "aktualizacje"

    fun utworzKanaly(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(KANAL_PRZYPOMNIENIA, "Przypomnienia kuchenne", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Rozmrażanie, termos, gotowanie" }
        )
        nm.createNotificationChannel(
            NotificationChannel(KANAL_AKTUALIZACJE, "Nowy plan", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Informacja o zaktualizowanym planie" }
        )
    }

    fun pokaz(context: Context, kanal: String, id: Int, tytul: String, tekst: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val intent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pi = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(context, kanal)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(tytul)
            .setContentText(tekst)
            .setStyle(NotificationCompat.BigTextStyle().bigText(tekst))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, n)
    }

    /** Powiadomienie, którego stuknięcie uruchamia podaną akcję (np. instalator, ustawienia). */
    fun pokazZAkcja(context: Context, kanal: String, id: Int, tytul: String, tekst: String, akcja: PendingIntent) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val n = NotificationCompat.Builder(context, kanal)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(tytul)
            .setContentText(tekst)
            .setStyle(NotificationCompat.BigTextStyle().bigText(tekst))
            .setContentIntent(akcja)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, n)
    }
}

/** Co ~6 h pobiera plan z Dysku i odświeża przypomnienia. */
class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val repo = PlanRepository(applicationContext)
        return try {
            val wynik = repo.sync()
            if (wynik.zmiany) {
                Powiadomienia.pokaz(applicationContext, Powiadomienia.KANAL_AKTUALIZACJE, 1,
                    "Zaktualizowano plan", "Na telefonie jest nowa wersja planu żywienia.")
            }
            Przypomnienia.zaplanuj(applicationContext)
            Aktualizacja.zaplanuj(applicationContext)
            pobierzWspolnyStan(applicationContext)
            WysylkaWorker.zaplanuj(applicationContext)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        fun zaplanuj(context: Context) {
            val req = PeriodicWorkRequestBuilder<SyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork("sync", ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }
}

/** Jedno przypomnienie o czynności z planu. */
class ReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        if (!Prefs(applicationContext).powiadomienia) return Result.success()
        val tytul = inputData.getString("tytul") ?: return Result.success()
        val tekst = inputData.getString("tekst") ?: ""
        Powiadomienia.pokaz(applicationContext, Powiadomienia.KANAL_PRZYPOMNIENIA,
            inputData.getInt("id", 2), tytul, tekst)
        return Result.success()
    }
}

/**
 * „Na jutro” (od 1.0.10): codziennie o 21:00 jedno powiadomienie do wszystkich (bez względu na osobę
 * wybraną na telefonie) – co trzeba zrobić jutro i co jemy.
 */
class NaJutroWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        if (!Prefs(ctx).powiadomienia) return Result.success()
        val snap = PlanRepository(ctx).loadLocal()
        if (snap.demo) return Result.success()
        val jutro = LocalDate.now().plusDays(if (LocalTime.now().hour >= 12) 1 else 0)
        val tekst = NaJutro.tekst(snap, jutro) ?: return Result.success()
        Powiadomienia.pokaz(ctx, Powiadomienia.KANAL_PRZYPOMNIENIA, 3,
            "Na jutro – ${pl.rodzina.planzywienia.ui.dzienIData(jutro)}", tekst)
        return Result.success()
    }
}

object NaJutro {
    const val GODZINA = 21

    /** Treść powiadomienia; null, gdy w planie nic nie ma na ten dzień. */
    fun tekst(snap: pl.rodzina.planzywienia.data.Snapshot, dzien: LocalDate): String? {
        val d = snap.dzien(dzien) ?: return null
        val linie = mutableListOf<String>()
        val sesja = snap.planNa(dzien)?.sesje?.firstOrNull { it.data == dzien.toString() }
        sesja?.let { linie += "Gotowanie: " + (it.tytul ?: "sesja") + (it.czasMin?.let { m -> " (~$m min)" } ?: "") }
        d.czynnosci.sortedBy { it.godz?.let(Przypomnienia::normalizujGodzine) ?: "99" }.forEach { c ->
            val kto = if (c.osoby.isEmpty()) "" else " (" + c.osoby.joinToString("/") + ")"
            linie += "• " + (c.godz?.let { "$it " } ?: "") + c.tekst + kto
        }
        if (d.posilki.isNotEmpty()) {
            val jedzenie = d.posilki.groupBy { it.typ }.map { (typ, lista) ->
                val nazwy = lista.mapNotNull { p -> p.nazwa ?: p.przepisId?.let { snap.przepisy[it]?.nazwa } }.distinct()
                pl.rodzina.planzywienia.ui.nazwaPosilku(typ) + ": " + nazwy.joinToString(" / ")
            }
            linie += "Jemy – " + jedzenie.joinToString("; ")
        }
        d.notatka?.takeIf { it.isNotBlank() }?.let { linie += it }
        return linie.takeIf { it.isNotEmpty() }?.joinToString("\n")
    }
}

object Przypomnienia {
    private const val TAG = "przypomnienie"

    /** Planuje powiadomienia dla czynności z godziną w najbliższych 36 h (dla osoby wybranej na telefonie). */
    fun zaplanuj(context: Context) {
        val wm = WorkManager.getInstance(context)
        wm.cancelAllWorkByTag(TAG)
        val prefs = Prefs(context)
        if (!prefs.powiadomienia) return
        val snap = PlanRepository(context).loadLocal()
        if (snap.demo) return
        val teraz = LocalDateTime.now()
        val dzis = LocalDate.now()
        for (d in listOf(dzis, dzis.plusDays(1))) {
            val dzien = snap.dzien(d) ?: continue
            dzien.czynnosci.forEachIndexed { i, c ->
                val godz = c.godz?.let { runCatching { LocalTime.parse(normalizujGodzine(it)) }.getOrNull() } ?: return@forEachIndexed
                if (prefs.osoba != "W" && c.osoby.isNotEmpty() && prefs.osoba !in c.osoby) return@forEachIndexed
                val kiedy = LocalDateTime.of(d, godz)
                val opoznienie = Duration.between(teraz, kiedy)
                if (opoznienie.isNegative || opoznienie.toHours() > 36) return@forEachIndexed
                val id = (d.toString() + i).hashCode()
                val req = OneTimeWorkRequestBuilder<ReminderWorker>()
                    .setInitialDelay(opoznienie.toMinutes(), TimeUnit.MINUTES)
                    .addTag(TAG)
                    .setInputData(workDataOf("tytul" to c.tekst, "tekst" to (c.opis ?: ""), "id" to id))
                    .build()
                wm.enqueueUniqueWork("rem_${d}_$i", ExistingWorkPolicy.REPLACE, req)
            }
        }
        // „Na jutro” o 21:00 – do wszystkich.
        val dzis21 = LocalDateTime.of(dzis, LocalTime.of(NaJutro.GODZINA, 0))
        val nast = if (teraz.isBefore(dzis21)) dzis21 else dzis21.plusDays(1)
        val req = OneTimeWorkRequestBuilder<NaJutroWorker>()
            .setInitialDelay(Duration.between(teraz, nast).toMinutes().coerceAtLeast(0), TimeUnit.MINUTES)
            .addTag(TAG)
            .build()
        wm.enqueueUniqueWork("na_jutro", ExistingWorkPolicy.REPLACE, req)
    }

    /** "6:00" → "06:00". */
    fun normalizujGodzine(g: String): String = g.trim().let { if (it.length == 4 && it[1] == ':') "0$it" else it }
}
