package pl.rodzina.planzywienia.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import pl.rodzina.planzywienia.BuildConfig
import java.io.File
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Wspólny arkusz Google (od 1.0.10) – aplikacja internetowa Apps Script (narzedzia/arkusz/Kod.gs):
 *  - POST {token, ops:[…]} – dopisuje uwagi/oceny i stany odhaczeń,
 *  - GET ?token=…&typ=stan – zwraca aktualne odhaczenia i średnie oceny przepisów.
 * Pusty ARKUSZ_URL = funkcje wyłączone.
 */
object Arkusz {
    val wlaczony: Boolean get() = BuildConfig.ARKUSZ_URL.isNotBlank()

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS) // Apps Script potrafi „rozgrzewać się” kilka sekund
        .followRedirects(true)             // /exec odpowiada przekierowaniem 302 do googleusercontent.com
        .build()

    /** Wysyła paczkę operacji. Rzuca wyjątek, gdy serwer nie potwierdził zapisu. */
    fun wyslij(ops: List<JsonObject>) {
        val body = buildJsonObject {
            put("token", BuildConfig.ARKUSZ_TOKEN)
            putJsonArray("ops") { ops.forEach { add(it) } }
        }.toString()
        val req = Request.Builder()
            .url(BuildConfig.ARKUSZ_URL)
            .post(body.toRequestBody("text/plain; charset=utf-8".toMediaType())) // text/plain – bez preflight i bez problemów z e.postData
            .build()
        http.newCall(req).execute().use { r ->
            val txt = r.body?.string().orEmpty()
            if (!r.isSuccessful || !txt.contains("\"ok\":true")) throw IOException("Arkusz: HTTP ${r.code} ${txt.take(200)}")
        }
    }

    /** Pobiera wspólny stan (odhaczenia + oceny). */
    fun pobierzStan(): StanArkusza {
        val url = BuildConfig.ARKUSZ_URL.toHttpUrl().newBuilder()
            .addQueryParameter("token", BuildConfig.ARKUSZ_TOKEN)
            .addQueryParameter("typ", "stan")
            .build()
        val req = Request.Builder().url(url).get().build()
        http.newCall(req).execute().use { r ->
            val txt = r.body?.string().orEmpty()
            if (!r.isSuccessful) throw IOException("Arkusz: HTTP ${r.code}")
            return PlanJson.decodeFromString(StanArkusza.serializer(), txt)
        }
    }

    // ---------- operacje ----------

    fun opUwaga(
        data: String, posilek: String, godz: String?, danie: String, przepisId: String?,
        osoba: String, ocena: Int, tagi: List<String>, tekst: String, planWersja: String,
    ): JsonObject = buildJsonObject {
        put("typ", "uwaga")
        put("id", UUID.randomUUID().toString())
        put("czas", System.currentTimeMillis())
        put("data", data)
        put("posilek", posilek)
        put("godz", godz ?: "")
        put("danie", danie)
        put("przepis_id", przepisId ?: "")
        put("osoba", osoba)
        put("ocena", ocena)
        putJsonArray("tagi") { tagi.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) } }
        put("tekst", tekst)
        put("plan", planWersja)
    }

    fun opOdhacz(klucz: String, stan: Boolean, kto: String): JsonObject = buildJsonObject {
        put("typ", "odhacz")
        put("klucz", klucz)
        put("stan", if (stan) 1 else 0)
        put("czas", System.currentTimeMillis())
        put("kto", kto)
    }
}

@Serializable
data class StanArkusza(
    val ok: Boolean = false,
    /** klucz → 1 (odhaczone) / 0 (odznaczone) – ostatni zapis wygrywa. */
    val odhaczone: Map<String, Int> = emptyMap(),
    /** przepis_id → [suma ocen, liczba ocen]. */
    val oceny: Map<String, List<Int>> = emptyMap(),
)

/** Ocena przepisu wyliczona z arkusza. */
data class Ocena(val srednia: Double, val liczba: Int)

/**
 * Kolejka operacji czekających na wysłanie (plik kolejka.json) i ostatni stan arkusza (arkusz_stan.json).
 * Kolejka przeżywa aktualizacje aplikacji i brak internetu.
 */
class LokalnyArkusz(context: Context) {
    private val kolejka = File(context.filesDir, "kolejka.json")
    private val stanPlik = File(context.filesDir, "arkusz_stan.json")
    private val ser = ListSerializer(JsonObject.serializer())

    @Synchronized fun dodaj(op: JsonObject) {
        zapisz(wczytaj() + op)
    }

    @Synchronized fun wczytaj(): List<JsonObject> =
        runCatching { PlanJson.decodeFromString(ser, kolejka.readText()) }.getOrDefault(emptyList())

    /** Usuwa z kolejki operacje już wysłane (pierwsze [n]). */
    @Synchronized fun usunPierwsze(n: Int) {
        zapisz(wczytaj().drop(n))
    }

    /** Klucze odhaczeń, które czekają na wysłanie – ich lokalny stan jest ważniejszy niż arkusz. */
    @Synchronized fun oczekujaceKlucze(): Set<String> = wczytaj()
        .filter { it["typ"]?.toString()?.trim('"') == "odhacz" }
        .mapNotNull { it["klucz"]?.toString()?.trim('"') }
        .toSet()

    fun liczbaUwagWKolejce(): Int = wczytaj().count { it["typ"]?.toString()?.trim('"') == "uwaga" }

    private fun zapisz(l: List<JsonObject>) {
        val tmp = File(kolejka.path + ".tmp")
        tmp.writeText(PlanJson.encodeToString(ser, l))
        tmp.renameTo(kolejka)
    }

    fun zapiszStan(s: StanArkusza) {
        stanPlik.writeText(PlanJson.encodeToString(StanArkusza.serializer(), s))
    }

    fun stan(): StanArkusza =
        runCatching { PlanJson.decodeFromString(StanArkusza.serializer(), stanPlik.readText()) }.getOrDefault(StanArkusza())

    fun oceny(): Map<String, Ocena> = stan().oceny.mapNotNull { (id, v) ->
        val suma = v.getOrNull(0) ?: return@mapNotNull null
        val n = v.getOrNull(1) ?: return@mapNotNull null
        if (n <= 0) null else id to Ocena(suma.toDouble() / n, n)
    }.toMap()

    /**
     * Łączy odhaczenia z telefonu ze stanem z arkusza: dla kluczy z arkusza decyduje arkusz,
     * chyba że zmiana z telefonu jeszcze czeka w kolejce.
     */
    fun polacz(lokalne: Set<String>, s: StanArkusza): Set<String> {
        val czeka = oczekujaceKlucze()
        val wynik = lokalne.toMutableSet()
        for ((k, v) in s.odhaczone) {
            if (k in czeka) continue
            if (v == 1) wynik += k else wynik -= k
        }
        return wynik
    }
}
