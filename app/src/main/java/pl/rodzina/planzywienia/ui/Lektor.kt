package pl.rodzina.planzywienia.ui

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.util.Locale

/** Czytanie tekstu na głos (syntezator mowy Androida, język polski). Od 1.0.9. */
class Lektor {
    internal var tts: TextToSpeech? = null
    var gotowy by mutableStateOf(false)
        internal set
    var brakPolskiego by mutableStateOf(false)
        internal set

    fun mow(tekst: String) {
        tts?.speak(tekst, TextToSpeech.QUEUE_FLUSH, null, "plan_zywienia")
    }

    fun stop() {
        tts?.stop()
    }
}

@Composable
fun rememberLektor(): Lektor {
    val ctx = LocalContext.current
    val lektor = remember { Lektor() }
    DisposableEffect(Unit) {
        val tts = TextToSpeech(ctx.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val wynik = lektor.tts?.setLanguage(Locale.forLanguageTag("pl-PL"))
                lektor.brakPolskiego = wynik == TextToSpeech.LANG_MISSING_DATA || wynik == TextToSpeech.LANG_NOT_SUPPORTED
                lektor.gotowy = !lektor.brakPolskiego
            }
        }
        lektor.tts = tts
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }
    return lektor
}

/** Tekst kroku do przeczytania: numer, treść i czas, jeśli jest. */
fun tekstKroku(nr: Int, tekst: String, min: Int?): String =
    "Krok $nr. $tekst" + (min?.let { ". Czas: $it ${minut(it)}." } ?: "")

private fun minut(n: Int): String = when {
    n == 1 -> "minuta"
    n % 10 in 2..4 && n % 100 !in 12..14 -> "minuty"
    else -> "minut"
}

/**
 * Dolny panel trybu gotowania: duże przyciski Poprzedni / Przeczytaj / Następny.
 * „Następny” odhacza bieżący krok i czyta kolejny.
 */
@Composable
fun PanelLektora(
    lektor: Lektor,
    liczbaKrokow: Int,
    biezacy: Int,
    onBiezacy: (Int) -> Unit,
    tekst: (Int) -> String,
    onZrobione: (Int) -> Unit,
) {
    val a = LocalAkcenty.current
    Column(
        Modifier.fillMaxWidth().background(a.karta).navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            when {
                lektor.brakPolskiego -> "Brak polskiego głosu: Ustawienia telefonu → Zamiana tekstu na mowę → zainstaluj język polski."
                biezacy < 0 -> "Stuknij „Przeczytaj”, aby usłyszeć pierwszy krok."
                else -> "Krok ${biezacy + 1} z $liczbaKrokow"
            },
            style = MaterialTheme.typography.labelMedium, color = a.tekstPomocniczy,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(
                onClick = {
                    val i = (biezacy - 1).coerceAtLeast(0)
                    onBiezacy(i); lektor.mow(tekst(i))
                },
                enabled = biezacy > 0,
                modifier = Modifier.weight(1f).height(56.dp),
            ) { Text("Wstecz") }
            Button(
                onClick = {
                    val i = biezacy.coerceAtLeast(0)
                    onBiezacy(i); lektor.mow(tekst(i))
                },
                enabled = liczbaKrokow > 0 && lektor.gotowy,
                modifier = Modifier.weight(1.2f).height(56.dp),
            ) { Text("Przeczytaj") }
            FilledTonalButton(
                onClick = {
                    if (biezacy >= 0) onZrobione(biezacy)
                    val i = biezacy + 1
                    if (i < liczbaKrokow) {
                        onBiezacy(i); lektor.mow(tekst(i))
                    } else {
                        lektor.mow("To był ostatni krok. Smacznego!")
                    }
                },
                enabled = liczbaKrokow > 0 && biezacy < liczbaKrokow,
                modifier = Modifier.weight(1f).height(56.dp),
            ) { Text("Dalej") }
        }
    }
}
