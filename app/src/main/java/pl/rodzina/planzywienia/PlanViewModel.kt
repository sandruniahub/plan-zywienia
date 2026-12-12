package pl.rodzina.planzywienia

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.rodzina.planzywienia.data.PlanRepository
import pl.rodzina.planzywienia.data.Prefs
import pl.rodzina.planzywienia.data.Snapshot
import pl.rodzina.planzywienia.work.Aktualizacja
import pl.rodzina.planzywienia.work.Przypomnienia

data class UiState(
    val dane: Snapshot = Snapshot(),
    val osoba: String = "W",
    val odhaczone: Set<String> = emptySet(),
    val synchronizacja: Boolean = false,
    val komunikat: String? = null,
    val ostatniaSynchronizacja: Long = 0L,
    val powiadomienia: Boolean = true,
    val motyw: String = "auto",
)

class PlanViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = PlanRepository(app)
    private val prefs = Prefs(app)

    private val _stan = MutableStateFlow(
        UiState(
            dane = repo.loadLocal(),
            osoba = prefs.osoba,
            odhaczone = prefs.odhaczone,
            ostatniaSynchronizacja = prefs.ostatniaSynchronizacja,
            powiadomienia = prefs.powiadomienia,
            motyw = prefs.motyw,
        )
    )
    val stan: StateFlow<UiState> = _stan.asStateFlow()

    init {
        odswiez(cicho = true)
    }

    fun odswiez(cicho: Boolean = false) {
        if (_stan.value.synchronizacja) return
        _stan.update { it.copy(synchronizacja = true) }
        viewModelScope.launch {
            val komunikat = try {
                val wynik = repo.sync()
                when {
                    wynik.bledy.isNotEmpty() -> wynik.bledy.joinToString("\n")
                    wynik.zmiany -> "Pobrano nowy plan."
                    cicho -> null
                    else -> "Plan jest aktualny."
                }
            } catch (e: Exception) {
                if (cicho) null else "Brak połączenia z Dyskiem Google – pokazuję zapisany plan."
            }
            _stan.update {
                it.copy(
                    dane = repo.loadLocal(),
                    synchronizacja = false,
                    komunikat = komunikat,
                    ostatniaSynchronizacja = prefs.ostatniaSynchronizacja,
                )
            }
            Przypomnienia.zaplanuj(getApplication())
            Aktualizacja.zaplanuj(getApplication())
        }
    }

    /** Ręczne uruchomienie aktualizacji (baner / Ustawienia). Zwraca false, gdy brak zgody na instalowanie. */
    fun zainstalujAktualizacje(): Boolean {
        val ctx = getApplication<Application>()
        if (!Aktualizacja.mozeInstalowac(ctx)) return false
        Aktualizacja.zaplanuj(ctx)
        _stan.update { it.copy(komunikat = "Pobieram nową wersję – instalacja za chwilę.") }
        return true
    }

    fun ustawOsobe(id: String) {
        prefs.osoba = id
        _stan.update { it.copy(osoba = id) }
        Przypomnienia.zaplanuj(getApplication())
    }

    fun przelacz(klucz: String) {
        val nowe = _stan.value.odhaczone.let { if (klucz in it) it - klucz else it + klucz }
        prefs.odhaczone = nowe
        _stan.update { it.copy(odhaczone = nowe) }
    }

    fun ustawPowiadomienia(wl: Boolean) {
        prefs.powiadomienia = wl
        _stan.update { it.copy(powiadomienia = wl) }
        Przypomnienia.zaplanuj(getApplication())
    }

    fun ustawMotyw(m: String) {
        prefs.motyw = m
        _stan.update { it.copy(motyw = m) }
    }

    fun zamknijKomunikat() = _stan.update { it.copy(komunikat = null) }
}
