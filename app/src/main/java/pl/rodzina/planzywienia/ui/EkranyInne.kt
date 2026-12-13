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

internal fun zakres(plan: Plan): String {
    val od = runCatching { LocalDate.parse(plan.tydzien.od) }.getOrNull()
    val doD = runCatching { LocalDate.parse(plan.tydzien.doDnia) }.getOrNull()
    return if (od != null && doD != null) "${od.dayOfMonth}.${od.monthValue}–${doD.dayOfMonth}.${doD.monthValue}" else plan.tydzien.od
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
    onEkran: (Boolean) -> Unit,
    onSynchronizuj: () -> Unit,
    onAktualizuj: () -> Unit = {},
) {
    val a = LocalAkcenty.current
    val ctx = LocalContext.current
    val plan = stan.dane.planNa(LocalDate.now()) ?: stan.dane.plany.lastOrNull()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                Text("Ekran nie gaśnie", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Gdy aplikacja jest otwarta. Wyłączone: ekran nie gaśnie tylko w trybie gotowania i w sesji. Zużywa więcej baterii.",
                    style = MaterialTheme.typography.bodySmall, color = a.tekstPomocniczy,
                )
            }
            Switch(checked = stan.ekranWlaczony, onCheckedChange = onEkran)
        }
        HorizontalDivider()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Przypomnienia", style = MaterialTheme.typography.titleMedium)
                Text("Rozmrażanie, termos, gotowanie – o godzinach z planu.", style = MaterialTheme.typography.bodySmall, color = a.tekstPomocniczy)
            }
            Switch(checked = stan.powiadomienia, onCheckedChange = onPowiadomienia)
        }
        HorizontalDivider()
        val zgoda = pl.rodzina.planzywienia.work.Aktualizacja.mozeInstalowac(ctx)
        Text("Aktualizacje aplikacji", style = MaterialTheme.typography.titleMedium)
        Text(
            if (zgoda) "Automatyczne – nowe wersje z Dysku instalują się same (przy pierwszej Android może poprosić o potwierdzenie)."
            else "Wyłączone – brak zgody na instalowanie aplikacji. Stuknij przycisk i włącz „Zezwalaj z tego źródła”.",
            style = MaterialTheme.typography.bodySmall, color = a.tekstPomocniczy,
        )
        val nowa = stan.dane.nowaAplikacja
        Button(onClick = onAktualizuj, modifier = Modifier.fillMaxWidth(), enabled = !zgoda || nowa != null) {
            Text(
                when {
                    !zgoda -> "Zezwól na automatyczne aktualizacje"
                    nowa != null -> "Zainstaluj wersję ${nowa.nazwa.removePrefix("PlanZywienia-").removeSuffix(".apk")}"
                    else -> "Masz najnowszą wersję"
                }
            )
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
