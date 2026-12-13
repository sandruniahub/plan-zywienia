@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package pl.rodzina.planzywienia.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.rodzina.planzywienia.UiState
import pl.rodzina.planzywienia.data.Partia
import pl.rodzina.planzywienia.data.Przepis
import pl.rodzina.planzywienia.data.Sesja
import java.time.LocalDate

private fun znacznikNaPlakietke(z: String, a: Akcenty): Pair<String, Plakietka>? = when (z.lowercase(PL)) {
    "termos" -> "TERMOS" to a.termos
    "mrozenie" -> "MROŻENIE" to a.rozmroz
    "lunchbox" -> "LUNCHBOX" to a.lunchbox
    "dla_lidzi" -> "DLA LIDZI" to (a.osoby["L"] ?: a.lunchbox)
    else -> null
}

private data class PozycjaListy(val przepis: Przepis, val sesja: Sesja?, val partia: Partia?)

@Composable
fun EkranPrzepisy(stan: UiState, onPrzepis: (String, String?) -> Unit, onSesja: (String) -> Unit) {
    val a = LocalAkcenty.current
    var filtr by rememberSaveable { mutableStateOf("tydzien") }
    var szukaj by rememberSaveable { mutableStateOf("") }
    val dzis = LocalDate.now()
    val plan = stan.dane.planNa(dzis)
        ?: stan.dane.plany.firstOrNull { runCatching { LocalDate.parse(it.tydzien.od).isAfter(dzis) }.getOrDefault(false) }

    val tygodniowe: List<PozycjaListy> = plan?.sesje.orEmpty().sortedBy { it.data }.flatMap { s ->
        s.partie.mapNotNull { p -> stan.dane.przepisy[p.przepisId]?.let { PozycjaListy(it, s, p) } }
    }
    val dzisiejsze = tygodniowe.filter { it.sesja?.data == dzis.toString() }
    val wszystkie = stan.dane.przepisy.values.sortedBy { it.nazwa }.map { PozycjaListy(it, null, null) }
    val zrodlo = when (filtr) {
        "dzis" -> dzisiejsze
        "tydzien" -> tygodniowe
        else -> wszystkie
    }
    val fraza = szukaj.trim().lowercase(PL)
    val lista = if (fraza.isEmpty()) zrodlo else zrodlo.filter { poz ->
        poz.przepis.nazwa.lowercase(PL).contains(fraza) ||
            poz.przepis.skladniki.any { it.nazwa.lowercase(PL).contains(fraza) }
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Przepisy", style = MaterialTheme.typography.headlineLarge) }
        item {
            OutlinedTextField(
                value = szukaj, onValueChange = { szukaj = it },
                placeholder = { Text("Szukaj po nazwie lub składniku") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(filtr == "dzis", { filtr = "dzis" }, label = { Text("Gotuj dziś · ${dzisiejsze.size}") })
                FilterChip(filtr == "tydzien", { filtr = "tydzien" }, label = { Text("Ten tydzień · ${tygodniowe.size}") })
                FilterChip(filtr == "wszystkie", { filtr = "wszystkie" }, label = { Text("Wszystkie") })
            }
        }
        if (lista.isEmpty()) {
            item {
                Text(
                    if (filtr == "dzis") "Dziś nic nie gotujemy." else "Brak przepisów do pokazania.",
                    style = MaterialTheme.typography.bodyMedium, color = a.tekstPomocniczy,
                )
            }
        }
        var ostatniaSesja: String? = null
        lista.forEach { poz ->
            val s = poz.sesja
            if (s != null && s.data != ostatniaSesja) {
                ostatniaSesja = s.data
                item {
                    val d = runCatching { LocalDate.parse(s.data) }.getOrNull()
                    Text(
                        (listOfNotNull(d?.let { dataDluga(it) }, s.czasMin?.let { "ok. $it min" }).joinToString(" · ")).uppercase(PL),
                        style = MaterialTheme.typography.labelMedium, color = a.gotuj.tekst,
                        modifier = Modifier.padding(top = 6.dp).clickable { onSesja(s.data) },
                    )
                }
            }
            item {
                WierszPrzepisu(poz) { onPrzepis(poz.przepis.id, poz.partia?.partiaId) }
            }
        }
    }
}

@Composable
private fun WierszPrzepisu(poz: PozycjaListy, onClick: () -> Unit) {
    val a = LocalAkcenty.current
    val p = poz.przepis
    val opis = listOfNotNull(
        poz.partia?.let { formatMnoznik(it.mnoznik) },
        poz.partia?.przechowywanie,
        poz.partia?.jemy?.takeIf { it.isNotEmpty() }?.let { "jemy ${zakresDni(it)}" },
        p.czasMin?.let { "$it min" },
    ).joinToString(" · ")
    Karta(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(p.nazwa.take(1).uppercase(PL), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(p.nazwa, style = MaterialTheme.typography.titleMedium)
                if (opis.isNotBlank()) Text(opis, style = MaterialTheme.typography.bodySmall, color = a.tekstPomocniczy)
                val plakietki = p.znaczniki.mapNotNull { znacznikNaPlakietke(it, a) }
                if (plakietki.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(top = 5.dp)) {
                        plakietki.forEach { (t, pl) -> Etykieta(t, pl) }
                    }
                }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = a.tekstPomocniczy)
        }
    }
}

@Composable
fun EkranPrzepis(stan: UiState, przepisId: String, partiaId: String?, onWstecz: () -> Unit, onPrzelacz: (String) -> Unit) {
    val a = LocalAkcenty.current
    val p = stan.dane.przepisy[przepisId]
    if (p == null) {
        Column(Modifier.padding(16.dp)) {
            IconButton(onClick = onWstecz) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć") }
            Text("Nie znaleziono przepisu „$przepisId” w bazie.")
        }
        return
    }
    val sesjaPartia = stan.dane.partia(partiaId)
    val partia = sesjaPartia?.second
    val mnoznik = partia?.mnoznik ?: 1.0
    var tryb by rememberSaveable { mutableStateOf(false) }
    val widok = LocalView.current
    DisposableEffect(tryb) {
        widok.keepScreenOn = tryb
        onDispose { widok.keepScreenOn = false }
    }
    val duze = if (tryb) 1.2f else 1f
    val lektor = rememberLektor()
    var biezacy by rememberSaveable { mutableStateOf(-1) }
    DisposableEffect(tryb) { onDispose { lektor.stop() } }
    val krokTekst: (Int) -> String = { i -> p.kroki.getOrNull(i)?.let { tekstKroku(i + 1, it.tekst, it.min) } ?: "" }

    Column(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Column(
                Modifier.fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onWstecz) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć", tint = MaterialTheme.colorScheme.onPrimary)
                    }
                    Spacer(Modifier.weight(1f))
                    FilledTonalButton(onClick = { tryb = !tryb }) {
                        Text(if (tryb) "Zakończ gotowanie" else "Tryb gotowania")
                    }
                }
                Text(p.nazwa, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onPrimary)
                val pod = listOfNotNull(p.zrodlo, p.czasMin?.let { "$it min" }).joinToString(" · ")
                if (pod.isNotBlank()) Text(pod, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimary)
                stan.oceny[p.id]?.let { o ->
                    Text(
                        "★ " + String.format(PL, "%.1f", o.srednia) + " · ocen rodziny: ${o.liczba}",
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 10.dp)) {
                    sesjaPartia?.first?.data?.let { d ->
                        runCatching { LocalDate.parse(d) }.getOrNull()?.let { Etykieta("GOTUJ: ${dzienIData(it)}".uppercase(PL), Plakietka(Color(0xFFC4552D), Color.White)) }
                    }
                    partia?.jemy?.takeIf { it.isNotEmpty() }?.let { Etykieta("JEMY: ${zakresDni(it)}".uppercase(PL), Plakietka(Color.White, Color(0xFF1F4A3B))) }
                    partia?.przechowywanie?.let { Etykieta(it.uppercase(PL), a.rozmroz) }
                    p.znaczniki.mapNotNull { znacznikNaPlakietke(it, a) }.forEach { (t, pl) -> Etykieta(t, pl) }
                }
            }
        }
        item {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Składniki", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (tryb && lektor.gotowy) {
                    TextButton(onClick = {
                        lektor.mow("Składniki: " + p.skladniki.joinToString(". ") { s -> "${s.nazwa}, ${formatIlosc(s.ilosc, mnoznik, s.jednostka)}" } + ".")
                    }) { Text("Czytaj") }
                }
                if (partia != null) Etykieta("partia ${formatMnoznik(mnoznik)}", Plakietka(MaterialTheme.colorScheme.surfaceVariant, a.tekstPomocniczy))
            }
        }
        item {
            Karta(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column {
                    var grupa: String? = null
                    p.skladniki.forEachIndexed { i, s ->
                        if (s.grupa != null && s.grupa != grupa) {
                            grupa = s.grupa
                            Text(s.grupa, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp))
                        }
                        val klucz = "skl|${p.id}|${partiaId ?: "-"}|$i"
                        val ok = klucz in stan.odhaczone
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable { onPrzelacz(klucz) },
                        ) {
                            Checkbox(checked = ok, onCheckedChange = { onPrzelacz(klucz) })
                            Column(Modifier.weight(1f)) {
                                Text(
                                    s.nazwa, fontSize = (15 * duze).sp,
                                    textDecoration = if (ok) TextDecoration.LineThrough else null,
                                )
                                s.uwagi?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = a.tekstPomocniczy) }
                            }
                            Text(formatIlosc(s.ilosc, mnoznik, s.jednostka), style = MaterialTheme.typography.titleSmall, fontSize = (14 * duze).sp)
                        }
                    }
                }
            }
        }
        item { Text("Przygotowanie", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 16.dp)) }
        items(p.kroki.withIndex().toList()) { (i, k) ->
            val klucz = "krok|${p.id}|${partiaId ?: "-"}|$i"
            val ok = klucz in stan.odhaczone
            Karta(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable { onPrzelacz(klucz) },
                ramka = if (tryb && i == biezacy) MaterialTheme.colorScheme.primary else null,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(30.dp).background(
                            if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer, CircleShape
                        ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${i + 1}", style = MaterialTheme.typography.titleSmall,
                            color = if (ok) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        k.tekst, fontSize = (15 * duze).sp, lineHeight = (21 * duze).sp,
                        textDecoration = if (ok) TextDecoration.LineThrough else null,
                        modifier = Modifier.weight(1f),
                    )
                    k.min?.let { Spacer(Modifier.width(8.dp)); Minutnik(it, "krok|${p.id}|${partiaId ?: "-"}|$i", "${p.nazwa} – krok ${i + 1}") }
                }
            }
        }
        p.tempKontrola?.let { t -> item { Uwaga("Kontrola temperatury", t, a.gotuj) } }
        p.przechowywanie?.let { t -> item { Uwaga("Przechowywanie", t, a.rozmroz) } }
        p.naszeZmiany?.let { t -> item { Uwaga("Nasze zmiany względem oryginału", t, a.lunchbox) } }
    }
    if (tryb) {
        PanelLektora(
            lektor = lektor, liczbaKrokow = p.kroki.size, biezacy = biezacy,
            onBiezacy = { biezacy = it }, tekst = krokTekst,
            onZrobione = { i ->
                val klucz = "krok|${p.id}|${partiaId ?: "-"}|$i"
                if (klucz !in stan.odhaczone) onPrzelacz(klucz)
            },
        )
    }
    }
}

@Composable
private fun Uwaga(tytul: String, tekst: String, pl: Plakietka) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            .background(pl.tlo, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(tytul, style = MaterialTheme.typography.titleSmall, color = pl.tekst)
        Text(tekst, style = MaterialTheme.typography.bodyMedium, color = pl.tekst)
    }
}

@Composable
fun EkranSesja(stan: UiState, data: String, onWstecz: () -> Unit, onPrzepis: (String, String?) -> Unit, onPrzelacz: (String) -> Unit) {
    val a = LocalAkcenty.current
    val sesja = stan.dane.plany.flatMap { it.sesje }.firstOrNull { it.data == data }
    val widok = LocalView.current
    DisposableEffect(Unit) {
        widok.keepScreenOn = true
        onDispose { widok.keepScreenOn = false }
    }
    val lektor = rememberLektor()
    var biezacy by rememberSaveable { mutableStateOf(-1) }
    val kroki = sesja?.kroki.orEmpty()
    Column(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onWstecz) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć") }
                Text("Gotowanie", style = MaterialTheme.typography.headlineMedium)
            }
        }
        if (sesja == null) {
            item { Text("Brak sesji gotowania w tym dniu.") }
            return@LazyColumn
        }
        val d = runCatching { LocalDate.parse(sesja.data) }.getOrNull()
        item {
            Text(
                listOfNotNull(d?.let { dataDluga(it) }, sesja.czasMin?.let { "ok. ${it / 60} h ${it % 60} min" }).joinToString(" · "),
                style = MaterialTheme.typography.labelMedium, color = a.tekstPomocniczy,
            )
            sesja.tytul?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
        }
        val klucze = sesja.kroki.map { "ses|${sesja.data}|${it.nr}" }
        val zrobione = klucze.count { it in stan.odhaczone }
        if (klucze.isNotEmpty()) {
            item {
                Column {
                    LinearProgressIndicator(progress = { zrobione.toFloat() / klucze.size }, modifier = Modifier.fillMaxWidth().height(8.dp))
                    Text("$zrobione z ${klucze.size} kroków", style = MaterialTheme.typography.bodySmall, color = a.tekstPomocniczy, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        item { Text("Partie", style = MaterialTheme.typography.titleLarge) }
        items(sesja.partie) { partia ->
            val p = stan.dane.przepisy[partia.przepisId]
            Karta(Modifier.fillMaxWidth().clickable { onPrzepis(partia.przepisId, partia.partiaId) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.width(5.dp).height(40.dp).background(
                        kolorPartii(stan.dane.plany.firstOrNull { pl -> pl.sesje.contains(sesja) }, partia.partiaId) ?: a.obramowanie,
                        RoundedCornerShape(3.dp)))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p?.nazwa ?: partia.przepisId, style = MaterialTheme.typography.titleMedium)
                        Text(
                            listOfNotNull(formatMnoznik(partia.mnoznik), partia.przechowywanie,
                                partia.jemy.takeIf { it.isNotEmpty() }?.let { "jemy ${zakresDni(it)}" }).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall, color = a.tekstPomocniczy,
                        )
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = a.tekstPomocniczy)
                }
            }
        }
        if (sesja.kroki.isNotEmpty()) item { Text("Kolejność pracy", style = MaterialTheme.typography.titleLarge) }
        items(sesja.kroki.withIndex().toList()) { (i, k) ->
            val klucz = "ses|${sesja.data}|${k.nr}"
            val ok = klucz in stan.odhaczone
            Karta(
                Modifier.fillMaxWidth().clickable { onPrzelacz(klucz) },
                ramka = if (i == biezacy) MaterialTheme.colorScheme.primary else null,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = ok, onCheckedChange = { onPrzelacz(klucz) })
                    Text(
                        "${k.nr}. ${k.tekst}", style = MaterialTheme.typography.bodyLarge,
                        textDecoration = if (ok) TextDecoration.LineThrough else null,
                        modifier = Modifier.weight(1f),
                    )
                    k.min?.let { Spacer(Modifier.width(8.dp)); Minutnik(it, "ses|${sesja.data}|${k.nr}", "Gotowanie – krok ${k.nr}") }
                }
            }
        }
    }
    if (kroki.isNotEmpty()) {
        PanelLektora(
            lektor = lektor, liczbaKrokow = kroki.size, biezacy = biezacy,
            onBiezacy = { biezacy = it },
            tekst = { i -> kroki.getOrNull(i)?.let { tekstKroku(it.nr, it.tekst, it.min) } ?: "" },
            onZrobione = { i ->
                val k = kroki.getOrNull(i) ?: return@PanelLektora
                val klucz = "ses|$data|${k.nr}"
                if (klucz !in stan.odhaczone) onPrzelacz(klucz)
            },
        )
    }
    }
}
