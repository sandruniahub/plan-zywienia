/**
 * Plan żywienia – wspólny arkusz (od aplikacji 1.0.10).
 * Wklej do: Arkusz „Plan żywienia – wspólne” → Rozszerzenia → Apps Script → plik Kod.gs.
 * Wdróż: Wdróż → Nowe wdrożenie → Aplikacja internetowa; Wykonaj jako: Ja; Kto ma dostęp: Każdy.
 *
 * POST (treść JSON): {token, ops:[{typ:"uwaga",…} | {typ:"odhacz", klucz, stan, czas, kto}]}
 * GET  ?token=…&typ=stan → {ok, odhaczone:{klucz:0|1}, oceny:{przepis_id:[suma, liczba]}}
 */
const TOKEN = 'c2d2aa99cfab3344fd468c885b312803';
const ARK_UWAGI = 'uwagi';
const ARK_ODHACZONE = 'odhaczone';
const NAGL_UWAGI = ['zapisano', 'data', 'posilek', 'godz', 'danie', 'przepis_id', 'osoba', 'ocena', 'tagi', 'tekst', 'plan', 'id'];
const NAGL_ODHACZONE = ['klucz', 'stan', 'czas_ms', 'kto', 'zmieniono'];

function arkusz_(nazwa, naglowek) {
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  let sh = ss.getSheetByName(nazwa);
  if (!sh) {
    sh = ss.insertSheet(nazwa);
    sh.appendRow(naglowek);
    sh.setFrozenRows(1);
    sh.getRange(1, 1, 1, naglowek.length).setFontWeight('bold');
  }
  return sh;
}

function json_(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj)).setMimeType(ContentService.MimeType.JSON);
}

function doPost(e) {
  let dane;
  try { dane = JSON.parse(e.postData.contents); } catch (err) { return json_({ ok: false, blad: 'zly JSON' }); }
  if (!dane || dane.token !== TOKEN) return json_({ ok: false, blad: 'token' });
  const ops = Array.isArray(dane.ops) ? dane.ops : [];
  const lock = LockService.getScriptLock();
  lock.waitLock(20000);
  try {
    const shU = arkusz_(ARK_UWAGI, NAGL_UWAGI);
    const shO = arkusz_(ARK_ODHACZONE, NAGL_ODHACZONE);
    // Istniejące id uwag (ponowne wysłanie po zerwanym połączeniu nie dubluje wierszy).
    const nU = shU.getLastRow();
    const idUwag = new Set(nU > 1 ? shU.getRange(2, 12, nU - 1, 1).getValues().map(r => String(r[0])) : []);
    // Odhaczenia: jeden wiersz na klucz, wygrywa późniejszy czas z telefonu.
    const nO = shO.getLastRow();
    const wiersze = nO > 1 ? shO.getRange(2, 1, nO - 1, 4).getValues() : [];
    const indeks = {};
    wiersze.forEach((r, i) => { indeks[String(r[0])] = i; });
    let zmienioneO = false;
    const noweU = [];
    ops.forEach(op => {
      if (op.typ === 'uwaga') {
        if (op.id && idUwag.has(String(op.id))) return;
        noweU.push([new Date(Number(op.czas) || Date.now()), op.data || '', op.posilek || '', op.godz || '', op.danie || '',
          op.przepis_id || '', op.osoba || '', Number(op.ocena) || '', (op.tagi || []).join(', '), op.tekst || '', op.plan || '', op.id || '']);
        if (op.id) idUwag.add(String(op.id));
      } else if (op.typ === 'odhacz' && op.klucz) {
        const k = String(op.klucz), czas = Number(op.czas) || Date.now(), stan = Number(op.stan) ? 1 : 0;
        if (k in indeks) {
          const r = wiersze[indeks[k]];
          if (czas >= Number(r[2])) { r[1] = stan; r[2] = czas; r[3] = op.kto || ''; r[4] = new Date(czas); zmienioneO = true; }
        } else {
          indeks[k] = wiersze.length;
          wiersze.push([k, stan, czas, op.kto || '', new Date(czas)]);
          zmienioneO = true;
        }
      }
    });
    if (noweU.length) shU.getRange(shU.getLastRow() + 1, 1, noweU.length, NAGL_UWAGI.length).setValues(noweU);
    if (zmienioneO && wiersze.length) {
      const pelne = wiersze.map(r => [r[0], r[1], r[2], r[3], r[4] instanceof Date ? r[4] : new Date(Number(r[2]))]);
      shO.getRange(2, 1, pelne.length, NAGL_ODHACZONE.length).setValues(pelne);
    }
    return json_({ ok: true, uwagi: noweU.length });
  } finally {
    lock.releaseLock();
  }
}

function doGet(e) {
  const p = (e && e.parameter) || {};
  if (p.token !== TOKEN) return json_({ ok: false, blad: 'token' });
  const shU = arkusz_(ARK_UWAGI, NAGL_UWAGI);
  const shO = arkusz_(ARK_ODHACZONE, NAGL_ODHACZONE);
  const odhaczone = {};
  const nO = shO.getLastRow();
  if (nO > 1) shO.getRange(2, 1, nO - 1, 2).getValues().forEach(r => { odhaczone[String(r[0])] = Number(r[1]) ? 1 : 0; });
  const oceny = {};
  const nU = shU.getLastRow();
  if (nU > 1) shU.getRange(2, 6, nU - 1, 3).getValues().forEach(r => {
    const id = String(r[0]), o = Number(r[2]);
    if (!id || !(o >= 1 && o <= 5)) return;
    if (!oceny[id]) oceny[id] = [0, 0];
    oceny[id][0] += o; oceny[id][1] += 1;
  });
  return json_({ ok: true, odhaczone: odhaczone, oceny: oceny });
}

/** Do ręcznego testu w edytorze (wybierz testUwagi → Uruchom): dopisuje próbną uwagę. */
function testUwagi() {
  const wynik = doPost({ postData: { contents: JSON.stringify({ token: TOKEN, ops: [{ typ: 'uwaga', id: 'test-' + Date.now(), czas: Date.now(), data: '2026-12-13', posilek: 'Test', danie: 'Test', ocena: 5, tagi: ['Smakowało'], tekst: 'próba' }] }) } });
  Logger.log(wynik.getContent());
}
