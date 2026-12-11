@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package pl.rodzina.planzywienia.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import pl.rodzina.planzywienia.UiState
import pl.rodzina.planzywienia.data.Plan
import pl.rodzina.planzywienia.data.Posilek
import pl.rodzina.planzywienia.work.Przypomnienia
import java.time.LocalDate

private val WierszeTygodnia = listOf(
    "sniadanie" to "Śniad.",
    "ii_sniadanie" to "II śn.",
    "obiad" to "Obiad",
    "podwieczorek" to "Podw.",
    "kolacja" to "Kolacja",
    "przekaska" to "Przek.",
)
private val SzerEtykiety = 54.dp
private val SzerDnia = 132.dp
private val SzerPustego = 38.dp
private val Odstep = 4.dp
private val Zaokr = RoundedCornerShape(10.dp)

/** Dane tygodnia po filtrze osoby – wspólne dla widoku Siatka i Dni. */
private class Tydz(val plan: Plan, val osoba: String) {
    val dni: List<LocalDate> = run {
        val od = runCatching { LocalDate.parse(plan.tydzien.od) }.getOrNull()
        val doD = runCatching { LocalDate.parse(plan.tydzien.doDnia) }.getOrNull()
        if (od == null || doD == null) emptyList()
        else generateSequence(od) { it.plusDays(1) }.takeWhile { !it.isAfter(doD) }.toList()
    }

    fun wszystkie(d: LocalDate): List<Posilek> = plan.dni.firstOrNull { it.data == d.toString() }?.posilki.orEmpty()

    fun posilki(d: LocalDate): List<Posilek> = wszystkie(d)
        .filter { p -> osoba == "W" || p.porcje.isEmpty() || p.porcje.containsKey(osoba) }

    /** Dzień bez żadnych posiłków (np. niedziela – tylko gotowanie). */
    fun pusty(d: LocalDate) = wszystkie(d).isEmpty()

    val typy = WierszeTygodnia.filter { (typ, _) -> dni.any { d -> posilki(d).any { it.typ.equals(typ, true) } } }

    /** Najczęstsza godzina danego posiłku – pokazywana przy nazwie wiersza. */
    val typowaGodzina: Map<String, String> = typy.associate { (typ, _) ->
        typ to (dni.flatMap { d -> posilki(d).filter { it.typ.equals(typ, true) } }
            .mapNotNull { it.godz }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: "")
    }
}

@Composable
fun EkranTydzien(
    stan: UiState,
    onDzien: (LocalDate) -> Unit,
    onSesja: (String) -> Unit,
    onPrzepis: (String, String?) -> Unit,
) {
    val a = LocalAkcenty.current
    val dzis = LocalDate.now()
    val plany = stan.dane.plany.sortedBy { it.tydzien.od }
    // Startowo: tydzień obejmujący dziś, potem najbliższy przyszły, na końcu ostatni.
    val startowy = plany.indexOfFirst { it == stan.dane.planNa(dzis) }.takeIf { it >= 0 }
        ?: plany.indexOfFirst { runCatching { LocalDate.parse(it.tydzien.od).isAfter(dzis) }.getOrDefault(false) }.takeIf { it >= 0 }
        ?: (plany.size - 1)
    var wybrany by rememberSaveable(plany.size) { mutableStateOf(startowy) }
    var widok by rememberSaveable { mutableStateOf("siatka") }
    var osoba by rememberSaveable { mutableStateOf(stan.osoba) }
    val plan = plany.getOrNull(wybrany.coerceIn(0, (plany.size - 1).coerceAtLeast(0)))

    Column(Modifier.fillMaxSize()) {
        // Nagłówek: tytuł + przełącznik tygodni w jednej linii
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Tydzień", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            Row(
                Modifier.background(a.karta, RoundedCornerShape(20.dp)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { if (wybrany > 0) wybrany-- }, enabled = wybrany > 0) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Poprzedni tydzień")
                }
                Text(
                    plan?.let { "${zakres(it)} · v${it.wersja}" } ?: "brak planu",
                    style = MaterialTheme.typography.labelLarge,
                )
                IconButton(onClick = { if (wybrany < plany.size - 1) wybrany++ }, enabled = wybrany < plany.size - 1) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Następny tydzień")
                }
            }
        }
        // Widok i filtr osoby
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(widok == "siatka", { widok = "siatka" }, label = { Text("Siatka") }, modifier = Modifier.padding(end = 6.dp))
            FilterChip(widok == "dni", { widok = "dni" }, label = { Text("Dni") }, modifier = Modifier.padding(end = 8.dp))
            VerticalDivider(Modifier.height(24.dp).padding(end = 8.dp))
            WierszOsob(osobyPlanu(plan), osoba) { osoba = it }
        }
        if (plan == null) {
            Karta(Modifier.fillMaxWidth().padding(16.dp)) { Text("Brak planu.") }
            return@Column
        }
        val t = Tydz(plan, osoba)
        if (widok == "siatka") Siatka(t, stan, onDzien, onSesja, onPrzepis)
        else ListaDni(t, stan, onDzien, onSesja, onPrzepis)
    }
}

// ---------------- Widok: siatka ----------------

@Composable
private fun Siatka(t: Tydz, stan: UiState, onDzien: (LocalDate) -> Unit, onSesja: (String) -> Unit, onPrzepis: (String, String?) -> Unit) {
    val a = LocalAkcenty.current
    val przewijanie = rememberScrollState()
    val gestosc = LocalDensity.current
    val dzis = LocalDate.now()
    // Przewiń do dzisiejszego dnia, gdy siatka zna już swoją szerokość.
    LaunchedEffect(t.plan.tydzien.od, t.plan.wersja, t.osoba) {
        val i = t.dni.indexOf(dzis)
        if (i > 0) {
            val px = with(gestosc) {
                t.dni.take(i).sumOf { (if (t.pusty(it)) SzerPustego else SzerDnia).roundToPx() + Odstep.roundToPx() }
            }
            snapshotFlow { przewijanie.maxValue }.first { it > 0 && it < Int.MAX_VALUE }
            przewijanie.scrollTo(px.coerceAtMost(przewijanie.maxValue))
        }
    }

    Column(Modifier.fillMaxSize().padding(start = 8.dp)) {
        // Nagłówki dni – stoją w miejscu przy przewijaniu w dół
        Row(Modifier.height(IntrinsicSize.Min).padding(bottom = Odstep)) {
            Spacer(Modifier.width(SzerEtykiety))
            WierszPrzewijany(przewijanie) {
                t.dni.forEach { d -> NaglowekDnia(t, d, onDzien, onSesja) }
            }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Odstep),
        ) {
            t.typy.forEach { (typ, etykieta) ->
                Row(Modifier.height(IntrinsicSize.Min)) {
                    Column(Modifier.width(SzerEtykiety).padding(top = 6.dp, end = 4.dp)) {
                        Text(etykieta.uppercase(PL), style = MaterialTheme.typography.labelSmall, color = a.tekstPomocniczy)
                        Text(t.typowaGodzina[typ].orEmpty(), style = MaterialTheme.typography.labelSmall, color = a.tekstPomocniczy)
                    }
                    WierszPrzewijany(przewijanie) {
                        t.dni.forEach { d ->
                            if (t.pusty(d)) {
                                Spacer(Modifier.width(SzerPustego).fillMaxHeight().background(a.gotuj.tlo, Zaokr))
                            } else {
                                Komorka(t, d, t.posilki(d).filter { it.typ.equals(typ, true) }, t.typowaGodzina[typ], stan, onDzien, onPrzepis)
                            }
                        }
                    }
                }
            }
            Text(
                "Kolorowy pasek = ta sama partia. Kropki = posiłek tylko dla wskazanych osób. Pomarańczowa godzina = inna niż zwykle. Dotknij – dzień, przytrzymaj – przepis.",
                style = MaterialTheme.typography.bodySmall, color = a.tekstPomocniczy,
                modifier = Modifier.padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 16.dp),
            )
        }
    }
}

@Composable
private fun WierszPrzewijany(stan: ScrollState, content: @Composable () -> Unit) {
    Row(Modifier.horizontalScroll(stan), horizontalArrangement = Arrangement.spacedBy(Odstep)) {
        content()
        Spacer(Modifier.width(8.dp))
    }
}

@Composable
private fun NaglowekDnia(t: Tydz, d: LocalDate, onDzien: (LocalDate) -> Unit, onSesja: (String) -> Unit) {
    val a = LocalAkcenty.current
    val sesja = t.plan.sesje.firstOrNull { it.data == d.toString() }
    val dzis = d == LocalDate.now()
    if (t.pusty(d)) {
        Column(
            Modifier.width(SzerPustego).fillMaxHeight().background(a.gotuj.tlo, Zaokr)
                .combinedClickable(onClick = { if (sesja != null) onSesja(sesja.data) else onDzien(d) })
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(dzienKrotki(d), style = MaterialTheme.typography.labelLarge, color = a.gotuj.tekst)
            Text("${d.dayOfMonth}", style = MaterialTheme.typography.labelLarge, color = a.gotuj.tekst)
            if (sesja != null) Text("gotow.", style = MaterialTheme.typography.labelSmall, color = a.gotuj.tekst)
        }
        return
    }
    val (tlo, tekst) = when {
        dzis -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        sesja != null -> a.gotuj.tlo to a.gotuj.tekst
        else -> a.karta to MaterialTheme.colorScheme.onSurface
    }
    Column(
        Modifier.width(SzerDnia).fillMaxHeight().background(tlo, Zaokr)
            .combinedClickable(onClick = { onDzien(d) }, onLongClick = { if (sesja != null) onSesja(sesja.data) })
            .padding(horizontal = 8.dp, vertical = 5.dp),
    ) {
        Text("${dzienKrotki(d)} ${d.dayOfMonth}.${d.monthValue}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = tekst)
        val pod = listOfNotNull(
            if (dzis) "dziś" else null,
            sesja?.let { "gotowanie" + (it.czasMin?.let { m -> " $m min" } ?: "") },
        ).joinToString(" · ")
        if (pod.isNotEmpty()) Text(pod, style = MaterialTheme.typography.labelSmall, color = tekst)
    }
}

@Composable
private fun Komorka(
    t: Tydz, d: LocalDate, posilki: List<Posilek>, typowa: String?, stan: UiState,
    onDzien: (LocalDate) -> Unit, onPrzepis: (String, String?) -> Unit,
) {
    val a = LocalAkcenty.current
    val kolor = posilki.firstNotNullOfOrNull { kolorPartii(t.plan, it.partiaId) }
    val zPrzepisem = posilki.firstOrNull { it.przepisId != null && stan.dane.przepisy.containsKey(it.przepisId) }
    Row(
        Modifier.width(SzerDnia).fillMaxHeight().background(a.karta, Zaokr)
            .combinedClickable(
                onClick = { onDzien(d) },
                onLongClick = { zPrzepisem?.let { onPrzepis(it.przepisId!!, it.partiaId) } },
            ),
    ) {
        if (kolor != null) {
            Spacer(Modifier.width(4.dp).fillMaxHeight().background(kolor, RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp)))
        }
        Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            if (posilki.isEmpty()) {
                Text("—", style = MaterialTheme.typography.bodySmall, color = a.tekstPomocniczy)
                return@Column
            }
            val godz = posilki.first().godz
            if (godz != null && godz != typowa) {
                Text(godz, style = MaterialTheme.typography.labelSmall, color = a.gotuj.tekst)
            }
            posilki.forEach { p -> NazwaPosilku(t, p, stan) }
        }
    }
}

@Composable
private fun NazwaPosilku(t: Tydz, p: Posilek, stan: UiState) {
    val nazwa = p.nazwa ?: p.przepisId?.let { stan.dane.przepisy[it]?.nazwa } ?: "—"
    val osoby = p.porcje.keys.toList()
    val czesc = t.osoba == "W" && osoby.isNotEmpty() && osoby.size < osobyPlanu(t.plan).size
    Row(verticalAlignment = Alignment.Top) {
        if (czesc) {
            Row(Modifier.padding(top = 5.dp, end = 3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                osoby.forEach { KropkaOsoby(it) }
            }
        }
        Text(nazwa, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

// ---------------- Widok: lista dni ----------------

@Composable
private fun ListaDni(t: Tydz, stan: UiState, onDzien: (LocalDate) -> Unit, onSesja: (String) -> Unit, onPrzepis: (String, String?) -> Unit) {
    val a = LocalAkcenty.current
    val dzis = LocalDate.now()
    val przewijanie = rememberScrollState()
    Column(
        Modifier.fillMaxSize().verticalScroll(przewijanie).padding(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        t.dni.forEach { d ->
            val sesja = t.plan.sesje.firstOrNull { it.data == d.toString() }
            val dzisDzien = d == dzis
            Column(
                Modifier.fillMaxWidth()
                    .background(if (dzisDzien) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else a.karta, RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(dataDluga(d).replaceFirstChar { it.titlecase(PL) }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f).combinedClickable(onClick = { onDzien(d) }))
                    if (dzisDzien) Etykieta("DZIŚ", a.lunchbox, Modifier.padding(start = 6.dp))
                }
                if (sesja != null) {
                    Box(Modifier.fillMaxWidth().background(a.gotuj.tlo, RoundedCornerShape(10.dp))
                        .combinedClickable(onClick = { onSesja(sesja.data) }).padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text("Gotowanie" + (sesja.czasMin?.let { " · $it min" } ?: "") + " – otwórz plan",
                            style = MaterialTheme.typography.labelLarge, color = a.gotuj.tekst)
                    }
                }
                val posilki = t.posilki(d).sortedBy { it.godz?.let { g -> Przypomnienia.normalizujGodzine(g) } ?: "99" }
                if (posilki.isEmpty() && sesja == null) {
                    Text("Brak posiłków w planie.", style = MaterialTheme.typography.bodySmall, color = a.tekstPomocniczy)
                }
                posilki.forEach { p ->
                    val kolor = kolorPartii(t.plan, p.partiaId)
                    val przepis = p.przepisId?.takeIf { stan.dane.przepisy.containsKey(it) }
                    Row(
                        Modifier.fillMaxWidth().height(IntrinsicSize.Min)
                            .combinedClickable(
                                onClick = { onDzien(d) },
                                onLongClick = { przepis?.let { onPrzepis(it, p.partiaId) } },
                            ),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Spacer(Modifier.width(4.dp).fillMaxHeight().background(kolor ?: a.obramowanie, RoundedCornerShape(2.dp)))
                        Column(Modifier.width(66.dp).padding(start = 8.dp)) {
                            Text(p.godz ?: "", style = MaterialTheme.typography.labelLarge)
                            Text(nazwaPosilku(p.typ), style = MaterialTheme.typography.labelSmall, color = a.tekstPomocniczy)
                        }
                        Column(Modifier.weight(1f)) {
                            NazwaPosilku(t, p, stan)
                            nazwaMiejsca(p.miejsce)?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = a.tekstPomocniczy) }
                        }
                    }
                }
            }
        }
        Text(
            "Dotknij – dzień z porcjami, przytrzymaj posiłek – przepis.",
            style = MaterialTheme.typography.bodySmall, color = a.tekstPomocniczy,
            modifier = Modifier.padding(bottom = 16.dp),
        )
    }
}
