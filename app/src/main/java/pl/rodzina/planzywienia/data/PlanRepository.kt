package pl.rodzina.planzywienia.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pl.rodzina.planzywienia.BuildConfig
import java.io.File
import java.time.LocalDate

/** Wszystko, co aplikacja wie w danej chwili. */
data class Snapshot(
    val plany: List<Plan> = emptyList(),
    val przepisy: Map<String, Przepis> = emptyMap(),
    val wersjaPrzepisow: Int = 0,
    val demo: Boolean = false,
    val nowaAplikacja: NowaWersja? = null,
) {
    /** Plan, którego tydzień obejmuje podany dzień (przy kilku – najnowszy). */
    fun planNa(dzien: LocalDate): Plan? = plany
        .filter { runCatching { !dzien.isBefore(LocalDate.parse(it.tydzien.od)) && !dzien.isAfter(LocalDate.parse(it.tydzien.doDnia)) }.getOrDefault(false) }
        .maxByOrNull { it.tydzien.od + "%04d".format(it.wersja) }

    fun dzien(dzien: LocalDate): Dzien? = planNa(dzien)?.dni?.firstOrNull { it.data == dzien.toString() }

    /** Partia (z sesji gotowania) o danym id w planie obejmującym dzień. */
    fun partia(partiaId: String?): Pair<Sesja, Partia>? {
        if (partiaId == null) return null
        for (plan in plany) for (s in plan.sesje) for (p in s.partie) if (p.partiaId == partiaId) return s to p
        return null
    }
}

data class NowaWersja(val nazwa: String, val kod: Int, val link: String, val id: String = "")

data class WynikSynchronizacji(val zmiany: Boolean, val bledy: List<String>)

class PlanRepository(private val context: Context) {

    private val dir = File(context.filesDir, "dane").apply { mkdirs() }
    private val prefs = Prefs(context)
    private val drive = DriveClient(context)

    private val planRegex = Regex("""^plan_(\d{4}-\d{2}-\d{2})_v(\d+)\.json$""")
    private val przepisyRegex = Regex("""^przepisy_v(\d+)\.json$""")
    private val apkRegex = Regex("""^PlanZywienia-(\d+)\.(\d+)\.(\d+)\.apk$""")

    /** Odczyt z pamięci telefonu; przy pierwszym uruchomieniu – dane przykładowe z aplikacji. */
    fun loadLocal(): Snapshot {
        val plany = dir.listFiles { f -> planRegex.matches(f.name) }.orEmpty()
            .mapNotNull { f -> runCatching { PlanJson.decodeFromString(Plan.serializer(), f.readText()) }.getOrNull() }
        val przepisyFile = dir.listFiles { f -> przepisyRegex.matches(f.name) }.orEmpty()
            .maxByOrNull { przepisyRegex.find(it.name)!!.groupValues[1].toInt() }
        val baza = przepisyFile?.let { f ->
            runCatching { PlanJson.decodeFromString(BazaPrzepisow.serializer(), f.readText()) }.getOrNull()
        }
        if (plany.isEmpty() && baza == null) return demo()
        return Snapshot(
            plany = plany.sortedBy { it.tydzien.od },
            przepisy = baza?.przepisy?.associateBy { it.id } ?: emptyMap(),
            wersjaPrzepisow = baza?.wersja ?: 0,
            nowaAplikacja = prefs.nowaWersja()?.takeIf { it.kod > BuildConfig.VERSION_CODE },
        )
    }

    private fun demo(): Snapshot {
        val plan = runCatching {
            PlanJson.decodeFromString(Plan.serializer(), asset("przyklad_plan.json"))
        }.getOrNull()
        val baza = runCatching {
            PlanJson.decodeFromString(BazaPrzepisow.serializer(), asset("przyklad_przepisy.json"))
        }.getOrNull()
        return Snapshot(
            plany = listOfNotNull(plan?.let { przesunNaBiezacyTydzien(it) }),
            przepisy = baza?.przepisy?.associateBy { it.id } ?: emptyMap(),
            wersjaPrzepisow = baza?.wersja ?: 0,
            demo = true,
        )
    }

    /** Przykładowy plan zaczyna się w niedzielę – przesuwamy go tak, by obejmował bieżący tydzień. */
    private fun przesunNaBiezacyTydzien(plan: Plan): Plan {
        val od = runCatching { LocalDate.parse(plan.tydzien.od) }.getOrNull() ?: return plan
        val dzis = LocalDate.now()
        val niedziela = dzis.minusDays((dzis.dayOfWeek.value % 7).toLong())
        val n = java.time.temporal.ChronoUnit.DAYS.between(od, niedziela)
        fun p(d: String) = runCatching { LocalDate.parse(d).plusDays(n).toString() }.getOrDefault(d)
        return plan.copy(
            tydzien = plan.tydzien.copy(od = p(plan.tydzien.od), doDnia = p(plan.tydzien.doDnia)),
            dni = plan.dni.map { it.copy(data = p(it.data)) },
            sesje = plan.sesje.map { s ->
                s.copy(data = p(s.data), partie = s.partie.map { pa -> pa.copy(jemy = pa.jemy.map(::p)) })
            },
        )
    }

    private fun asset(name: String) = context.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() }

    /** Pobiera z Dysku najnowsze pliki. Zły plik jest pomijany – zostaje poprzednia wersja. */
    suspend fun sync(): WynikSynchronizacji = withContext(Dispatchers.IO) {
        if (!drive.hasKey) return@withContext WynikSynchronizacji(false, listOf("Ta wersja aplikacji nie ma klucza Dysku Google."))
        val bledy = mutableListOf<String>()
        val pliki = drive.listFolder(BuildConfig.DRIVE_FOLDER_ID)

        // Plany: dla każdej daty początku tygodnia – najwyższa wersja.
        val plany = pliki.mapNotNull { f -> planRegex.find(f.name)?.let { m -> Triple(f, m.groupValues[1], m.groupValues[2].toInt()) } }
            .groupBy { it.second }
            .map { (_, lista) -> lista.maxBy { it.third }.first }
        val przepisy = pliki.mapNotNull { f -> przepisyRegex.find(f.name)?.let { m -> f to m.groupValues[1].toInt() } }
            .maxByOrNull { it.second }?.first

        val docelowe = (plany + listOfNotNull(przepisy)).map { it.name }.toSet()
        var zmiany = false
        for (f in plany + listOfNotNull(przepisy)) {
            val cel = File(dir, f.name)
            if (cel.exists()) continue
            try {
                val tekst = drive.download(f.id)
                // Walidacja przed zapisem.
                if (f.name.startsWith("plan_")) PlanJson.decodeFromString(Plan.serializer(), tekst)
                else PlanJson.decodeFromString(BazaPrzepisow.serializer(), tekst)
                val tmp = File(dir, f.name + ".tmp")
                tmp.writeText(tekst)
                tmp.renameTo(cel)
                zmiany = true
            } catch (e: Exception) {
                bledy += "${f.name}: ${e.message ?: "błąd odczytu"}"
            }
        }
        // Usuń lokalne pliki, których nie ma już w folderze (przeniesione do Archiwum),
        // ale tylko gdy mamy ich następców – inaczej zostaw, żeby aplikacja nie została pusta.
        if (bledy.isEmpty()) {
            dir.listFiles().orEmpty()
                .filter { (planRegex.matches(it.name) || przepisyRegex.matches(it.name)) && it.name !in docelowe }
                .forEach { if (it.delete()) zmiany = true }
        }

        // Nowa wersja aplikacji w podfolderze "apk".
        runCatching {
            val apkFolder = pliki.firstOrNull { it.mimeType == "application/vnd.google-apps.folder" && it.name == "apk" }
            if (apkFolder != null) {
                val najnowszy = drive.listFolder(apkFolder.id)
                    .mapNotNull { f -> apkRegex.find(f.name)?.let { m -> f to m.groupValues[3].toInt() } }
                    .maxByOrNull { it.second }
                if (najnowszy != null && najnowszy.second > BuildConfig.VERSION_CODE) {
                    prefs.zapiszNowaWersje(NowaWersja(najnowszy.first.name, najnowszy.second,
                        "https://drive.google.com/file/d/${najnowszy.first.id}/view", najnowszy.first.id))
                } else prefs.zapiszNowaWersje(null)
            }
        }
        prefs.ostatniaSynchronizacja = System.currentTimeMillis()
        WynikSynchronizacji(zmiany, bledy)
    }
}
