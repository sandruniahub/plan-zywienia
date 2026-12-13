package pl.rodzina.planzywienia.data

import android.content.Context

/** Ustawienia zapisywane tylko na tym telefonie. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("plan_zywienia", Context.MODE_PRIVATE)

    /** "W" = wszyscy, albo id osoby z planu (S, P, L). */
    var osoba: String
        get() = sp.getString("osoba", "W") ?: "W"
        set(v) = sp.edit().putString("osoba", v).apply()

    /** "auto" (jak telefon), "jasny", "ciemny". */
    var motyw: String
        get() = sp.getString("motyw", "auto") ?: "auto"
        set(v) = sp.edit().putString("motyw", v).apply()

    /** Ekran nie gaśnie, gdy aplikacja jest na wierzchu (od 1.0.11). */
    var ekranWlaczony: Boolean
        get() = sp.getBoolean("ekran_wlaczony", false)
        set(v) = sp.edit().putBoolean("ekran_wlaczony", v).apply()

    var powiadomienia: Boolean
        get() = sp.getBoolean("powiadomienia", true)
        set(v) = sp.edit().putBoolean("powiadomienia", v).apply()

    var ostatniaSynchronizacja: Long
        get() = sp.getLong("ostatnia_sync", 0L)
        set(v) = sp.edit().putLong("ostatnia_sync", v).apply()

    /** Odhaczone czynności, składniki i kroki (klucze tekstowe). */
    var odhaczone: Set<String>
        get() = sp.getStringSet("odhaczone", emptySet())?.toSet() ?: emptySet()
        set(v) = sp.edit().putStringSet("odhaczone", v.toSet()).apply()

    fun nowaWersja(): NowaWersja? {
        val nazwa = sp.getString("apk_nazwa", null) ?: return null
        return NowaWersja(nazwa, sp.getInt("apk_kod", 0), sp.getString("apk_link", "") ?: "", sp.getString("apk_id", "") ?: "")
    }

    fun zapiszNowaWersje(w: NowaWersja?) {
        sp.edit().apply {
            if (w == null) {
                remove("apk_nazwa"); remove("apk_kod"); remove("apk_link"); remove("apk_id")
            } else {
                putString("apk_nazwa", w.nazwa); putInt("apk_kod", w.kod); putString("apk_link", w.link); putString("apk_id", w.id)
            }
        }.apply()
    }
}
