package pl.rodzina.planzywienia

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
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
            PlanTheme(motyw = stan.motyw) {
                AplikacjaPlan(vm)
            }
        }
    }
}
