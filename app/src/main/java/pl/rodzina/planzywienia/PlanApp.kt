package pl.rodzina.planzywienia

import android.app.Application
import pl.rodzina.planzywienia.work.Powiadomienia
import pl.rodzina.planzywienia.work.Przypomnienia
import pl.rodzina.planzywienia.work.SyncWorker

class PlanApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Powiadomienia.utworzKanaly(this)
        pl.rodzina.planzywienia.work.Minutniki.utworzKanaly(this)
        SyncWorker.zaplanuj(this)
        Przypomnienia.zaplanuj(this)
        pl.rodzina.planzywienia.work.Aktualizacja.zaplanuj(this)
    }
}
