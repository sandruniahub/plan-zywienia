package pl.rodzina.planzywienia.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import pl.rodzina.planzywienia.data.Plan
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

val PL: Locale = Locale.forLanguageTag("pl-PL")
private val fmtDlugi = DateTimeFormatter.ofPattern("EEEE, d MMMM", PL)

fun dataDluga(d: LocalDate): String = fmtDlugi.format(d)

fun dzienKrotki(d: LocalDate): String = when (d.dayOfWeek) {
    DayOfWeek.MONDAY -> "Pn"
    DayOfWeek.TUESDAY -> "Wt"
    DayOfWeek.WEDNESDAY -> "Śr"
    DayOfWeek.THURSDAY -> "Cz"
    DayOfWeek.FRIDAY -> "Pt"
    DayOfWeek.SATURDAY -> "Sb"
    else -> "Nd"
}

/** "pn 7.12" */
fun dzienIData(d: LocalDate): String = "${dzienKrotki(d).lowercase(PL)} ${d.dayOfMonth}.${d.monthValue}"

/** Lista dni → "pn–wt" lub "pn, śr". */
fun zakresDni(dni: List<String>): String {
    val daty = dni.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.sorted()
    if (daty.isEmpty()) return ""
    val ciagle = daty.zipWithNext().all { (a, b) -> b == a.plusDays(1) }
    return if (daty.size > 1 && ciagle) "${dzienKrotki(daty.first()).lowercase(PL)}–${dzienKrotki(daty.last()).lowercase(PL)}"
    else daty.joinToString(", ") { dzienKrotki(it).lowercase(PL) }
}

fun nazwaPosilku(typ: String): String = when (typ.lowercase(PL)) {
    "sniadanie", "śniadanie" -> "Śniadanie"
    "ii_sniadanie", "ii śniadanie", "drugie_sniadanie" -> "II śniadanie"
    "obiad" -> "Obiad"
    "podwieczorek" -> "Podwieczorek"
    "kolacja" -> "Kolacja"
    "przekaska" -> "Przekąska"
    else -> typ.replaceFirstChar { it.titlecase(PL) }
}

fun nazwaMiejsca(m: String?): String? = when (m?.lowercase(PL)) {
    null, "" -> null
    "dom" -> "dom"
    "termos" -> "termos"
    "lunchbox" -> "lunchbox"
    "szkola", "szkoła" -> "szkoła"
    "praca" -> "praca"
    else -> m
}

/** Ilość po przemnożeniu przez mnożnik partii. Gramy – liczby, łyżki/sztuki – ułamki ¼ ½ ¾. */
fun formatIlosc(ilosc: Double?, mnoznik: Double, jednostka: String?): String {
    if (ilosc == null) return jednostka.orEmpty()
    val x = ilosc * mnoznik
    val dziesietne = jednostka?.lowercase(PL) in setOf("g", "kg", "ml", "l", "dag")
    val liczba = if (dziesietne) {
        if (x >= 50) ((x / 5).roundToInt() * 5).toString()
        else if (x == floor(x)) x.toInt().toString()
        else String.format(PL, "%.1f", x)
    } else {
        val r = (x * 4).roundToInt() / 4.0
        val cale = floor(r).toInt()
        val ulamek = when (r - cale) {
            0.25 -> "¼"; 0.5 -> "½"; 0.75 -> "¾"; else -> ""
        }
        when {
            cale == 0 && ulamek.isEmpty() -> "szczypta"
            cale == 0 -> ulamek
            else -> "$cale$ulamek"
        }
    }
    return if (jednostka.isNullOrBlank()) liczba else "$liczba $jednostka"
}

fun formatMnoznik(m: Double): String =
    if (m == floor(m)) "×${m.toInt()}" else "×" + String.format(PL, "%.1f", m)

/** Kolory pasków partii – ta sama partia ma ten sam kolor w całym tygodniu. */
val KoloryPartii = listOf(
    Color(0xFF2F6B55), Color(0xFFC4552D), Color(0xFF2D6E96), Color(0xFFB8860B),
    Color(0xFF7A4AA0), Color(0xFF8E2F2C), Color(0xFF4F7F2A), Color(0xFF5B6B64),
)

fun kolorPartii(plan: Plan?, partiaId: String?): Color? {
    if (plan == null || partiaId == null) return null
    val kolejnosc = plan.sesje.flatMap { s -> s.partie.map { it.partiaId } }.distinct()
    val i = kolejnosc.indexOf(partiaId)
    return if (i < 0) null else KoloryPartii[i % KoloryPartii.size]
}

fun plakietkaRodzaju(rodzaj: String, a: Akcenty): Pair<String, Plakietka> = when (rodzaj.lowercase(PL)) {
    "gotowanie" -> "GOTUJ" to a.gotuj
    "rozmrazanie" -> "ROZMRÓŹ" to a.rozmroz
    "termos" -> "TERMOS" to a.termos
    "lunchbox" -> "LUNCHBOX" to a.lunchbox
    "zakupy" -> "ZAKUPY" to a.lunchbox
    else -> "ZADANIE" to Plakietka(Color(0x1F808080), a.tekstPomocniczy)
}

@Composable
fun Etykieta(tekst: String, p: Plakietka, modifier: Modifier = Modifier) {
    Text(
        tekst,
        style = MaterialTheme.typography.labelSmall,
        color = p.tekst,
        modifier = modifier
            .background(p.tlo, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
fun KropkaOsoby(id: String) {
    val c = LocalAkcenty.current.kropkiOsob[id] ?: MaterialTheme.colorScheme.outline
    Box(Modifier.size(10.dp).background(c, CircleShape))
}

@Composable
fun Karta(modifier: Modifier = Modifier, ramka: Color? = null, content: @Composable () -> Unit) {
    val a = LocalAkcenty.current
    Box(
        modifier
            .background(a.karta, RoundedCornerShape(18.dp))
            .border(if (ramka != null) 2.dp else 1.dp, ramka ?: a.obramowanie, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) { content() }
}

/** Przycisk-minutnik przy kroku z czasem. */
@Composable
fun Minutnik(minuty: Int) {
    var koniec by remember { mutableStateOf<Long?>(null) }
    var teraz by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(koniec) {
        val k = koniec ?: return@LaunchedEffect
        while (true) {
            teraz = System.currentTimeMillis()
            if (teraz >= k) break
            delay(500)
        }
    }
    val k = koniec
    val napis = when {
        k == null -> "$minuty:00"
        teraz >= k -> "Koniec"
        else -> {
            val s = max(0L, (k - teraz) / 1000)
            "%d:%02d".format(s / 60, s % 60)
        }
    }
    OutlinedButton(onClick = { koniec = if (k == null) System.currentTimeMillis() + minuty * 60_000L else null }) {
        Text(napis, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun WierszOsob(osoby: List<Pair<String, String>>, wybrana: String, onWybierz: (String) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        ChipOsoby("W", "Wszyscy", wybrana == "W", onWybierz)
        osoby.forEach { (id, imie) -> ChipOsoby(id, imie, wybrana == id, onWybierz) }
    }
}
