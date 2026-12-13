package pl.rodzina.planzywienia.work

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import pl.rodzina.planzywienia.MainActivity
import pl.rodzina.planzywienia.R

/**
 * Minutniki kuchenne (od 1.0.10): działają w tle (alarm systemowy), kilka naraz,
 * z odliczaniem w powiadomieniu i dzwonkiem alarmu na końcu.
 */
object Minutniki {
    data class Aktywny(val id: String, val nazwa: String, val koniec: Long)

    const val KANAL_TRWA = "minutnik_trwa"
    const val KANAL_KONIEC = "minutnik_koniec_v1"
    private const val AKCJA_KONIEC = "pl.rodzina.planzywienia.MINUTNIK_KONIEC"
    private const val AKCJA_STOP = "pl.rodzina.planzywienia.MINUTNIK_STOP"

    private val _lista = MutableStateFlow<List<Aktywny>>(emptyList())
    val lista: StateFlow<List<Aktywny>> = _lista.asStateFlow()
    @Volatile private var wczytane = false

    fun utworzKanaly(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(KANAL_TRWA, "Minutniki – odliczanie", NotificationManager.IMPORTANCE_LOW)
                .apply { description = "Trwające minutniki kuchenne"; setShowBadge(false) }
        )
        nm.createNotificationChannel(
            NotificationChannel(KANAL_KONIEC, "Minutniki – koniec", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Dzwonek po upływie czasu"
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
                )
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 600, 300, 600, 300, 600)
            }
        )
    }

    fun wczytaj(context: Context) {
        if (wczytane) return
        wczytane = true
        val teraz = System.currentTimeMillis()
        val l = sp(context).getStringSet("lista", emptySet()).orEmpty().mapNotNull { linia ->
            val cz = linia.split('\t', limit = 3)
            if (cz.size < 3) null else Aktywny(cz[0], cz[2], cz[1].toLongOrNull() ?: return@mapNotNull null)
        }.filter { it.koniec > teraz - 60_000 }
        _lista.value = l.sortedBy { it.koniec }
        zapisz(context)
    }

    fun aktywny(id: String): Aktywny? = _lista.value.firstOrNull { it.id == id }

    fun start(context: Context, id: String, nazwa: String, minuty: Int) {
        wczytaj(context)
        val koniec = System.currentTimeMillis() + minuty * 60_000L
        val m = Aktywny(id, nazwa, koniec)
        _lista.value = (_lista.value.filterNot { it.id == id } + m).sortedBy { it.koniec }
        zapisz(context)
        ustawAlarm(context, m)
        pokazOdliczanie(context, m)
    }

    fun stop(context: Context, id: String) {
        wczytaj(context)
        _lista.value = _lista.value.filterNot { it.id == id }
        zapisz(context)
        val am = context.getSystemService(AlarmManager::class.java)
        am.cancel(piKoniec(context, id, ""))
        NotificationManagerCompat.from(context).cancel(idPowiadomienia(id))
        NotificationManagerCompat.from(context).cancel(idPowiadomienia(id) + 1)
    }

    /** Wywoływane przez alarm. */
    internal fun koniec(context: Context, id: String, nazwa: String) {
        wczytaj(context)
        _lista.value = _lista.value.filterNot { it.id == id }
        zapisz(context)
        val nmc = NotificationManagerCompat.from(context)
        nmc.cancel(idPowiadomienia(id))
        if (!mozna(context)) return
        val n = NotificationCompat.Builder(context, KANAL_KONIEC)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle("Minutnik: koniec")
            .setContentText(nazwa)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setContentIntent(piAplikacja(context))
            .setDeleteIntent(piStop(context, id))
            .addAction(0, "Wyłącz", piStop(context, id))
            .setAutoCancel(true)
            .build()
        n.flags = n.flags or Notification.FLAG_INSISTENT // dzwoni, dopóki ktoś nie wyłączy
        nmc.notify(idPowiadomienia(id) + 1, n)
    }

    private fun ustawAlarm(context: Context, m: Aktywny) {
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = piKoniec(context, m.id, m.nazwa)
        val dokladny = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
        if (dokladny) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, m.koniec, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, m.koniec, pi)
    }

    private fun pokazOdliczanie(context: Context, m: Aktywny) {
        if (!mozna(context)) return
        val n = NotificationCompat.Builder(context, KANAL_TRWA)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle("Minutnik")
            .setContentText(m.nazwa)
            .setWhen(m.koniec)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(piAplikacja(context))
            .addAction(0, "Zatrzymaj", piStop(context, m.id))
            .build()
        NotificationManagerCompat.from(context).notify(idPowiadomienia(m.id), n)
    }

    private fun mozna(context: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun idPowiadomienia(id: String) = 50_000 + (id.hashCode() and 0x3FFF) * 2

    private fun piKoniec(context: Context, id: String, nazwa: String): PendingIntent {
        val i = Intent(context, MinutnikReceiver::class.java).setAction(AKCJA_KONIEC)
            .setData(android.net.Uri.parse("minutnik://" + android.net.Uri.encode(id)))
            .putExtra("id", id).putExtra("nazwa", nazwa)
        return PendingIntent.getBroadcast(context, 0, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun piStop(context: Context, id: String): PendingIntent {
        val i = Intent(context, MinutnikReceiver::class.java).setAction(AKCJA_STOP)
            .setData(android.net.Uri.parse("minutnik-stop://" + android.net.Uri.encode(id)))
            .putExtra("id", id)
        return PendingIntent.getBroadcast(context, 0, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun piAplikacja(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE,
    )

    private fun sp(context: Context) = context.getSharedPreferences("minutniki", Context.MODE_PRIVATE)

    private fun zapisz(context: Context) {
        sp(context).edit().putStringSet("lista", _lista.value.map { "${it.id}\t${it.koniec}\t${it.nazwa}" }.toSet()).apply()
    }

    internal fun obsluz(context: Context, intent: Intent) {
        val id = intent.getStringExtra("id") ?: return
        when (intent.action) {
            AKCJA_KONIEC -> koniec(context, id, intent.getStringExtra("nazwa") ?: "Czas minął")
            AKCJA_STOP -> stop(context, id)
        }
    }
}

class MinutnikReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Minutniki.obsluz(context, intent)
}
