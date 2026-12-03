"""Generuje przykładowy plan wbudowany w aplikację (tryb demonstracyjny, zanim pojawi się prawdziwy plan).
To NIE jest zatwierdzony plan rodziny – służy tylko do pokazania wyglądu aplikacji.
Aplikacja przesuwa daty tego planu na bieżący tydzień.
"""
import json
import shutil
from pathlib import Path

R = Path(__file__).resolve().parent.parent


def pos(typ, godz, miejsce, porcje, przepis=None, nazwa=None, partia=None, uwagi=None):
    d = {"typ": typ, "godz": godz, "miejsce": miejsce, "porcje": porcje}
    if przepis: d["przepis_id"] = przepis
    if nazwa: d["nazwa"] = nazwa
    if partia: d["partia_id"] = partia
    if uwagi: d["uwagi"] = uwagi
    return d


SN = lambda nazwa, **kw: pos("sniadanie", "6:15", "dom", {"S": "1 porcja", "P": "1,5 porcji", "L": "kanapki z serem"}, nazwa=nazwa, **kw)
II = lambda nazwa, **kw: pos("ii_sniadanie", "9:30", "lunchbox", {"S": "150 g", "P": "200 g", "L": "kanapka"}, nazwa=nazwa, **kw)
OB = lambda **kw: pos("obiad", "12:30", "termos", {"S": "300 g", "P": "380 g", "L": "obiad w szkole"}, **kw)
KO = lambda **kw: pos("kolacja", "19:00", "dom", {"S": "250 g", "P": "320 g", "L": "200 g"}, **kw)

plan = {
    "schemat": 1, "wersja": 1, "zaktualizowano": "2026-12-03T21:30:00+01:00",
    "tydzien": {"od": "2026-12-06", "do": "2026-12-12", "tytul": "PRZYKŁAD – nikumiso i warzywa pieczone"},
    "osoby": [{"id": "S", "imie": "Sandra"}, {"id": "P", "imie": "Patryk"}, {"id": "L", "imie": "Lidzia"}],
    "sesje": [
        {"data": "2026-12-06", "tytul": "Niedzielne gotowanie", "czas_min": 170, "partie": [
            {"partia_id": "nd-A", "przepis_id": "nikumiso", "mnoznik": 3, "jemy": ["2026-12-07", "2026-12-08"], "przechowywanie": "lodówka"},
            {"partia_id": "nd-B", "przepis_id": "warzywa-korzeniowe-pieczone", "mnoznik": 2, "jemy": ["2026-12-07", "2026-12-08", "2026-12-09"], "przechowywanie": "lodówka"},
            {"partia_id": "nd-C", "przepis_id": "pasta-z-burakow", "mnoznik": 1, "jemy": ["2026-12-07", "2026-12-08"], "przechowywanie": "lodówka"},
            {"partia_id": "nd-D", "przepis_id": "klopsiki-azjatyckie", "mnoznik": 3, "jemy": ["2026-12-09", "2026-12-10"], "przechowywanie": "zamrażarka"},
            {"partia_id": "nd-E", "przepis_id": "ryz-cebula-soczewica", "mnoznik": 2, "jemy": ["2026-12-09", "2026-12-10"], "przechowywanie": "zamrażarka"},
        ], "kroki": [
            {"nr": 1, "tekst": "Piekarnik 200°C: warzywa korzeniowe i buraki na blachy", "min": 45},
            {"nr": 2, "tekst": "W tym czasie: cebula na ryż z soczewicą (karmelizacja)", "min": 25},
            {"nr": 3, "tekst": "Klopsiki: masa, formowanie, air fryer 180°C", "min": 12},
            {"nr": 4, "tekst": "Nikumiso – potrójna partia w woku", "min": 15},
            {"nr": 5, "tekst": "Pasta z buraków z upieczonych buraków"},
            {"nr": 6, "tekst": "Klopsiki i ryż z soczewicą: ostudzić, porcjować, zamrozić"},
        ]},
        {"data": "2026-12-10", "tytul": "Czwartkowe gotowanie", "czas_min": 45, "partie": [
            {"partia_id": "cz-A", "przepis_id": "kurczak-w-ciescie", "mnoznik": 2, "jemy": ["2026-12-10", "2026-12-11"], "przechowywanie": "lodówka"},
            {"partia_id": "cz-B", "przepis_id": "marchewka-z-jajkiem", "mnoznik": 2, "jemy": ["2026-12-11", "2026-12-12"], "przechowywanie": "lodówka"},
        ], "kroki": [
            {"nr": 1, "tekst": "Kurczak w cieście – air fryer 190°C", "min": 12},
            {"nr": 2, "tekst": "Marchewka z jajkiem na śniadania pt–sob", "min": 10},
        ]},
    ],
    "dni": [
        {"data": "2026-12-07",
         "posilki": [SN("Pasta z buraków, chleb żytni razowy", przepis="pasta-z-burakow", partia="nd-C"),
                     II("Warzywa pieczone + jajko", partia="nd-B"),
                     OB(przepis="nikumiso", partia="nd-A", nazwa="Nikumiso z białą kaszą gryczaną", uwagi="Podgrzać do wrzenia, termos wygrzać wrzątkiem."),
                     KO(nazwa="Dorsz z air fryera, chimichurri, warzywa pieczone", przepis="chimichurri")],
         "czynnosci": [{"godz": "6:00", "rodzaj": "termos", "tekst": "Nikumiso do termosu", "opis": "Podgrzać do wrzenia", "osoby": ["S", "P"]}]},
        {"data": "2026-12-08",
         "posilki": [SN("Pasta z buraków, chleb żytni razowy", przepis="pasta-z-burakow", partia="nd-C"),
                     II("Warzywa pieczone + jajko", partia="nd-B"),
                     OB(przepis="nikumiso", partia="nd-A", nazwa="Nikumiso z białą kaszą gryczaną"),
                     KO(nazwa="Pierś z kurczaka z ziołami, surówka z kiszonej kapusty", przepis="surowka-kiszona-kapusta")],
         "czynnosci": [{"godz": "6:00", "rodzaj": "termos", "tekst": "Nikumiso do termosu", "osoby": ["S", "P"]},
                       {"godz": "20:00", "rodzaj": "rozmrazanie", "tekst": "Klopsiki i ryż z soczewicą na środę", "opis": "Z zamrażarki do lodówki, nie na blat"}]},
        {"data": "2026-12-09",
         "posilki": [SN("Serek wiejski z warzywami"),
                     II("Hummus z warzywami"),
                     OB(przepis="klopsiki-azjatyckie", partia="nd-D", nazwa="Klopsiki, ryż z soczewicą"),
                     KO(nazwa="Warzywa pieczone, jajko, chleb razowy", partia="nd-B")],
         "czynnosci": [{"godz": "6:00", "rodzaj": "termos", "tekst": "Klopsiki z ryżem do termosu", "osoby": ["S", "P"]}]},
        {"data": "2026-12-10",
         "posilki": [SN("Serek wiejski z warzywami"),
                     II("Kanapki z serem, mandarynka"),
                     OB(przepis="klopsiki-azjatyckie", partia="nd-D", nazwa="Klopsiki, ryż z soczewicą"),
                     KO(przepis="kurczak-w-ciescie", partia="cz-A", nazwa="Kurczak w cieście, glazurowana marchewka")],
         "czynnosci": [{"godz": "6:00", "rodzaj": "termos", "tekst": "Klopsiki z ryżem do termosu", "osoby": ["S", "P"]},
                       {"godz": "17:00", "rodzaj": "gotowanie", "tekst": "Czwartkowe gotowanie (45 min)"}]},
        {"data": "2026-12-11",
         "posilki": [SN("Marchewka z jajkiem, chleb razowy", przepis="marchewka-z-jajkiem", partia="cz-B"),
                     II("Kurczak w cieście w kanapce", partia="cz-A"),
                     OB(nazwa="Dorsz pieczony z kaszą jaglaną pomidorową", przepis="kasza-jaglana-pomidorowa"),
                     KO(nazwa="Kanapki z pastą jajeczną, surówka")]},
        {"data": "2026-12-12",
         "posilki": [SN("Marchewka z jajkiem, tosty", przepis="marchewka-z-jajkiem", partia="cz-B"),
                     pos("obiad", "13:30", "dom", {"S": "300 g", "P": "380 g", "L": "250 g"}, przepis="yakisoba-indyk"),
                     KO(nazwa="Placuszki z indykiem i kukurydzą", przepis="placuszki-kukurydza")],
         "czynnosci": [{"godz": "10:00", "rodzaj": "zakupy", "tekst": "Zakupy na kolejny tydzień", "opis": "Lista w Google Keep"}]},
    ],
    "zakupy": {"keep_url": "https://keep.google.com/", "dzialy": [
        {"nazwa": "Warzywa i owoce", "pozycje": ["marchew 2 kg", "buraki 1 kg", "seler korzeniowy 1 szt.", "pory 2 szt.", "mandarynki 1 kg"]},
        {"nazwa": "Mięso i ryby", "pozycje": ["mielona pierś z indyka 1,2 kg", "polędwiczki z kurczaka 500 g", "dorsz 600 g"]},
        {"nazwa": "Suche", "pozycje": ["kasza gryczana biała 1 kg", "soczewica zielona 500 g", "pasta miso 1 op."]},
    ]},
}

(R / "app/src/main/assets/przyklad_plan.json").write_text(json.dumps(plan, ensure_ascii=False, indent=1), encoding="utf-8")
shutil.copy(R / "dane/przepisy_v1.json", R / "app/src/main/assets/przyklad_przepisy.json")
print("Zapisano przykładowy plan i kopię bazy przepisów w assets/")
