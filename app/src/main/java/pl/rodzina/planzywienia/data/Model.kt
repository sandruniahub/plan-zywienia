package pl.rodzina.planzywienia.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Wspólny parser: nieznane pola są pomijane, więc nowsze pliki nie psują starszej aplikacji. */
val PlanJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
}

// ---------- Plan tygodnia: plan_RRRR-MM-DD_vN.json ----------

@Serializable
data class Plan(
    val schemat: Int = 1,
    val wersja: Int = 1,
    val zaktualizowano: String = "",
    val tydzien: Tydzien,
    val osoby: List<Osoba> = emptyList(),
    val dni: List<Dzien> = emptyList(),
    val sesje: List<Sesja> = emptyList(),
    val zakupy: Zakupy? = null,
)

@Serializable
data class Tydzien(
    val od: String,
    @SerialName("do") val doDnia: String,
    val tytul: String = "",
)

@Serializable
data class Osoba(
    val id: String,
    val imie: String,
)

@Serializable
data class Dzien(
    val data: String,
    val notatka: String? = null,
    val posilki: List<Posilek> = emptyList(),
    val czynnosci: List<Czynnosc> = emptyList(),
)

@Serializable
data class Posilek(
    val typ: String,
    val godz: String? = null,
    val miejsce: String? = null,
    val nazwa: String? = null,
    @SerialName("przepis_id") val przepisId: String? = null,
    @SerialName("partia_id") val partiaId: String? = null,
    /** Klucz = id osoby (S, P, L), wartość = opis porcji, np. "300 g". */
    val porcje: Map<String, String> = emptyMap(),
    val uwagi: String? = null,
)

@Serializable
data class Czynnosc(
    val godz: String? = null,
    /** gotowanie | rozmrazanie | termos | lunchbox | zakupy | inne */
    val rodzaj: String = "inne",
    val tekst: String,
    val opis: String? = null,
    @SerialName("przepis_id") val przepisId: String? = null,
    @SerialName("partia_id") val partiaId: String? = null,
    /** Puste = dotyczy wszystkich. */
    val osoby: List<String> = emptyList(),
)

@Serializable
data class Sesja(
    val data: String,
    val tytul: String? = null,
    @SerialName("czas_min") val czasMin: Int? = null,
    val partie: List<Partia> = emptyList(),
    val kroki: List<Krok> = emptyList(),
)

@Serializable
data class Partia(
    @SerialName("partia_id") val partiaId: String,
    @SerialName("przepis_id") val przepisId: String,
    val mnoznik: Double = 1.0,
    val jemy: List<String> = emptyList(),
    val przechowywanie: String? = null,
)

@Serializable
data class Krok(
    val nr: Int,
    val tekst: String,
    val min: Int? = null,
    @SerialName("przepis_id") val przepisId: String? = null,
)

@Serializable
data class Zakupy(
    @SerialName("keep_url") val keepUrl: String? = null,
    val dzialy: List<Dzial> = emptyList(),
)

@Serializable
data class Dzial(
    val nazwa: String,
    val pozycje: List<String> = emptyList(),
)

// ---------- Baza przepisów: przepisy_vN.json ----------

@Serializable
data class BazaPrzepisow(
    val schemat: Int = 1,
    val wersja: Int = 1,
    val przepisy: List<Przepis> = emptyList(),
)

@Serializable
data class Przepis(
    val id: String,
    val nazwa: String,
    val zrodlo: String? = null,
    @SerialName("porcje_bazowe") val porcjeBazowe: Int? = null,
    @SerialName("czas_min") val czasMin: Int? = null,
    val skladniki: List<Skladnik> = emptyList(),
    val kroki: List<KrokPrzepisu> = emptyList(),
    val przechowywanie: String? = null,
    @SerialName("nasze_zmiany") val naszeZmiany: String? = null,
    @SerialName("temp_kontrola") val tempKontrola: String? = null,
    val znaczniki: List<String> = emptyList(),
)

@Serializable
data class Skladnik(
    val nazwa: String,
    val ilosc: Double? = null,
    val jednostka: String? = null,
    val uwagi: String? = null,
    /** Część przepisu, np. "Sos" – do grupowania na liście. */
    val grupa: String? = null,
)

@Serializable
data class KrokPrzepisu(
    val tekst: String,
    val min: Int? = null,
)
