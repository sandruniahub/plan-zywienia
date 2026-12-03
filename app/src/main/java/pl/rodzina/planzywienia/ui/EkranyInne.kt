@file:OptIn(ExperimentalMaterial3Api::class)

package pl.rodzina.planzywienia.ui

import androidx.compose.foundation.background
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

private val KolumnyTygodnia = listOf("sniadanie" to "Śniadanie", "obiad" to "Obiad", "kolacja" to "Kolacja")

@Composable
fun EkranTydzien(stan: UiState, onDzien: (LocalDate) -> Unit, onSesja: (String) -> Unit) {
    val a = LocalAkcenty.current
    val dzis = LocalDate.now()
    val plany = stan.dane.plany.filter {
        runCatching { !LocalDate.parse(it.tydzien.doDnia).isBefore(dzis) }.getOrDefault(true)
    }.ifEmpty { stan.dane.plany.takeLast(1) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item { Text("Tydzień", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(4.dp)) }
        if (plany.isEmpty()) item { Karta(Modifier.fillMaxWidth()) { Text("Brak planu.") } }
        plany.forEach { plan ->
            item {
                Column(Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
                    Text(
                        "${zakres(plan)} · plan v${plan.wersja}".uppercase(PL),
                        style = MaterialTheme.typography.labelMedium, color = a.tekstPomocniczy,
                    )
                    if (plan.tydzien.tytul.isNotBlank()) Text(plan.tydzien.tytul, style = MaterialTheme.typography.titleMedium)
                }
            }
            item {
                Row(Modifier.padding(start = 72.dp)) {
                    KolumnyTygodnia.forEach { (_, n) ->
                        Text(n.uppercase(PL), style = MaterialTheme.typography.labelSmall, color = a.tekstPomocniczy, modifier = Modifier.weight(1f))
                    }
                }
            }
            val od = runCatching { LocalDate.parse(plan.tydzien.od) }.getOrNull()
            val doDnia = runCatching { LocalDate.parse(plan.tydzien.doDnia) }.getOrNull()
            if (od != null && doDnia != null) {
                val dni = generateSequence(od) { it.plusDays(1) }.takeWhile { !it.isAfter(doDnia) }.toList()
                items(dni) { d -> WierszDnia(plan, d, stan, onDzien, onSesja) }
            }
            item {
                Text(
                    "Kolorowy pasek = ta sama partia. Dotknij dnia, aby zobaczyć szczegóły i porcje.",
                    style = MaterialTheme.typography.bodySmall, color = a.tekstPomocniczy,
                    modifier = Modifier.padding(4.dp),
                )
            }
        }
    }
}

private fun zakres(plan: Plan): String {
    val od = runCatching { LocalDate.parse(plan.tydzien.od) }.getOrNull()
    val doD = runCatching { LocalDate.parse(plan.tydzien.doDnia) }.getOrNull()
    return if (od != null && doD != null) "${od.dayOfMonth}.${od.monthValue}–${doD.dayOfMonth}.${doD.monthValue}" else plan.tydzien.od
}

@Composable
private fun WierszDnia(plan: Plan, d: LocalDate, stan: UiState, onDzien: (LocalDate) -> Unit, onSesja: (String) -> Unit) {
    val a = LocalAkcenty.current
    val dzien = plan.dni.firstOrNull { it.data == d.toString() }
    val sesja = plan.sesje.firstOrNull { it.data == d.toString() }
    val dzis = d == LocalDate.now()
    val tloDnia = when {
        sesja != null -> MaterialTheme.colorScheme.secondary
        dzis -> MaterialTheme.colorScheme.primary
        else -> a.karta
    }
    val tekstDnia = if (sesja != null || dzis) Color.White else MaterialTheme.colorScheme.onSurface
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Column(
            Modifier.width(64.dp).fillMaxHeight()
                .background(tloDnia, RoundedCornerShape(12.dp))
                .border(1.dp, a.obramowanie, RoundedCornerShape(12.dp))
                .clickable { if (sesja != null && dzien == null) onSesja(sesja.data) else onDzien(d) }
                .padding(8.dp),
        ) {
            Text("${dzienKrotki(d)} ${d.dayOfMonth}", style = MaterialTheme.typography.titleSmall, color = tekstDnia)
            val pod = when {
                sesja != null -> "gotowanie"
                dzis -> "dziś"
                else -> null
            }
            pod?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = tekstDnia) }
        }
        if (dzien == null) {
            Box3(Modifier.weight(3f).fillMaxHeight(), a.gotuj.tlo) {
                Text(
                    if (sesja != null) "Sesja gotowania" + (sesja.czasMin?.let { " · ok. ${it / 60} h ${it % 60} min" } ?: "")
                    else "Dzień wolny od planu",
                    style = MaterialTheme.typography.bodySmall, color = a.gotuj.tekst,
                )
            }
        } else {
            KolumnyTygodnia.forEach { (typ, _) ->
                val p = dzien.posilki.firstOrNull { it.typ.equals(typ, ignoreCase = true) }
                val nazwa = p?.nazwa ?: p?.przepisId?.let { stan.dane.przepisy[it]?.nazwa } ?: ""
                val kolor = kolorPartii(plan, p?.partiaId)
                Row(
                    Modifier.weight(1f).fillMaxHeight()
                        .background(a.karta, RoundedCornerShape(12.dp))
                        .border(1.dp, a.obramowanie, RoundedCornerShape(12.dp))
                        .clickable { onDzien(d) },
                ) {
                    if (kolor != null) Spacer(Modifier.width(5.dp).fillMaxHeight().background(kolor, RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp)))
                    Text(
                        nazwa, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Box3(modifier: Modifier, tlo: Color, content: @Composable () -> Unit) {
    Row(
        modifier.background(tlo, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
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
