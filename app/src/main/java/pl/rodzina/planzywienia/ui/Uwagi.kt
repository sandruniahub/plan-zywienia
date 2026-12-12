@file:OptIn(ExperimentalLayoutApi::class)

package pl.rodzina.planzywienia.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import pl.rodzina.planzywienia.UiState
import pl.rodzina.planzywienia.data.Plan
import pl.rodzina.planzywienia.data.Posilek
import java.time.LocalDate

/** Adres, na który trafiają uwagi z aplikacji (Sandra układa plany). */
private const val ADRES_UWAG = "sandra.mlonek@gmail.com"

private val SzybkieUwagi = listOf(
    "Smakowało", "Nie smakowało", "Nie zjedzone", "Za mało", "Za dużo",
    "Nie zdążyłam/em", "Zmienić godzinę", "Powtórzyć kiedyś",
)

/**
 * Okno „Uwaga do posiłku” (od 1.0.9): szybkie odpowiedzi + własny tekst,
 * wysyłane e-mailem do Sandry albo dowolną aplikacją (np. Keep, Messenger).
 */
@Composable
fun DialogUwagi(posilek: Posilek, dzien: LocalDate, plan: Plan?, stan: UiState, onZamknij: () -> Unit) {
    val ctx = LocalContext.current
    var wybrane by androidx.compose.runtime.remember { mutableStateOf(listOf<String>()) }
    var tekst by rememberSaveable { mutableStateOf("") }
    val nazwa = posilek.nazwa ?: posilek.przepisId?.let { stan.dane.przepisy[it]?.nazwa } ?: "—"
    val autor = osobyPlanu(plan).firstOrNull { it.first == stan.osoba }?.second ?: "ktoś z rodziny"

    fun tresc(): String = buildString {
        appendLine("Uwaga do planu żywienia")
        appendLine("Dzień: ${dataDluga(dzien)}")
        appendLine("Posiłek: ${nazwaPosilku(posilek.typ)}${posilek.godz?.let { " $it" } ?: ""} – $nazwa")
        appendLine("Od: $autor")
        if (wybrane.isNotEmpty()) appendLine("Szybko: ${wybrane.joinToString(", ")}")
        if (tekst.isNotBlank()) appendLine("Uwagi: ${tekst.trim()}")
        plan?.let { appendLine("(plan ${zakres(it)}, wersja ${it.wersja})") }
    }
    val temat = "Plan żywienia – uwaga: ${nazwaPosilku(posilek.typ).lowercase(PL)} ${dzienIData(dzien)}"

    AlertDialog(
        onDismissRequest = onZamknij,
        title = { Text("Uwaga do posiłku") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${nazwaPosilku(posilek.typ)} · ${dzienIData(dzien)}", style = MaterialTheme.typography.labelLarge)
                Text(nazwa, style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SzybkieUwagi.forEach { u ->
                        FilterChip(
                            selected = u in wybrane,
                            onClick = { wybrane = if (u in wybrane) wybrane - u else wybrane + u },
                            label = { Text(u) },
                        )
                    }
                }
                OutlinedTextField(
                    value = tekst, onValueChange = { tekst = it },
                    label = { Text("Własna uwaga (opcjonalnie)") },
                    modifier = Modifier.fillMaxWidth(), minLines = 2,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = wybrane.isNotEmpty() || tekst.isNotBlank(),
                onClick = {
                    val uri = Uri.parse("mailto:$ADRES_UWAG?subject=${Uri.encode(temat)}&body=${Uri.encode(tresc())}")
                    val intent = Intent(Intent.ACTION_SENDTO, uri)
                        .putExtra(Intent.EXTRA_EMAIL, arrayOf(ADRES_UWAG))
                        .putExtra(Intent.EXTRA_SUBJECT, temat)
                        .putExtra(Intent.EXTRA_TEXT, tresc())
                    runCatching { ctx.startActivity(Intent.createChooser(intent, "Wyślij e-mail")) }
                    onZamknij()
                },
            ) { Text("E-mail do Sandry") }
        },
        dismissButton = {
            TextButton(
                enabled = wybrane.isNotEmpty() || tekst.isNotBlank(),
                onClick = {
                    val intent = Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_SUBJECT, temat)
                        .putExtra(Intent.EXTRA_TEXT, tresc())
                    runCatching { ctx.startActivity(Intent.createChooser(intent, "Wyślij uwagę")) }
                    onZamknij()
                },
            ) { Text("Udostępnij…") }
        },
    )
}

