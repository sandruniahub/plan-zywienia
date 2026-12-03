"""Generuje dane/przepisy_v1.json – przepisy z „Lunchbox na każdy dzień. Bento” (M. Bareła)
w wersji dostosowanej do zasad rodziny (stan 27.11.2026, notatka claude/przepisy_bento.md).
Sposób przygotowania opisany własnymi słowami, w skrócie; pełny tekst – w książce (podane strony).

Uruchom: python3 narzedzia/przepisy_bento.py
"""
import json
from pathlib import Path

ZR = "Bareła, Bento"
T74 = "Drób: 74°C w środku (termometr z sondą); przy podgrzewaniu też do 74°C."


def s(nazwa, ilosc=None, jedn=None, uwagi=None, grupa=None):
    d = {"nazwa": nazwa}
    if ilosc is not None:
        d["ilosc"] = ilosc
    if jedn:
        d["jednostka"] = jedn
    if uwagi:
        d["uwagi"] = uwagi
    if grupa:
        d["grupa"] = grupa
    return d


def k(tekst, minuty=None):
    d = {"tekst": tekst}
    if minuty:
        d["min"] = minuty
    return d


P = []

P.append(dict(
    id="kotlety-papryka-kukurydza", nazwa="Kotlety z papryką i kukurydzą", zrodlo=f"{ZR} #34, s. 202",
    porcje_bazowe=2, czas_min=25,
    skladniki=[s("pierś z kurczaka", 250, "g"), s("papryka czerwona (poza sezonem mrożona lub tarta marchew)", 0.5, "szt."),
               s("cebula biała", 0.5, "szt."), s("czosnek", 1, "ząbek"), s("kukurydza", 2, "łyżki"),
               s("szczypiorek", 1, "łyżka"), s("natka pietruszki", 2, "łyżki"), s("musztarda dijon pikantna", 1, "łyżeczka"),
               s("czubryca czerwona", 1, "łyżeczka"), s("jajka", 2, "szt."), s("mąka ziemniaczana", 2.5, "łyżki"),
               s("olej rzepakowy", 2, "łyżeczki")],
    kroki=[k("Kurczaka i paprykę pokroić w drobną kostkę, cebulę w kostkę, czosnek posiekać."),
           k("Cebulę zeszklić na 2 łyżeczkach oleju i ostudzić.", 5),
           k("Wymieszać mięso z czosnkiem, papryką, kukurydzą, ziołami, musztardą i cebulą; doprawić czubrycą i pieprzem."),
           k("Wmieszać roztrzepane jajka i mąkę ziemniaczaną."),
           k("Formować małe placki; piec w air fryerze 180°C posmarowane olejem (lub smażyć na małym ogniu na minimum tłuszczu).", 12)],
    przechowywanie="Lodówka do 3 dni; można mrozić. Na zimno lub podgrzane.",
    nasze_zmiany="Air fryer zamiast smażenia; papryka poza sezonem – mrożona/pieczona albo tarta marchew.",
    temp_kontrola=T74, znaczniki=["lunchbox", "mrozenie", "dla_lidzi"]))

P.append(dict(
    id="surowka-kiszona-kapusta", nazwa="Surówka z kiszonej kapusty i marchewki", zrodlo=f"{ZR} #34, s. 205",
    porcje_bazowe=2, czas_min=10,
    skladniki=[s("kapusta kiszona", 250, "g"), s("marchew mała", 1, "szt."), s("cebulka mała", 1, "szt."),
               s("olej rzepakowy tłoczony na zimno", 2, "łyżki"), s("pieprz", None, "do smaku")],
    kroki=[k("Kapustę odcisnąć i pokroić, marchew zetrzeć na drobnych oczkach, cebulę posiekać."),
           k("Wymieszać, doprawić pieprzem (cukier można pominąć), polać olejem.")],
    przechowywanie="Zamknięty pojemnik, lodówka do 5 dni.",
    nasze_zmiany="Bez cukru. Olej liczony jako tłuszcz posiłku.",
    znaczniki=["lunchbox"]))

P.append(dict(
    id="klopsiki-azjatyckie", nazwa="Azjatyckie klopsiki", zrodlo=f"{ZR} #35, s. 206",
    porcje_bazowe=2, czas_min=25,
    skladniki=[s("mielona pierś z indyka lub kurczaka", 300, "g"), s("czosnek", 1, "ząbek"), s("szalotka", 0.5, "szt."),
               s("imbir drobno posiekany", 1, "łyżeczka"), s("chili", None, "kawałek", "pominąć dla Lidzi"),
               s("żółtko", 1, "szt."), s("sezam prażony", 1, "łyżeczka"),
               s("sos sojowy o obniżonej zawartości soli", 2, "łyżki", grupa="Sos"),
               s("ocet ryżowy (zamiast mirinu)", 2, "łyżki", grupa="Sos"), s("woda", 1, "łyżka", grupa="Sos"),
               s("cukier brązowy lub miód", 0.5, "łyżki", grupa="Sos"), s("mąka ziemniaczana", 0.25, "łyżeczki", grupa="Sos")],
    kroki=[k("Do mięsa dodać posiekany czosnek, szalotkę, imbir, (chili), pieprz i żółtko; wyrobić."),
           k("Mokrymi dłońmi formować klopsiki."),
           k("Piec w air fryerze 180°C (lub smażyć na 1 łyżce oleju, potem chwilę pod przykryciem).", 12),
           k("Składniki sosu wymieszać, mąkę rozprowadzić w odrobinie wody; zagotować do zgęstnienia i obtoczyć klopsiki.", 3),
           k("Po ostudzeniu posypać sezamem.")],
    przechowywanie="Lodówka do 2 dni; mrożenie – tak (z sosem lub bez).",
    nasze_zmiany="Mielona pierś zamiast mięsa ze skórą; mirin → ocet ryżowy; cukier o połowę; air fryer.",
    temp_kontrola=T74, znaczniki=["termos", "mrozenie", "lunchbox"]))

P.append(dict(
    id="kurczak-w-ciescie", nazwa="Kurczak w cieście", zrodlo=f"{ZR} #39, s. 220",
    porcje_bazowe=2, czas_min=25,
    skladniki=[s("polędwiczki z kurczaka", 250, "g"), s("dymka ze szczypiorem", 1, "szt."), s("mąka pszenna", 60, "g"),
               s("woda lub mleko", 50, "g"), s("jajko", 1, "szt."), s("oregano suszone", 1, "łyżeczka"),
               s("tymianek suszony", 0.5, "łyżeczki"), s("papryka ostra", 0.25, "łyżeczki", "pominąć dla Lidzi"),
               s("natka pietruszki", 1, "łyżka"), s("olej (spray)", None, "do posmarowania")],
    kroki=[k("Mięso pokroić w paski, lekko posolić; dymkę posiekać."),
           k("Mąkę wymieszać z wodą/mlekiem i jajkiem, dodać przyprawy, dymkę i natkę."),
           k("Paski zanurzać w cieście, spryskać olejem i piec w air fryerze 190–200°C, w połowie obrócić.", 12)],
    przechowywanie="Lodówka do 3 dni; mrożenie możliwe (odświeżyć w air fryerze).",
    nasze_zmiany="Air fryer zamiast smażenia w oleju.",
    temp_kontrola=T74, znaczniki=["lunchbox", "dla_lidzi"]))

P.append(dict(
    id="ryz-cebula-soczewica", nazwa="Ryż z cebulą i soczewicą", zrodlo=f"{ZR} #39, s. 222",
    porcje_bazowe=2, czas_min=40,
    skladniki=[s("ryż brązowy lub basmati, ugotowany", 1.25, "szklanki"), s("soczewica brązowa/zielona, ugotowana", 1, "szklanka", "więcej niż w oryginale"),
               s("cebula czerwona", 3, "szt."), s("ocet balsamiczny ciemny", 2, "łyżki"), s("olej rzepakowy", 1, "łyżka")],
    kroki=[k("Cebule pokroić w piórka i dusić na oleju na małym ogniu, mieszając, aż się skarmelizują.", 25),
           k("Wlać ocet, dodać ryż i soczewicę, wymieszać, doprawić solą i pieprzem.")],
    przechowywanie="Lodówka do 3 dni; mrożenie – tak. Na zimno lub ciepło.",
    nasze_zmiany="Soczewica ~1:1 z ryżem, ryż brązowy/basmati, bez cukru.",
    znaczniki=["termos", "mrozenie", "lunchbox"]))

P.append(dict(
    id="marchewka-glazurowana", nazwa="Glazurowana marchewka", zrodlo=f"{ZR} #39, s. 223",
    porcje_bazowe=2, czas_min=20,
    skladniki=[s("marchew", 300, "g"), s("olej rzepakowy (zamiast masła klarowanego)", 1, "łyżka"),
               s("tymianek", 0.5, "łyżeczki"), s("miód", 1, "łyżeczka")],
    kroki=[k("Marchew pokroić w kawałki ok. 1 cm i ugotować w lekko osolonej wodzie do miękkości.", 10),
           k("Na oleju podsmażyć tymianek, dodać marchew na 2–3 min, doprawić, dodać miód i smażyć jeszcze ok. 2 min.", 5)],
    przechowywanie="Lodówka do 3 dni.",
    nasze_zmiany="Olej zamiast masła klarowanego.",
    znaczniki=["termos", "lunchbox", "dla_lidzi"]))

P.append(dict(
    id="chimichurri", nazwa="Chimichurri", zrodlo=f"{ZR} #42, s. 234",
    porcje_bazowe=5, czas_min=10,
    skladniki=[s("natka pietruszki posiekana", 0.5, "szklanki"), s("czosnek", 2, "ząbki"), s("chili (łagodnie)", 1, "szt."),
               s("ocet z czerwonego wina", 1, "łyżka"), s("sok z cytryny", 1, "łyżka"), s("oliwa", 60, "ml")],
    kroki=[k("Czosnek utrzeć na pastę, chili bez pestek posiekać."),
           k("Natkę wymieszać z czosnkiem, chili, octem, sokiem z cytryny i oliwą; doprawić."),
           k("Przełożyć do słoika i odstawić na kilka godzin do lodówki.")],
    przechowywanie="Zakręcony słoik, lodówka do 5 dni.",
    nasze_zmiany="Dawkować łyżeczką – ok. 1 łyżka na porcję.",
    znaczniki=["lunchbox"]))

P.append(dict(
    id="kasza-jaglana-pomidorowa", nazwa="Pomidorowa kasza jaglana", zrodlo=f"{ZR} #42, s. 235",
    porcje_bazowe=2, czas_min=15,
    skladniki=[s("kasza jaglana ugotowana na sypko", 2, "szklanki"), s("cebula", 2, "szt."), s("czosnek", 3, "ząbki"),
               s("chili", None, "kawałek", "opcjonalnie"), s("koncentrat pomidorowy", 3, "łyżeczki"),
               s("oliwki", 12, "szt."), s("olej", 1, "łyżka"),
               s("feta z mleka pasteryzowanego", None, "trochę", "opcjonalnie"), s("natka lub bazylia", None, "do posypania")],
    kroki=[k("Cebulę w kostkę, czosnek i chili posiekać, oliwki w plasterki."),
           k("Podsmażyć cebulę, czosnek i chili na oleju.", 5),
           k("Dodać koncentrat na 1 min, wmieszać kaszę, doprawić, dodać oliwki i podgrzać.", 3),
           k("Ser i zioła dodać przed podaniem.")],
    przechowywanie="Lodówka do 3 dni; ser i zioła dodawać na bieżąco.",
    nasze_zmiany="Feta tylko z mleka pasteryzowanego, mała ilość lub bez; bazylia poza sezonem → natka.",
    znaczniki=["termos", "lunchbox"]))

P.append(dict(
    id="tofu-teriyaki", nazwa="Tofu teriyaki (lub kurczak teriyaki)", zrodlo=f"{ZR} #47, s. 246",
    porcje_bazowe=2, czas_min=20,
    skladniki=[s("tofu naturalne (lub pierś z kurczaka w kostce)", 190, "g"), s("czosnek", 1, "ząbek"),
               s("imbir drobno pokrojony", 1, "łyżeczka"), s("sezam prażony", 1, "łyżka"), s("olej", 2, "łyżeczki"),
               s("sos sojowy o obniżonej zawartości soli", 4, "łyżki", grupa="Sos"),
               s("ocet ryżowy lub sok z limonki", 3, "łyżki", "zamiast mirinu i sake", grupa="Sos"),
               s("woda", 2, "łyżki", grupa="Sos"), s("melasa lub brązowy cukier", 1, "łyżka", grupa="Sos")],
    kroki=[k("Tofu mocno odcisnąć w ręczniku papierowym, pokroić w kostkę; składniki sosu wymieszać."),
           k("Tofu smażyć na oleju na złoto.", 6),
           k("Dodać czosnek i imbir na 30–45 s, wlać sos i gotować do zgęstnienia.", 4),
           k("Posypać sezamem.")],
    przechowywanie="Lodówka do 3 dni. Podawać podgrzane.",
    nasze_zmiany="Bez sake; mirin → ocet ryżowy; słodzidło maks. 1 łyżka; sos sojowy o obniżonej soli. Do tego warzywa z parowaru.",
    temp_kontrola="Przy wersji z kurczakiem: 74°C w środku.", znaczniki=["termos"]))

P.append(dict(
    id="pasta-z-burakow", nazwa="Pasta z buraków z ogórkiem", zrodlo=f"{ZR} #49, s. 256",
    porcje_bazowe=2, czas_min=10,
    skladniki=[s("burak pieczony lub gotowany", 200, "g"), s("chrzan ze słoika", 2.5, "łyżeczki"), s("sok z cytryny", 0.5, "szt."),
               s("słonecznik łuskany", 0.5, "szklanki", "namoczyć 30 min"), s("ogórek kiszony lub konserwowy", 1.5, "szt."),
               s("czarnuszka", None, "do posypania")],
    kroki=[k("Słonecznik namoczyć i odcedzić.", 30),
           k("Zblendować burak, chrzan, sok z cytryny, słonecznik i sól na gładko."),
           k("Ogórki posiekać, odcisnąć i wmieszać; posypać czarnuszką.")],
    przechowywanie="Lodówka do 3 dni; barwi plastik – pojemnik szklany. Pieczywo pakować osobno.",
    nasze_zmiany="Ogórek kiszony zamiast konserwowego; buraki piec w niedzielę razem z innymi warzywami.",
    znaczniki=["lunchbox"]))

P.append(dict(
    id="placuszki-kukurydza", nazwa="Placuszki z indykiem i kukurydzą", zrodlo=f"{ZR} #49, s. 258 (zmienione)",
    porcje_bazowe=2, czas_min=20,
    skladniki=[s("mąka pełnoziarnista lub owsiana", 0.75, "szklanki"), s("woda", 0.5, "szklanki"), s("jajko", 1, "szt."),
               s("szczypiorek", 4, "łyżki"), s("czosnek", 1, "ząbek"), s("pieczony indyk z niedzieli (zamiast szynki)", 50, "g"),
               s("kukurydza odsączona", 60, "g"), s("tarta marchew lub szpinak mrożony", 2, "łyżki"), s("olej", 1, "łyżka")],
    kroki=[k("Mąkę, wodę, jajko, sól i pieprz wymieszać trzepaczką."),
           k("Dodać szczypior, czosnek, indyka w kostce, kukurydzę i warzywa."),
           k("Smażyć małe placuszki na małym ogniu z obu stron.", 8)],
    przechowywanie="Lodówka do 3 dni; mrożenie – tak.",
    nasze_zmiany="Mąka pełnoziarnista/owsiana, pieczony indyk zamiast szynki, dodatkowe warzywa, bez chili dla Lidzi.",
    znaczniki=["lunchbox", "mrozenie", "dla_lidzi"]))

P.append(dict(
    id="jajka-marynowane", nazwa="Jajka marynowane", zrodlo=f"{ZR} #51, s. 264",
    porcje_bazowe=2, czas_min=20,
    skladniki=[s("jajka", 4, "szt."), s("sos sojowy o obniżonej zawartości soli", 4, "łyżki", grupa="Marynata"),
               s("woda", 4, "łyżki", grupa="Marynata"), s("ocet ryżowy (zamiast mirinu)", 2, "łyżki", grupa="Marynata"),
               s("cukier", 1, "łyżeczka", grupa="Marynata")],
    kroki=[k("Jajka ugotować na twardo – 10 min od zawrzenia (żółtko całkowicie ścięte).", 10),
           k("Przełożyć do wody z lodem, po kilku minutach obrać."),
           k("Marynatę wlać do woreczka strunowego, włożyć jajka, woreczek do pojemnika; marynować 12–24 h, czasem przewracając.")],
    przechowywanie="Lodówka do 3 dni. Lunchbox tylko z wkładem chłodzącym.",
    nasze_zmiany="Jajka na twardo zamiast na miękko; mirin → ocet ryżowy; 1 jajko na porcję (sól).",
    znaczniki=["lunchbox"]))

P.append(dict(
    id="kinpira-marchew", nazwa="Kinpira z marchewki", zrodlo=f"{ZR} #51, s. 266",
    porcje_bazowe=2, czas_min=15,
    skladniki=[s("marchew duża", 2, "szt."), s("sezam jasny prażony", 1, "łyżka"), s("olej", 1, "łyżka"),
               s("sos sojowy o obniżonej zawartości soli", 1, "łyżka", grupa="Sos"),
               s("ocet ryżowy (zamiast mirinu)", 1, "łyżka", grupa="Sos"), s("cukier", 0.5, "łyżeczki", grupa="Sos")],
    kroki=[k("Marchew pokroić w cienkie słupki (julienne)."),
           k("Smażyć na oleju na średnim ogniu, mieszając.", 3),
           k("Wlać sos i smażyć, aż płyn prawie odparuje – marchew ma zostać jędrna.", 2),
           k("Posypać sezamem.")],
    przechowywanie="Lodówka do 2 dni. Na zimno lub podgrzana.",
    nasze_zmiany="Mniej cukru, ocet zamiast mirinu.",
    znaczniki=["termos", "lunchbox", "dla_lidzi"]))

P.append(dict(
    id="kinpira-seler", nazwa="Kinpira z selera naciowego", zrodlo=f"{ZR} #51, s. 267",
    porcje_bazowe=2, czas_min=15,
    skladniki=[s("seler naciowy", 5, "łodyg"), s("czarnuszka", None, "do posypania"), s("olej", 1, "łyżka"),
               s("sos sojowy o obniżonej zawartości soli", 1, "łyżka", grupa="Sos"),
               s("ocet ryżowy (zamiast mirinu)", 1, "łyżka", grupa="Sos"), s("cukier brązowy", 0.5, "łyżeczki", grupa="Sos")],
    kroki=[k("Seler oczyścić z włókien i pokroić w cienkie słupki."),
           k("Smażyć na oleju.", 3),
           k("Wlać sos i smażyć jeszcze ok. 2 min; ostudzić i posypać czarnuszką.", 2)],
    przechowywanie="Lodówka do 3 dni.",
    nasze_zmiany="Mniej cukru, ocet zamiast mirinu. U Lidzi obserwować tolerancję.",
    znaczniki=["termos", "lunchbox"]))

P.append(dict(
    id="nikumiso", nazwa="Nikumiso", zrodlo=f"{ZR} #57, s. 284",
    porcje_bazowe=2, czas_min=15,
    skladniki=[s("mielona pierś z indyka lub kurczaka", 300, "g"), s("por, biała część", 0.5, "szt."),
               s("szczypior z cebulek", 2, "szt."), s("olej", 1, "łyżka"),
               s("pasta miso", 2, "łyżki", grupa="Sos"), s("cukier", 1, "łyżeczka", grupa="Sos"),
               s("ocet ryżowy (zamiast mirinu)", 1, "łyżka", grupa="Sos"), s("zimna woda", 2, "łyżki", grupa="Sos")],
    kroki=[k("Por przekroić wzdłuż na 4 i drobno posiekać; smażyć na oleju.", 4),
           k("Dodać mięso i smażyć, mieszając.", 5),
           k("Wlać wymieszany sos i smażyć, aż nadmiar płynu odparuje.", 5),
           k("Szczypior dodać przed podaniem.")],
    przechowywanie="Lodówka do 2 dni; mrożenie – tak. Szczypior dodawać na bieżąco.",
    nasze_zmiany="Mielona pierś; cukier 1 łyżeczka; miso jest słone – nie dosalać. Podawać z białą kaszą gryczaną lub ryżem.",
    temp_kontrola=T74, znaczniki=["termos", "mrozenie"]))

P.append(dict(
    id="marchewka-z-jajkiem", nazwa="Marchewka z jajkiem (ninjin shirishiri)", zrodlo=f"{ZR} #57, s. 287",
    porcje_bazowe=2, czas_min=10,
    skladniki=[s("marchew duża", 2, "szt."), s("jajka", 3, "szt."), s("sos sojowy o obniżonej zawartości soli", 2.5, "łyżeczki"),
               s("olej", 1, "łyżka")],
    kroki=[k("Marchew pokroić w cienkie słupki i smażyć na oleju na średnim ogniu.", 4),
           k("Wbić jajka, dodać sos sojowy i smażyć, mieszając, do całkowitego ścięcia jajek.", 3)],
    przechowywanie="Pojemnik z uszczelką, lodówka do 2 dni. Na zimno; lunchbox z wkładem chłodzącym.",
    znaczniki=["lunchbox", "dla_lidzi"]))

P.append(dict(
    id="yakisoba-indyk", nazwa="Yakisoba z indykiem i brokułem", zrodlo=f"{ZR} #58, s. 288 (zmienione)",
    porcje_bazowe=2, czas_min=20,
    skladniki=[s("makaron soba lub pełnoziarnisty", 120, "g", "mniej niż w oryginale"), s("mielony indyk (zamiast wieprzowiny)", 150, "g"),
               s("szalotka", 1, "szt."), s("czosnek", 2, "ząbki"), s("marchew", 1, "szt."), s("pieczarki", 150, "g"),
               s("brokuł (różyczki)", 150, "g"), s("kapusta pekińska (zamiast kiełków)", 1, "garść"),
               s("sos sojowy o obniżonej zawartości soli", 4, "łyżeczki", grupa="Sos"), s("sos Worcestershire", 2, "łyżki", grupa="Sos"),
               s("sos ostrygowy", 4, "łyżeczki", grupa="Sos"), s("ketchup", 4, "łyżeczki", grupa="Sos"),
               s("cukier", 2, "łyżeczki", grupa="Sos"), s("ocet ryżowy (zamiast mirinu i sake)", 2, "łyżki", grupa="Sos")],
    kroki=[k("Posiekać szalotkę i czosnek, marchew w słupki, pieczarki w plasterki, brokuł na małe różyczki; wymieszać sos."),
           k("Makaron ugotować według opakowania."),
           k("W woku smażyć mięso, dodać szalotkę i czosnek.", 4),
           k("Dodać marchew, pieczarki, brokuł i kapustę – warzywa mają zostać chrupiące.", 4),
           k("Dodać makaron, wlać sos, wymieszać i podgrzać.", 2)],
    przechowywanie="Lodówka do 3 dni. Najlepsza na ciepło.",
    nasze_zmiany="Indyk zamiast wieprzowiny; bez sake i kiełków mung; mniej cukru i makaronu, więcej warzyw.",
    temp_kontrola=T74, znaczniki=["termos"]))

P.append(dict(
    id="warzywa-korzeniowe-pieczone", nazwa="Pieczone warzywa korzeniowe", zrodlo=f"{ZR}, s. 305",
    porcje_bazowe=2, czas_min=45,
    skladniki=[s("seler korzeniowy", 0.5, "szt."), s("pietruszka", 1, "szt."), s("marchew średnia", 2, "szt."),
               s("buraki małe", 2, "szt."), s("cebula czerwona mała", 2, "szt."), s("olej rzepakowy", 2, "łyżki"),
               s("miód", 1, "łyżeczka"), s("rozmaryn suszony", None, "do smaku")],
    kroki=[k("Warzywa obrać i pokroić w kostkę 1,5–2 cm, cebule w ósemki."),
           k("Ułożyć na blasze, doprawić solą i rozmarynem, polać 1 łyżką oleju, wymieszać."),
           k("Piec w 200°C, co jakiś czas mieszając.", 30),
           k("Polać olejem z miodem, wymieszać i piec do miękkości.", 12)],
    przechowywanie="Lodówka do 4 dni. Na zimno lub podgrzane.",
    nasze_zmiany="Olej zamiast masła klarowanego, mniej miodu; buraki z tej blachy → pasta buraczana.",
    znaczniki=["termos", "lunchbox"]))

baza = {"schemat": 1, "wersja": 1, "przepisy": P}
cel = Path(__file__).resolve().parent.parent / "dane" / "przepisy_v1.json"
cel.write_text(json.dumps(baza, ensure_ascii=False, indent=1), encoding="utf-8")
print(f"Zapisano {cel} – {len(P)} przepisów")
