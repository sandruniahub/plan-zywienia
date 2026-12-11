@file:OptIn(ExperimentalTextApi::class)

package pl.rodzina.planzywienia.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import pl.rodzina.planzywienia.R

// Osobne pliki dla każdej grubości (od 1.0.7) – czcionka zmienna wyświetlała się zawsze w najcieńszej odmianie.
val Nunito = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_semibold, FontWeight.SemiBold),
    Font(R.font.nunito_bold, FontWeight.Bold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold),
)

/** Para kolorów plakietki: tło + tekst (kontrast ≥ 4,5:1). */
@Immutable
data class Plakietka(val tlo: Color, val tekst: Color)

@Immutable
data class Akcenty(
    val gotuj: Plakietka,
    val rozmroz: Plakietka,
    val termos: Plakietka,
    val lunchbox: Plakietka,
    val osoby: Map<String, Plakietka>,
    val kropkiOsob: Map<String, Color>,
    val karta: Color,
    val obramowanie: Color,
    val tekstPomocniczy: Color,
)

private val AkcentyJasne = Akcenty(
    gotuj = Plakietka(Color(0xFFFBE6DC), Color(0xFF7E3418)),
    rozmroz = Plakietka(Color(0xFFE1EEF6), Color(0xFF215A7D)),
    termos = Plakietka(Color(0xFFFBEFD2), Color(0xFF7A5200)),
    lunchbox = Plakietka(Color(0xFFDCEBE3), Color(0xFF1F4A3B)),
    osoby = mapOf(
        "S" to Plakietka(Color(0xFFF7E3E2), Color(0xFF8E2F2C)),
        "P" to Plakietka(Color(0xFFE2EAF5), Color(0xFF244B7A)),
        "L" to Plakietka(Color(0xFFEEE5F5), Color(0xFF5E3680)),
    ),
    kropkiOsob = mapOf("S" to Color(0xFFB0413E), "P" to Color(0xFF2F5F98), "L" to Color(0xFF7A4AA0)),
    karta = Color(0xFFFFFFFF),
    obramowanie = Color(0xFFECE4D7),
    tekstPomocniczy = Color(0xFF5B6B64),
)

private val AkcentyCiemne = Akcenty(
    gotuj = Plakietka(Color(0xFF4A2717), Color(0xFFFFC9B0)),
    rozmroz = Plakietka(Color(0xFF15344A), Color(0xFFB9DCF2)),
    termos = Plakietka(Color(0xFF443306), Color(0xFFF7DA94)),
    lunchbox = Plakietka(Color(0xFF1F3A2F), Color(0xFFBFE3CF)),
    osoby = mapOf(
        "S" to Plakietka(Color(0xFF4A2120), Color(0xFFF6C3C0)),
        "P" to Plakietka(Color(0xFF1C2E47), Color(0xFFC3D6F2)),
        "L" to Plakietka(Color(0xFF34224A), Color(0xFFDCC8F0)),
    ),
    kropkiOsob = mapOf("S" to Color(0xFFE07A76), "P" to Color(0xFF7FA6DA), "L" to Color(0xFFB68DD6)),
    karta = Color(0xFF1C2622),
    obramowanie = Color(0xFF2C3833),
    tekstPomocniczy = Color(0xFFA9B8B1),
)

val LocalAkcenty = staticCompositionLocalOf { AkcentyJasne }

private val Jasny = lightColorScheme(
    primary = Color(0xFF2F6B55),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEBE3),
    onPrimaryContainer = Color(0xFF1F4A3B),
    secondary = Color(0xFFC4552D),
    onSecondary = Color.White,
    background = Color(0xFFFAF6EF),
    onBackground = Color(0xFF1E2B26),
    surface = Color(0xFFFAF6EF),
    onSurface = Color(0xFF1E2B26),
    surfaceVariant = Color(0xFFEFE8DC),
    onSurfaceVariant = Color(0xFF5B6B64),
    surfaceContainer = Color(0xFFFFFFFF),
    outline = Color(0xFFD8CFC0),
)

private val Ciemny = darkColorScheme(
    primary = Color(0xFF8FCBB0),
    onPrimary = Color(0xFF0F2E22),
    primaryContainer = Color(0xFF24473A),
    onPrimaryContainer = Color(0xFFCDEBDC),
    secondary = Color(0xFFF0A07E),
    onSecondary = Color(0xFF3E1A0A),
    background = Color(0xFF141C19),
    onBackground = Color(0xFFE6EEE9),
    surface = Color(0xFF141C19),
    onSurface = Color(0xFFE6EEE9),
    surfaceVariant = Color(0xFF26312C),
    onSurfaceVariant = Color(0xFFA9B8B1),
    surfaceContainer = Color(0xFF1C2622),
    outline = Color(0xFF3A4842),
)

private fun styl(rozmiar: Int, waga: FontWeight, wysokosc: Int = rozmiar + 6) =
    TextStyle(fontFamily = Nunito, fontSize = rozmiar.sp, fontWeight = waga, lineHeight = wysokosc.sp)

private val Typografia = Typography(
    headlineLarge = styl(30, FontWeight.ExtraBold, 36),
    headlineMedium = styl(26, FontWeight.ExtraBold, 32),
    titleLarge = styl(18, FontWeight.ExtraBold),
    titleMedium = styl(16, FontWeight.Bold),
    titleSmall = styl(14, FontWeight.Bold),
    bodyLarge = styl(15, FontWeight.Normal, 22),
    bodyMedium = styl(14, FontWeight.Normal, 20),
    bodySmall = styl(12, FontWeight.Normal, 17),
    labelLarge = styl(14, FontWeight.Bold),
    labelMedium = styl(12, FontWeight.ExtraBold),
    labelSmall = styl(11, FontWeight.ExtraBold),
)

@Composable
fun PlanTheme(motyw: String = "auto", content: @Composable () -> Unit) {
    val ciemny = when (motyw) {
        "jasny" -> false
        "ciemny" -> true
        else -> isSystemInDarkTheme()
    }
    // Ikony paska stanu i nawigacji dopasowane do wybranego motywu (nie do ustawień telefonu).
    val widok = LocalView.current
    if (!widok.isInEditMode) {
        SideEffect {
            val okno = (widok.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(okno, widok).apply {
                isAppearanceLightStatusBars = !ciemny
                isAppearanceLightNavigationBars = !ciemny
            }
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalAkcenty provides if (ciemny) AkcentyCiemne else AkcentyJasne) {
        MaterialTheme(
            colorScheme = if (ciemny) Ciemny else Jasny,
            typography = Typografia,
            content = content,
        )
    }
}
