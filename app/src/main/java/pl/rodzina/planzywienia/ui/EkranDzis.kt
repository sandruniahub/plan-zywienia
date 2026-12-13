@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package pl.rodzina.planzywienia.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import pl.rodzina.planzywienia.UiState
import pl.rodzina.planzywienia.data.Czynnosc
import pl.rodzina.planzywienia.data.Plan
import pl.rodzina.planzywienia.data.Posilek
import java.time.LocalDate

@Composable
fun ChipOsoby(id: String, imie: String, wybrana: Boolean, onWybierz: (String) -> Unit) {
    val ikona: (@Composable () -> Unit)? = if (id != "W") {
        { KropkaOsoby(id) }
    } else null
    FilterChip(
        selected = wybrana,
        onClick = { onWybierz(id) },
        label = { Text(imie) },
        leadingIcon = ikona,
        modifier = Modifier.padding(end = 6.dp),
    )
}

fun osobyPlanu(plan: Plan?): List<Pair<String, String>> =
    plan?.osoby?.map { it.id to it.imie }?.takeIf { it.isNotEmpty() }
        ?: listOf("S" to "Sandra", "P" to "Patryk", "L" to "Lidzia")

fun kluczCzynnosci(data: String, i: Int, c: Czynnosc) = "cz|$data|$i|${c.tekst.hashCode()}"

@Composable
fun EkranDzis(
    stan: UiState,
    dzien: LocalDate,
    onDzien: (LocalDate) -> Unit,
    onOsoba: (String) -> Unit,
    onPrzelacz: (String) -> Unit,
    onPrzepis: (String, String?) -> Unit,
    onSesja: (String) -> Unit,
    onUstawienia: () -> Unit,
    onAktualizuj: () -> Unit = {},
    onDodajUwage: (kotlinx.serialization.json.JsonObject) -> Unit = {},
) {
    val dane = stan.dane
    val plan = dane.planNa(dzien)
    val dzienPlanu = dane.dzien(dzien)
    val a = LocalAkcenty.current
    val dzis = LocalDate.now()
    val tytul = when (dzien) {
        dzis -> "Dziś"
        dzis.plusDays(1) -> "Jutro"
        dzis.minusDays(1) -> "Wczoraj"
        else -> dzienKrotki(dzien) + " " + dzien.dayOfMonth + "." + dzien.monthValue
    }
    val osoba = stan.osoba
    val czynnosci = dzienPlanu?.czynnosci.orEmpty().withIndex()
        .filter { (_, c) -> osoba == "W" || c.osoby.isEmpty() || osoba in c.osoby }
    val posilki = dzienPlanu?.posilki.orEmpty()
        .filter { p -> osoba == "W" || p.porcje.isEmpty() || p.porcje.containsKey(osoba) }
        .sortedBy { it.godz?.let { g -> pl.rodzina.planzywienia.work.Przypomnienia.normalizujGodzine(g) } ?: "99" }
    val sesjaDzis = plan?.sesje?.firstOrNull { it.data == dzien.toString() }
    var uwagaDo by remember { mutableStateOf<Posilek?>(null) }
    uwagaDo?.let { p -> DialogUwagi(p, dzien, plan, stan, onDodajUwage) { uwagaDo = null } }

    LazyColumn(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(dataDluga(dzien).uppercase(PL), style = MaterialTheme.typography.labelMedium, color = a.tekstPomocniczy)
                    Text(tytul, style = MaterialTheme.typography.headlineLarge)
                }
                FilledTonalIconButton(onClick = { onDzien(dzien.minusDays(1)) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Poprzedni dzień")
                }
                FilledTonalIconButton(onClick = { onDzien(dzien.plusDays(1)) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Następny dzień")
                }
                FilledTonalIconButton(onClick = onUstawienia) {
                    Icon(Icons.Filled.Settings, contentDescription = "Ustawienia")
                }
            }
        }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                WierszOsob(osobyPlanu(plan), osoba, onOsoba)
            }
        }
        if (dane.demo) item { Baner("Dane przykładowe. Prawdziwy plan pojawi się po pierwszej synchronizacji z Dyskiem Google.") }
        dane.nowaAplikacja?.let { nowa ->
            item {
                Baner("Dostępna nowa wersja aplikacji (${nowa.nazwa.removePrefix("PlanZywienia-").removeSuffix(".apk")}).", "Zainstaluj") { onAktualizuj() }
            }
        }
        if (dzienPlanu == null) {
            item {
                Karta(Modifier.fillMaxWidth()) {
                    Text(
                        if (plan == null) "Brak planu na ten dzień. Nowy plan pojawi się po jego zatwierdzeniu."
                        else "Na ten dzień plan nie przewiduje posiłków (np. niedziela – dzień wolny od planu).",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        if (sesjaDzis != null) {
            item {
                Karta(Modifier.fillMaxWidth().clickable { onSesja(sesjaDzis.data) }, ramka = a.gotuj.tekst) {
                    Column {
                        Etykieta("DZIEŃ GOTOWANIA", a.gotuj)
                        Spacer(Modifier.height(6.dp))
                        Text(sesjaDzis.tytul ?: "Sesja gotowania", style = MaterialTheme.typography.titleMedium)
                        Text(
                            listOfNotNull(
                                sesjaDzis.czasMin?.let { "ok. ${it / 60} h ${it % 60} min" },
                                "${sesjaDzis.partie.size} partie",
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall, color = a.tekstPomocniczy,
                        )
                        Text("Otwórz plan gotowania", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        }
        if (czynnosci.isNotEmpty()) {
            item {
                Karta(Modifier.fillMaxWidth()) {
                    Column {
                        Text("Do zrobienia", style = MaterialTheme.typography.titleMedium)
                        czynnosci.forEach { (i, c) ->
                            val klucz = kluczCzynnosci(dzien.toString(), i, c)
                            val zrobione = klucz in stan.odhaczone
                            val (napis, plak) = plakietkaRodzaju(c.rodzaj, a)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth().clickable { onPrzelacz(klucz) }.padding(vertical = 4.dp),
                            ) {
                                Checkbox(checked = zrobione, onCheckedChange = { onPrzelacz(klucz) })
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        listOfNotNull(c.godz, c.tekst).joinToString(" · "),
                                        style = MaterialTheme.typography.titleSmall,
                                        textDecoration = if (zrobione) TextDecoration.LineThrough else null,
                                        color = if (zrobione) a.tekstPomocniczy else MaterialTheme.colorScheme.onSurface,
                                    )
                                    c.opis?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = a.tekstPomocniczy) }
                                }
                                Etykieta(napis, plak)
                            }
                        }
                    }
                }
            }
        }
        items(posilki) { p -> KartaPosilku(p, plan, stan, onPrzepis, onUwaga = { uwagaDo = p }) }
        dzienPlanu?.notatka?.let { n -> item { Text(n, style = MaterialTheme.typography.bodySmall, color = a.tekstPomocniczy) } }
    }
}

@Composable
private fun KartaPosilku(p: Posilek, plan: Plan?, stan: UiState, onPrzepis: (String, String?) -> Unit, onUwaga: () -> Unit) {
    val a = LocalAkcenty.current
    val przepis = p.przepisId?.let { stan.dane.przepisy[it] }
    val nazwa = p.nazwa ?: przepis?.nazwa ?: "—"
    val kolor = kolorPartii(plan, p.partiaId)
    Row {
        Text(
            p.godz ?: "",
            style = MaterialTheme.typography.labelLarge,
            color = a.tekstPomocniczy,
            modifier = Modifier.width(48.dp).padding(top = 14.dp, end = 8.dp),
        )
        Karta(
            Modifier.weight(1f).let { m -> if (przepis != null) m.clickable { onPrzepis(przepis.id, p.partiaId) } else m },
        ) {
            Row {
                if (kolor != null) {
                    Spacer(Modifier.width(4.dp).height(44.dp).background(kolor, RoundedCornerShape(2.dp)))
                    Spacer(Modifier.width(10.dp))
                }
                Column {
                    Text(
                        listOfNotNull(nazwaPosilku(p.typ), nazwaMiejsca(p.miejsce)).joinToString(" · ").uppercase(PL),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(nazwa, style = MaterialTheme.typography.titleMedium)
                    val porcje = if (stan.osoba == "W") p.porcje else p.porcje.filterKeys { it == stan.osoba }
                    if (porcje.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 8.dp),
                        ) {
                            porcje.forEach { (id, opis) ->
                                Etykieta("$id · $opis", a.osoby[id] ?: a.lunchbox)
                            }
                        }
                    }
                    p.uwagi?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = a.tekstPomocniczy, modifier = Modifier.padding(top = 6.dp)) }
                    Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (przepis != null) {
                            Text("Przepis", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 4.dp, end = 16.dp))
                        }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onUwaga) { Text("Uwaga") }
                    }
                }
            }
        }
    }
}

@Composable
fun Baner(tekst: String, akcja: String? = null, onAkcja: () -> Unit = {}) {
    val a = LocalAkcenty.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(a.rozmroz.tlo, RoundedCornerShape(16.dp))
            .border(1.dp, a.obramowanie, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Icon(Icons.Filled.Info, contentDescription = null, tint = a.rozmroz.tekst)
        Spacer(Modifier.width(10.dp))
        Text(tekst, style = MaterialTheme.typography.bodySmall, color = a.rozmroz.tekst, modifier = Modifier.weight(1f))
        if (akcja != null) TextButton(onClick = onAkcja) { Text(akcja) }
    }
}
