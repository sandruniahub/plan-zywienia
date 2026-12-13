package pl.rodzina.planzywienia

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import android.view.WindowManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.rodzina.planzywienia.ui.AplikacjaPlan
import pl.rodzina.planzywienia.ui.PlanTheme

class MainActivity : ComponentActivity() {
    private val vm: PlanViewModel by viewModels()

    private val prosbaPowiadomienia =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) {
            prosbaPowiadomienia.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            val stan by vm.stan.collectAsStateWithLifecycle()
            // Ustawienie „Ekran nie gaśnie” (od 1.0.11) – flaga okna działa tylko, gdy aplikacja jest na wierzchu.
            SideEffect {
                if (stan.ekranWlaczony) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            PlanTheme(motyw = stan.motyw) {
                AplikacjaPlan(vm)
            }
        }
    }
}
