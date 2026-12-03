"""Walidator plików danych aplikacji „Plan żywienia” (schemat 1).

Użycie: python3 narzedzia/waliduj.py dane/*.json
Sprawdza strukturę, daty, godziny, powiązania przepis_id / partia_id oraz zasadę
„to samo danie najwyżej 2 dni w tygodniu” (ostrzeżenie). Kod wyjścia 1 = błędy.
"""
import json
import re
import sys
from collections import Counter
from datetime import date, timedelta
from pathlib import Path

TYPY = {"sniadanie", "ii_sniadanie", "obiad", "podwieczorek", "kolacja", "przekaska"}
RODZAJE = {"gotowanie", "rozmrazanie", "termos", "lunchbox", "zakupy", "inne"}
GODZ = re.compile(r"^\d{1,2}:\d{2}$")
NAZWA_PLANU = re.compile(r"^plan_(\d{4}-\d{2}-\d{2})_v(\d+)\.json$")
NAZWA_PRZEPISOW = re.compile(r"^przepisy_v(\d+)\.json$")

bledy, ostrzezenia = [], []


def blad(plik, msg):
    bledy.append(f"{plik}: {msg}")


def uwaga(plik, msg):
    ostrzezenia.append(f"{plik}: {msg}")


def data_ok(plik, s, gdzie):
    try:
        return date.fromisoformat(s)
    except Exception:
        blad(plik, f"{gdzie}: zła data '{s}' (oczekiwano RRRR-MM-DD)")
        return None


def sprawdz_przepisy(plik, d):
    ids = set()
    if d.get("schemat") != 1:
        blad(plik, "schemat musi być 1")
    for i, p in enumerate(d.get("przepisy", [])):
        g = f"przepis[{i}]"
        for pole in ("id", "nazwa"):
            if not isinstance(p.get(pole), str) or not p.get(pole):
                blad(plik, f"{g}: brak pola '{pole}'")
        if p.get("id") in ids:
            blad(plik, f"{g}: powtórzone id '{p.get('id')}'")
        ids.add(p.get("id"))
        if not p.get("skladniki"):
            uwaga(plik, f"{g} ({p.get('nazwa')}): brak składników")
        for j, s in enumerate(p.get("skladniki", [])):
            if not s.get("nazwa"):
                blad(plik, f"{g}.skladniki[{j}]: brak nazwy")
            if "ilosc" in s and not isinstance(s["ilosc"], (int, float)):
                blad(plik, f"{g}.skladniki[{j}]: ilosc musi być liczbą")
        for j, k in enumerate(p.get("kroki", [])):
            if not isinstance(k, dict) or not k.get("tekst"):
                blad(plik, f"{g}.kroki[{j}]: krok musi mieć 'tekst'")
    return ids


def sprawdz_plan(plik, d, przepisy_ids):
    m = NAZWA_PLANU.match(Path(plik).name)
    if d.get("schemat") != 1:
        blad(plik, "schemat musi być 1")
    t = d.get("tydzien") or {}
    od = data_ok(plik, t.get("od", ""), "tydzien.od")
    do = data_ok(plik, t.get("do", ""), "tydzien.do")
    if od and do and do < od:
        blad(plik, "tydzien.do przed tydzien.od")
    if m and od and m.group(1) != od.isoformat():
        uwaga(plik, f"data w nazwie pliku ({m.group(1)}) ≠ tydzien.od ({od})")
    if m and int(m.group(2)) != d.get("wersja"):
        blad(plik, f"wersja w nazwie (v{m.group(2)}) ≠ pole wersja ({d.get('wersja')})")
    osoby = {o.get("id") for o in d.get("osoby", [])}

    partie = {}
    for s in d.get("sesje", []):
        data_ok(plik, s.get("data", ""), "sesja.data")
        for p in s.get("partie", []):
            pid = p.get("partia_id")
            if pid in partie:
                blad(plik, f"powtórzona partia '{pid}'")
            partie[pid] = p
            if przepisy_ids is not None and p.get("przepis_id") not in przepisy_ids:
                blad(plik, f"partia {pid}: nieznany przepis_id '{p.get('przepis_id')}'")
            for j in p.get("jemy", []):
                data_ok(plik, j, f"partia {pid}.jemy")

    dania = Counter()
    for dz in d.get("dni", []):
        dd = data_ok(plik, dz.get("data", ""), "dzien.data")
        if dd and od and do and not (od <= dd <= do):
            blad(plik, f"dzień {dd} poza zakresem tygodnia")
        widziane = set()
        for i, p in enumerate(dz.get("posilki", [])):
            g = f"{dz.get('data')} posilek[{i}]"
            if p.get("typ") not in TYPY:
                blad(plik, f"{g}: nieznany typ '{p.get('typ')}' (dozwolone: {', '.join(sorted(TYPY))})")
            if p.get("godz") and not GODZ.match(p["godz"]):
                blad(plik, f"{g}: zła godzina '{p['godz']}'")
            if not p.get("nazwa") and not p.get("przepis_id"):
                blad(plik, f"{g}: potrzebna 'nazwa' albo 'przepis_id'")
            if p.get("przepis_id") and przepisy_ids is not None and p["przepis_id"] not in przepisy_ids:
                blad(plik, f"{g}: nieznany przepis_id '{p['przepis_id']}'")
            if p.get("partia_id") and p["partia_id"] not in partie:
                blad(plik, f"{g}: nieznana partia_id '{p['partia_id']}'")
            for os_id in p.get("porcje", {}):
                if osoby and os_id not in osoby:
                    blad(plik, f"{g}: porcja dla nieznanej osoby '{os_id}'")
            klucz = p.get("przepis_id") or p.get("nazwa")
            if p.get("typ") in ("obiad", "kolacja") and klucz not in widziane:
                dania[klucz] += 1
                widziane.add(klucz)
        for i, c in enumerate(dz.get("czynnosci", [])):
            g = f"{dz.get('data')} czynnosc[{i}]"
            if not c.get("tekst"):
                blad(plik, f"{g}: brak tekstu")
            if c.get("rodzaj", "inne") not in RODZAJE:
                blad(plik, f"{g}: nieznany rodzaj '{c.get('rodzaj')}'")
            if c.get("godz") and not GODZ.match(c["godz"]):
                blad(plik, f"{g}: zła godzina '{c['godz']}'")
    for danie, n in dania.items():
        if n > 2:
            uwaga(plik, f"danie '{danie}' jako obiad/kolacja w {n} dniach (zasada: maks. 2)")


def main(pliki):
    dane = {}
    for p in pliki:
        try:
            dane[p] = json.loads(Path(p).read_text(encoding="utf-8"))
        except Exception as e:
            blad(p, f"niepoprawny JSON: {e}")
    przepisy_ids = None
    for p, d in dane.items():
        if "przepisy" in d:
            ids = sprawdz_przepisy(p, d)
            przepisy_ids = (przepisy_ids or set()) | ids
    for p, d in dane.items():
        if "tydzien" in d:
            sprawdz_plan(p, d, przepisy_ids)
    for o in ostrzezenia:
        print("UWAGA:", o)
    for b in bledy:
        print("BŁĄD: ", b)
    print(f"Sprawdzono {len(dane)} plik(ów): {len(bledy)} błędów, {len(ostrzezenia)} uwag.")
    return 1 if bledy else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
