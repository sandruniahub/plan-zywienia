@file:OptIn(ExperimentalMaterial3Api::class)

package pl.rodzina.planzywienia.ui

import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalContext
import pl.rodzina.planzywienia.work.Aktualizacja
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.rodzina.planzywienia.PlanViewModel
import java.time.LocalDate
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

private data class Zakladka(val nazwa: String, val ikona: ImageVector)

private val Zakladki = listOf(
    Zakladka("Dziś", Icons.Filled.Home),
    Zakladka("Tydzień", Icons.Filled.DateRange),
    Zakladka("Przepisy", Icons.AutoMirrored.Filled.List),
    Zakladka("Zakupy", Icons.Filled.ShoppingCart),
)

@Composable
fun AplikacjaPlan(vm: PlanViewModel) {
    val stan by vm.stan.collectAsStateWithLifecycle()
    var zakladka by rememberSaveable { mutableIntStateOf(0) }
    var dzien by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    // Nakładki (ekrany szczegółów): przepis "id|partia", sesja (data), ustawienia.
    var przepis by rememberSaveable { mutableStateOf<String?>(null) }
    var sesja by rememberSaveable { mutableStateOf<String?>(null) }
    var ustawienia by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(stan.komunikat) {
        stan.komunikat?.let {
            snackbar.showSnackbar(it)
            vm.zamknijKomunikat()
        }
    }

    val otworzPrzepis: (String, String?) -> Unit = { id, partia -> przepis = id + "|" + (partia ?: "") }

    BackHandler(enabled = przepis != null || sesja != null || ustawienia) {
        when {
            przepis != null -> przepis = null
            sesja != null -> sesja = null
            else -> ustawienia = false
        }
    }

    // Wspólne odhaczenia z arkusza: co minutę, gdy aplikacja jest na ekranie (od 1.0.10).
    val wlasciciel = LocalLifecycleOwner.current
    LaunchedEffect(wlasciciel) {
        wlasciciel.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(60_000)
                vm.odswiezWspolne()
            }
        }
    }

    val nakladka = przepis != null || sesja != null || ustawienia
    val kontekst = LocalContext.current
    // Baner / Ustawienia: zainstaluj nową wersję; bez zgody na instalowanie – otwórz ustawienia systemu.
    val aktualizuj: () -> Unit = {
        if (!vm.zainstalujAktualizacje()) runCatching { kontekst.startActivity(Aktualizacja.intencjaZgody(kontekst)) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (!nakladka) {
                DolnyPasek(zakladka) { i ->
                    if (i == 0 && zakladka == 0) dzien = LocalDate.now().toString()
                    zakladka = i
                }
            }
        },
    ) { wciecia ->
        Column(Modifier.fillMaxSize().padding(wciecia)) {
        PasekMinutnikow()
        Box(Modifier.fillMaxSize()) {
            val p = przepis
            val s = sesja
            when {
                p != null -> {
                    val (id, partia) = p.split("|", limit = 2).let { it[0] to it.getOrNull(1)?.ifBlank { null } }
                    EkranPrzepis(stan, id, partia, onWstecz = { przepis = null }, onPrzelacz = vm::przelacz)
                }
                s != null -> EkranSesja(stan, s, onWstecz = { sesja = null }, onPrzepis = otworzPrzepis, onPrzelacz = vm::przelacz)
                ustawienia -> EkranUstawienia(
                    stan,
                    onWstecz = { ustawienia = false },
                    onOsoba = vm::ustawOsobe,
                    onPowiadomienia = vm::ustawPowiadomienia,
                    onMotyw = vm::ustawMotyw,
                    onEkran = vm::ustawEkran,
                    onAktualizuj = aktualizuj,
                    onSynchronizuj = { vm.odswiez() },
                )
                else -> PullToRefreshBox(
                    isRefreshing = stan.synchronizacja,
                    onRefresh = { vm.odswiez() },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    when (zakladka) {
                        0 -> EkranDzis(
                            stan = stan,
                            onDodajUwage = vm::dodajUwage,
                            dzien = LocalDate.parse(dzien),
                            onDzien = { dzien = it.toString() },
                            onOsoba = vm::ustawOsobe,
                            onPrzelacz = vm::przelacz,
                            onPrzepis = otworzPrzepis,
                            onSesja = { sesja = it },
                            onUstawienia = { ustawienia = true },
                            onAktualizuj = aktualizuj,
                        )
                        1 -> EkranTydzien(stan, onDzien = { dzien = it.toString(); zakladka = 0 }, onSesja = { sesja = it }, onPrzepis = otworzPrzepis)
                        2 -> EkranPrzepisy(stan, onPrzepis = otworzPrzepis, onSesja = { sesja = it })
                        else -> EkranZakupy(stan)
                    }
                }
            }
        }
        }
    }
}

/** Niski dolny pasek (od 1.0.7): ok. 56 dp zamiast 80 dp standardowego paska Material. */
@Composable
private fun DolnyPasek(wybrana: Int, onWybierz: (Int) -> Unit) {
    val a = LocalAkcenty.current
    Row(
        Modifier.fillMaxWidth().background(a.karta).navigationBarsPadding().height(56.dp).selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Zakladki.forEachIndexed { i, z ->
            val aktywna = wybrana == i
            Column(
                Modifier.weight(1f).fillMaxHeight()
                    .selectable(selected = aktywna, onClick = { onWybierz(i) }, role = Role.Tab),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    Modifier.size(width = 52.dp, height = 28.dp)
                        .background(if (aktywna) MaterialTheme.colorScheme.primaryContainer else Color.Transparent, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        z.ikona, contentDescription = null, modifier = Modifier.size(20.dp),
                        tint = if (aktywna) MaterialTheme.colorScheme.onPrimaryContainer else a.tekstPomocniczy,
                    )
                }
                Text(
                    z.nazwa, style = MaterialTheme.typography.labelSmall,
                    color = if (aktywna) MaterialTheme.colorScheme.onSurface else a.tekstPomocniczy,
                )
            }
        }
    }
}
