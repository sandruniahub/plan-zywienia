@file:OptIn(ExperimentalMaterial3Api::class)

package pl.rodzina.planzywienia.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pl.rodzina.planzywienia.BuildConfig
import pl.rodzina.planzywienia.UiState
import pl.rodzina.planzywienia.data.DriveClient
import pl.rodzina.planzywienia.data.Plan
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date

private val WierszeTygodnia = listOf(
    "sniadanie" to "Śniad.",
    "ii_sniadanie" to "II śn.",
    "obiad" to "Obiad",
    "podwieczorek" to "Podw.",
    "kolacja" to "Kolacja",
    "przekaska" to "Przek.",
)
private val SzerEtykiety = 58.dp
private val SzerDnia = 124.dp
private val SzerSesji = 40.dp
private val Odstep = 5.dp

private fun zakres(plan: Plan): String {
    val od = runCatching { LocalDate.parse(plan.tydzien.od) }.getOrNull()
    val doD = runCatching { LocalDate.parse(plan.tydzien.doDnia) }.getOrNull()
    return if (od != null && doD != null) "${od.dayOfMonth}.${od.monthValue}–${doD.dayOfMonth}.${doD.monthValue}" else plan.tydzien.od
}

/** Siatka tygodnia: wiersze = posiłki, kolumny = dni (przewijane w bok, etykiety stoją w miejscu). */
@Composable
fun EkranTydzien(stan: UiState, onDzien: (LocalDate) -> Unit, onSesja: (String) -> Unit) {
    val a = LocalAkcenty.current
    val dzis = LocalDate.now()
    val plany = stan.dane.plany.filter {
        runCatching { !LocalDate.parse(it.tydzien.doDnia).isBefore(dzis) }.getOrDefault(true)
    }.ifEmpty { stan.dane.plany.takeLast(1) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 10.dp, end = 0.dp, top = 16.dp, bottom = 24.dp)) {
        Text("Tydzień", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(horizontal = 6.dp))
        if (plany.isEmpty()) {
            Karta(Modifier.fillMaxWidth().padding(end = 10.dp)) { Text("Brak planu.") }
        }
        plany.forEach { plan -> SiatkaTygodnia(plan, stan, onDzien, onSesja) }
        Text(
            "Kolorowy pasek = ta sama partia. Kropki = posiłek tylko dla wskazanych osób. Dotknij komórki, aby otworzyć dzień.",
            style = MaterialTheme.typography.bodySmall, color = a.tekstPomocniczy,
            modifier = Modifier.padding(start = 6.dp, end = 16.dp, top = 8.dp),
        )
    }
}

@Composable
private fun SiatkaTygodnia(plan: Plan, stan: UiState, onDzien: (LocalDate) -> Unit, onSesja: (String) -> Unit) {
    val a = LocalAkcenty.current
    val dzis = LocalDate.now()
    val od = runCatching { LocalDate.parse(plan.tydzien.od) }.getOrNull() ?: return
    val doDnia = runCatching { LocalDate.parse(plan.tydzien.doDnia) }.getOrNull() ?: return
    val dni = generateSequence(od) { it.plusDays(1) }.takeWhile { !it.isAfter(doDnia) }.toList()
    val osoba = stan.osoba
    fun posilki(d: LocalDate) = plan.dni.firstOrNull { it.data == d.toString() }?.posilki.orEmpty()
        .filter { p -> osoba == "W" || p.porcje.isEmpty() || p.porcje.containsKey(osoba) }
    fun tylkoSesja(d: LocalDate) = plan.dni.none { it.data == d.toString() } && plan.sesje.any { it.data == d.toString() }
    val typy = WierszeTygodnia.filter { (typ, _) -> dni.any { d -> posilki(d).any { it.typ.equals(typ, ignoreCase = true) } } }

    val przewijanie = rememberScrollState()
    val gestosc = LocalDensity.current
    LaunchedEffect(plan.tydzien.od, plan.wersja) {
        val i = dni.indexOf(dzis)
        if (i > 0) {
            val px = with(gestosc) {
                dni.take(i).sumOf { (if (tylkoSesja(it)) SzerSesji else SzerDnia).roundToPx() + Odstep.roundToPx() }
            }
            przewijanie.scrollTo(px)
        }
    }

    Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(Odstep)) {
        Text(
            "${zakres(plan)} · plan v${plan.wersja} · przesuń w bok".uppercase(PL),
            style = MaterialTheme.typography.labelMedium, color = a.tekstPomocniczy,
            modifier = Modifier.padding(start = 6.dp, bottom = 2.dp),
        )
        // Nagłówki dni
        Row(Modifier.height(IntrinsicSize.Min)) {
            Spacer(Modifier.width(SzerEtykiety))
            Row(Modifier.horizontalScroll(przewijanie), horizontalArrangement = Arrangement.spacedBy(Odstep)) {
                dni.forEach { d -> NaglowekDnia(plan, d, tylkoSesja(d), onDzien, onSesja) }
                Spacer(Modifier.width(10.dp))
            }
        }
        // Wiersze posiłków
        typy.forEach { (typ, etykieta) ->
            Row(Modifier.height(IntrinsicSize.Min)) {
                Text(
                    etykieta.uppercase(PL),
                    style = MaterialTheme.typography.labelSmall, color = a.tekstPomocniczy,
                    modifier = Modifier.width(SzerEtykiety).padding(top = 8.dp, end = 4.dp),
                )
                Row(Modifier.horizontalScroll(przewijanie), horizontalArrangement = Arrangement.spacedBy(Odstep)) {
                    dni.forEach { d ->
                        if (tylkoSesja(d)) {
                            Spacer(Modifier.width(SzerSesji).fillMaxHeight().background(a.gotuj.tlo, RoundedCornerShape(12.dp)))
                        } else {
                            KomorkaPosilku(plan, d, posilki(d).filter { it.typ.equals(typ, ignoreCase = true) }, stan, onDzien)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                }
            }
        }
    }
}

@Composable
private fun NaglowekDnia(plan: Plan, d: LocalDate, tylkoSesja: Boolean, onDzien: (LocalDate) -> Unit, onSesja: (String) -> Unit) {
    val a = LocalAkcenty.current
    val sesja = plan.sesje.firstOrNull { it.data == d.toString() }
    val dzis = d == LocalDate.now()
    val (tlo, tekst) = when {
        dzis -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
        sesja != null -> a.gotuj.tlo to a.gotuj.tekst
        else -> a.karta to MaterialTheme.colorScheme.onSurface
    }
    Column(
        Modifier.width(if (tylkoSesja) SzerSesji else SzerDnia).fillMaxHeight()
            .background(tlo, RoundedCornerShape(12.dp))
            .border(1.dp, a.obramowanie, RoundedCornerShape(12.dp))
            .clickable { if (sesja != null && tylkoSesja) onSesja(sesja.data) else onDzien(d) }
            .padding(horizontal = if (tylkoSesja) 4.dp else 8.dp, vertical = 6.dp),
    ) {
        if (tylkoSesja) {
            Text(dzienKrotki(d), style = MaterialTheme.typography.labelLarge, color = tekst)
            Text("${d.dayOfMonth}", style = MaterialTheme.typography.labelLarge, color = tekst)
        } else {
            Text("${dzienKrotki(d)} ${d.dayOfMonth}.${d.monthValue}", style = MaterialTheme.typography.titleSmall, color = tekst)
            val pod = listOfNotNull(
                if (dzis) "dziś" else null,
                sesja?.let { "gotowanie" + (it.czasMin?.let { m -> " $m min" } ?: "") },
            ).joinToString(" · ")
            if (pod.isNotEmpty()) Text(pod, style = MaterialTheme.typography.labelSmall, color = tekst)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KomorkaPosilku(plan: Plan, d: LocalDate, posilki: List<pl.rodzina.planzywienia.data.Posilek>, stan: UiState, onDzien: (LocalDate) -> Unit) {
    val a = LocalAkcenty.current
    val kolor = posilki.firstNotNullOfOrNull { kolorPartii(plan, it.partiaId) }
    Row(
        Modifier.width(SzerDnia).fillMaxHeight()
            .background(a.karta, RoundedCornerShape(12.dp))
            .border(1.dp, a.obramowanie, RoundedCornerShape(12.dp))
            .clickable { onDzien(d) },
    ) {
        if (kolor != null) {
            Spacer(Modifier.width(5.dp).fillMaxHeight().background(kolor, RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp)))
        }
        Column(Modifier.padding(horizontal = 7.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (posilki.isEmpty()) {
                Text("—", style = MaterialTheme.typography.bodySmall, color = a.tekstPomocniczy)
            } else {
                posilki.firstOrNull()?.godz?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = a.tekstPomocniczy)
                }
                posilki.forEach { p ->
                    val nazwa = p.nazwa ?: p.przepisId?.let { stan.dane.przepisy[it]?.nazwa } ?: "—"
                    val osoby = p.porcje.keys.toList()
                    val czesc = stan.osoba == "W" && osoby.isNotEmpty() && osoby.size < osobyPlanu(plan).size
                    Row(verticalAlignment = Alignment.Top) {
                        if (czesc) {
                            Row(Modifier.padding(top = 4.dp, end = 3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                osoby.forEach { KropkaOsoby(it) }
                            }
                        }
                        Text(nazwa, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun EkranZakupy(stan: UiState) {
    val a = LocalAkcenty.current
    val dzis = LocalDate.now()
    // Plan bieżący, a gdy go nie ma – najbliższy przyszły.
    val plan = stan.dane.planNa(dzis)
        ?: stan.dane.plany.firstOrNull { runCatching { LocalDate.parse(it.tydzien.od).isAfter(dzis) }.getOrDefault(false) }
    val zakupy = plan?.zakupy
    val uri = LocalUriHandler.current
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Zakupy", style = MaterialTheme.typography.headlineLarge) }
        item {
            Text(
                "Listę odhaczamy w Google Keep – tu jest podgląd tygodnia.",
                style = MaterialTheme.typography.bodySmall, color = a.tekstPomocniczy,
            )
        }
        zakupy?.keepUrl?.let { url ->
            item { Button(onClick = { runCatching { uri.openUri(url) } }, modifier = Modifier.fillMaxWidth()) { Text("Otwórz listę w Google Keep") } }
        }
        if (zakupy == null || zakupy.dzialy.isEmpty()) {
            item { Karta(Modifier.fillMaxWidth()) { Text("Brak listy zakupów w aktualnym planie.") } }
        } else {
            items(zakupy.dzialy) { dzial ->
                Karta(Modifier.fillMaxWidth()) {
                    Column {
                        Text(dzial.nazwa, style = MaterialTheme.typography.titleMedium)
                        dzial.pozycje.forEach { poz ->
                            Text("• $poz", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EkranUstawienia(
    stan: UiState,
    onWstecz: () -> Unit,
    onOsoba: (String) -> Unit,
    onPowiadomienia: (Boolean) -> Unit,
    onMotyw: (String) -> Unit,
    onSynchronizuj: () -> Unit,
) {
    val a = LocalAkcenty.current
    val ctx = LocalContext.current
    val plan = stan.dane.planNa(LocalDate.now()) ?: stan.dane.plany.lastOrNull()
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onWstecz) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć") }
            Text("Ustawienia", style = MaterialTheme.typography.headlineMedium)
        }
        Text("Ten telefon należy do", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.horizontalScroll(rememberScrollState())) { WierszOsob(osobyPlanu(plan), stan.osoba, onOsoba) }
        Text(
            "Wybór osoby filtruje porcje, posiłki i przypomnienia na tym telefonie.",
            style = MaterialTheme.typography.bodySmall, color = a.tekstPomocniczy,
        )
        HorizontalDivider()
        Text("Motyw", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("auto" to "Automatyczny", "jasny" to "Jasny", "ciemny" to "Ciemny").forEach { (id, nazwa) ->
                FilterChip(selected = stan.motyw == id, onClick = { onMotyw(id) }, label = { Text(nazwa) })
            }
        }
        Text(
            "Automatyczny – jak ustawienia telefonu.",
            style = MaterialTheme.typography.bodySmall, color = a.tekstPomocniczy,
        )
        HorizontalDivider()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Przypomnienia", style = MaterialTheme.typography.titleMedium)
                Text("Rozmrażanie, termos, gotowanie – o godzinach z planu.", style = MaterialTheme.typography.bodySmall, color = a.tekstPomocniczy)
            }
            Switch(checked = stan.powiadomienia, onCheckedChange = onPowiadomienia)
        }
        HorizontalDivider()
        Button(onClick = onSynchronizuj, enabled = !stan.synchronizacja, modifier = Modifier.fillMaxWidth()) {
            Text(if (stan.synchronizacja) "Synchronizuję…" else "Synchronizuj teraz")
        }
        val kiedy = if (stan.ostatniaSynchronizacja == 0L) "jeszcze nie"
        else SimpleDateFormat("d.MM.yyyy HH:mm", PL).format(Date(stan.ostatniaSynchronizacja))
        Info("Ostatnia synchronizacja", kiedy)
        Info("Plan", plan?.let { "${zakres(it)}, wersja ${it.wersja}" } ?: "brak")
        Info("Baza przepisów", if (stan.dane.wersjaPrzepisow > 0) "wersja ${stan.dane.wersjaPrzepisow}, ${stan.dane.przepisy.size} przepisów" else "brak")
        Info("Aplikacja", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        Info("Odcisk SHA-1", DriveClient.signingSha1(ctx)?.chunked(2)?.joinToString(":") ?: "—")
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun Info(etykieta: String, wartosc: String) {
    val a = LocalAkcenty.current
    Column {
        Text(etykieta.uppercase(PL), style = MaterialTheme.typography.labelSmall, color = a.tekstPomocniczy)
        Text(wartosc, style = MaterialTheme.typography.bodyMedium)
    }
}
