# Plan żywienia – aplikacja Android

Rodzinna aplikacja tylko do odczytu: tygodniowy jadłospis (co, kiedy, kto, ile), przepisy z oznaczeniem dnia gotowania,
sesje gotowania, lista zakupów (podgląd + link do Google Keep) i przypomnienia (rozmrażanie, termos, gotowanie).
Działa offline; dane pobiera z folderu na Dysku Google.

Plan i projekt graficzny: dokumenty w projekcie „Dieta” w Claude.

## Jak to działa

```
rozmowa z Claude → „zatwierdzam” → plan_RRRR-MM-DD_vN.json (+ przepisy_vN.json)
  → folder Dysku „Plan żywienia – dane aplikacji” → telefony (sync co 6 h / przeciągnięcie w dół)
```

- Folder danych: `1TRMwoCQPgKjS9gqo3ZZdK_SiW-5t19FC` (podfoldery `Archiwum`, `apk`).
- Każda zmiana planu = nowy plik z wyższym `vN` (złącze Dysku nie nadpisuje treści plików). Aplikacja bierze najwyższą wersję dla każdego tygodnia.
- Nowa wersja aplikacji: plik `PlanZywienia-1.0.N.apk` w podfolderze `apk` → w aplikacji pojawia się baner „Pobierz”.
- W aplikacji NIE ma danych zdrowotnych, kalorii, leków ani suplementów.

## Pliki

| Ścieżka | Co to jest |
| --- | --- |
| `app/` | kod aplikacji (Kotlin, Jetpack Compose, WorkManager, OkHttp) |
| `dane/przepisy_v1.json` | baza przepisów (18 przepisów z „Bento”, w naszej wersji) |
| `app/src/main/assets/` | przykładowy plan pokazywany, zanim pojawi się prawdziwy |
| `narzedzia/waliduj.py` | walidator JSON – uruchamiany przed każdym wgraniem i w CI |
| `keystore/planzywienia.p12` | klucz podpisu (zaszyfrowany; hasło tylko w sekrecie repozytorium) |

## Kompilacja (GitHub Actions)

Każdy push do `main` buduje APK (zakładka **Actions** → ostatnie uruchomienie → *Artifacts*).
Wymagane sekrety repozytorium (*Settings → Secrets and variables → Actions*):

| Sekret | Wartość |
| --- | --- |
| `KEYSTORE_PASSWORD` | hasło klucza podpisu (plik na prywatnym Dysku Sandry) |
| `DRIVE_API_KEY` | klucz API Google Drive (Google Cloud Console) |

Bez `KEYSTORE_PASSWORD` powstaje tylko testowy APK podpisany kluczem debug (nie da się go potem aktualizować).
Bez `DRIVE_API_KEY` aplikacja działa wyłącznie na danych przykładowych.

## Klucz API (jednorazowo)

1. https://console.cloud.google.com → nowy projekt „Plan zywienia”.
2. *APIs & Services → Library* → **Google Drive API** → *Enable*.
3. *Credentials → Create credentials → API key*.
4. Ogranicz klucz: *Application restrictions* = **Android apps**, pakiet `pl.rodzina.planzywienia`,
   SHA-1 `05:EC:BB:BE:5B:0D:82:02:6B:D6:F6:9B:29:84:D5:21:6C:C8:88:3C`;
   *API restrictions* = tylko **Google Drive API**.
5. Wkleić klucz jako sekret `DRIVE_API_KEY`.

Folder danych („Plan żywienia”) musi być udostępniony jako „Każda osoba mająca link – Przeglądający” (NIE „Edytujący” – link jest zapisany w aplikacji).

## Walidacja danych

```
python3 narzedzia/waliduj.py dane/*.json
```
