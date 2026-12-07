# Metronom: projekt interfejsu „Mgła” (wersja wybrana przez Pawła)

Wersja 2026-12-07. Ten dokument zastępuje szkic ekranu w kodzie. Wymagania funkcjonalne są w `docs/WYMAGANIA_UI.md`
i nadal obowiązują. Tutaj jest wygląd, wymiary, kolory i ruch.

## 0. Źródła

- Makiety na płótnie (do oglądania w przeglądarce, strona „Mgła · 3 motywy”):
  https://claude.ai/artifact/FFDEDyx1XUXT6KJgsJX9aD
- Źródła makiet z dokładnymi wartościami: `docs/projekt_ui/`
  - `MglaJasna.dc.html`: ekran główny, motyw Mgła (domyślny)
  - `MglaGrafit.dc.html`: ekran główny, motyw Grafit
  - `MglaCzern.dc.html`: ekran główny, motyw Czerń
  - `MglaInfo.dc.html`: okno „O programie” z wyborem motywu
  Pliki to HTML z kodem CSS. Nie działają samodzielnie (potrzebują środowiska edytora), ale wszystkie liczby da się z nich odczytać.
  **1 px w makiecie = 1 dp, a rozmiar czcionki w px = sp.** Ramka makiety ma 411 × 960 dp.
  Jeśli dokument i makieta się różnią, rozstrzyga ten dokument.

## 1. Trzy motywy i przełączanie

- Motywy: **Mgła** (jasny, domyślny), **Grafit** (ciemnoszary), **Czerń** (czarny OLED).
- Układ, wymiary, czcionki i ruch są we wszystkich motywach **identyczne**. Zmieniają się tylko kolory (tokeny z pkt 2).
- **Użytkownik musi móc zmienić motyw.** Wybór jest w oknie „O programie” (przycisk „i”), w sekcji „Motyw”:
  trzy próbki. Zmiana działa od razu, bez restartu i bez przerywania gry, i jest zapamiętywana tak jak BPM i metrum
  (DataStore). Domyślnie: Mgła.
- Paski systemowe: przy Mgle ciemne ikony paska stanu i nawigacji, przy Grafit i Czerń jasne ikony. Paski przezroczyste, a treść jest pod nimi z odstępem (insets).
- Propozycja w Compose: `data class MetronomColors(...)` z tokenami z pkt 2, trzy instancje, `CompositionLocal`,
  enum `Motyw { MGLA, GRAFIT, CZERN }` w ustawieniach.

## 2. Kolory (tokeny)

Każdy motyw ma jeden kolor bazowy (akcent, odcień łupkowo-niebieski ok. 208°). Pozostałe kolory to jego monochromatyczne
rozjaśnienia i przyciemnienia. W ciemnych motywach akcent jest rozjaśniony, żeby miał kontrast na ciemnym tle.

| Token | Zastosowanie | Mgła | Grafit | Czerń |
|---|---|---|---|---|
| `tlo` | tło ekranu, środek gałki, kciuk przełącznika, wypełnienie osi wahadła | `#E9EDF0` | `#23272B` | `#000000` |
| `tekst` | liczby, BPM, igła wahadła, uderzenia 2…n | `#1F2B36` | `#E1E6EA` | `#E4E9ED` |
| `drugi` | podpisy, opis tempa, nieaktywne metra, „metronom” | `#56677A` | `#9AA6B2` | `#8D9BA8` |
| `linia` | obrysy przycisków, łuk, tor pokrętła, nieaktywne kropki, przełącznik wył. | `#C9D3DB` | `#3A424A` | `#26303A` |
| `kreska` | podziałka łuku co 7°, podstawka wahadła | `#9FAEBB` | `#5D6975` | `#4A5866` |
| `akcent` | „raz”, ciężarek, kreski ±28°, błysk, aktywny łuk pokrętła, nazwa tempa, Start/Stop, „STUKNIJ”, przełącznik wł. | `#3D5A73` | `#8CB0CF` | `#7FA3C2` |

Kontrast tekstu (WCAG AA) sprawdzony: `drugi` na `tlo` ma co najmniej 4,9:1, a `akcent` na `tlo` co najmniej 6:1 we wszystkich motywach.

## 3. Typografia

Tylko czcionka systemowa telefonu (Roboto, `FontFamily.Default`). Nic nie trafia do listy „nie nasze” poza zapisem
„czcionka systemowa”. Grubości: Thin (100), Light (300), Normal (400), Medium (500).

| Element | Rozmiar | Grubość | Kolor | Uwagi |
|---|---|---|---|---|
| „metronom” w nagłówku | 12 sp | Normal | `drugi` | odstęp liter 0,32 em, małe litery |
| „i” | 18 sp | Light | `drugi` | |
| duża cyfra uderzenia | 124 sp | Thin; „raz” Light | `tekst`; „raz” `akcent` | `lineHeight` 1,0 |
| „Z 3” | 12 sp | Normal | `drugi` | odstęp 0,14 em, wersaliki |
| BPM (liczba) | 76 sp | Thin | `tekst` | |
| „BPM” | 11 sp | Normal | `drugi` | odstęp 0,12 em |
| nazwa tempa | 18 sp | Medium | `akcent` | 6 dp nad nią |
| opis + zakres | 11 sp | Normal | `drugi` | 2 linie: opis, potem zakres „76–107” |
| metrum: wybrane | 17 sp | Medium | `tekst` | pod spodem kropka 4 dp `akcent` |
| metrum: pozostałe | 17 sp | Light | `drugi` | |
| „STUKNIJ” | 12 sp | Medium | `akcent` | odstęp 0,18 em |
| „raz” przy przełączniku | 13 sp | Normal | `drugi` | |

## 4. Ekran główny: układ od góry do dołu

Kolumna, marginesy boczne **28 dp**, odstęp między blokami **14 dp**. Górny margines = inset paska stanu + ok. 20 dp
(w makiecie razem 44 dp). Dolny margines = inset nawigacji + ok. 4 dp (w makiecie razem 28 dp).

### 4.1 Nagłówek (48 dp)
- Po lewej „metronom”. Po prawej przycisk „i”: koło 48 dp, obrys 1 dp `linia`. Otwiera „O programie” (pkt 6).

### 4.2 Wahadło (pole elastyczne, `weight(1f)`, min. 275 dp)
Rysowane w Canvas. Wymiary odnoszą się do pola 355 × 275 dp. Jeśli pole ma inną wysokość, cały rysunek skaluje się
proporcjonalnie, a oś zostaje na dole pośrodku.

Jak w prawdziwym metronomie: **oś na dole, igła wychyla się u góry na boki.**
- **Oś:** środek pola w poziomie, 10 dp nad dolną krawędzią pola. Kółko 8 dp, obrys 1 dp `tekst`, wypełnienie `tlo`.
- **Podstawka:** kreska 40 dp × 1 dp, kolor `kreska`, wyśrodkowana, 2 dp nad dolną krawędzią pola.
- **Igła:** długość 230 dp od osi, grubość 1,2 dp, kolor `tekst`, końce proste.
- **Ciężarek:** koło 18 dp, `akcent`, na igle. Odległość środka od osi = `L · p(bpm)`, gdzie
  `p(bpm) = 0,86 − 0,56 · (bpm − 20) / 280` (20 BPM → 86%, 300 BPM → 30%, czyli wolniej = wyżej). Przy 96 BPM to 70,8%.
  Zmiana BPM przesuwa ciężarek płynnie (animacja 150 ms).
- **Łuk:** promień 252 dp od osi, od −28° do +28° (0° = pion), linia 1 dp `linia`.
- **Podziałka:** co 7° od −21° do +21° (7 kresek). Kreski promieniowe od 246 do 258 dp, 1 dp, kolor `kreska`.
- **Kreski skrajne:** przy ±28°, promieniowe od 240 do 264 dp, 1,5 dp, `akcent`. Oznaczają miejsce, w którym pada uderzenie.
- **Błysk uderzenia:** obręcz o średnicy 30 dp, linia 1 dp `akcent`, wyśrodkowana na końcu igły w skrajnym położeniu
  (promień 230 dp, ±28°), **po tej stronie, po której igła jest w chwili uderzenia.** Krycie 1 → 0 w 140 ms (zanik wykładniczy / ease-out).
- Ruch igły: patrz pkt 5.

### 4.3 Licznik miary (120 dp)
Wiersz wyśrodkowany: duża cyfra | pionowa kreska | kropki z podpisem. Odstępy 22 dp.
- **Duża cyfra:** numer bieżącego uderzenia (1…n). „Raz” w kolorze `akcent` (Light), pozostałe w kolorze `tekst` (Thin).
  Pole cyfry ma 84 dp szerokości. Dla liczb dwucyfrowych (10–12) pole rośnie, a rozmiar spada do 104 sp.
  Cyfra zmienia się **dokładnie w chwili uderzenia**, bez przenikania.
- **Kreska:** 1 × 64 dp, `linia`.
- **Kropki:** rząd n kropek. Do 7 uderzeń: średnica 14 dp, odstęp 12 dp. Od 8 do 12 uderzeń: 10 dp i odstęp 8 dp
  (12 kropek = 208 dp, mieści się). Nieaktywna kropka ma kolor `linia`, bieżąca `tekst`, a bieżąca „raz” `akcent`.
- **Podpis pod kropkami:** „Z n” (np. „Z 3”), 10 dp pod kropkami.
- Po wyłączeniu przełącznika „raz” cyfra 1 i kropka 1 wyglądają jak pozostałe (`tekst`, Thin).

### 4.4 Pokrętło tempa (230 dp)
Wiersz: [−] pokrętło [+], odstępy 10 dp. Przyciski − i + są wyrównane do dolnej krawędzi pokrętła.
- **− / +:** koła 48 dp, obrys 1 dp `linia`, znak 24 sp Light `tekst`. Krok 1 BPM. Przytrzymanie powtarza krok:
  start po 0,4 s, potem co 60 ms.
- **Pokrętło:** średnica 230 dp, promień toru 108 dp.
  - Tor: łuk 300°, od −150° do +150° (0° = góra, zgodnie z ruchem wskazówek zegara), 1,5 dp `linia`, końce zaokrąglone.
  - Część aktywna: od −150° do kąta wartości, 2,5 dp `akcent`, końce zaokrąglone.
    `kąt = −150° + 300° · (bpm − 20) / 280`.
  - Gałka: koło 16 dp `akcent` ze środkiem 6 dp `tlo`, na końcu części aktywnej.
  - Sterowanie: przeciąganie palcem po pierścieniu (kąt dotyku → BPM, zaokrąglenie do 1) daje **szybki przeskok o dużo**.
    Gałka idzie za palcem bez opóźnienia. Delikatna wibracja przy każdej zmianie o 10 BPM (opcjonalnie).
  - Środek pokrętła (bez reakcji na dotyk): BPM 76 sp, obok „BPM”, pod spodem nazwa tempa, a niżej opis i zakres.
- **Nazwa tempa** zmienia się w chwili zmiany BPM. Nowy tekst pojawia się od razu w pełnej jasności, a stary znika w 120 ms. Informacja nigdy się nie spóźnia.

### 4.5 Metrum (48 dp)
- Szybkie wybory: **2/4 · 3/4 · 3/3 · 4/4 · 6/8 · „···”**, przyciski min. 52 × 48 dp, wyśrodkowane, odstęp 2 dp
  (sześć przycisków musi się zmieścić na wąskim ekranie).
- **„3/3”** (decyzja Pawła, 2026-12-07): trzy uderzenia **bez wyróżnienia „raz”**. Cyfra i kropka 1 wyglądają jak
  pozostałe, a przełącznik „raz” jest w tym metrum wyłączony i przygaszony (krycie 40%). Dźwięk jak zawsze ten sam.
- Wybrane metrum: Medium `tekst` i kropka 4 dp `akcent` 4 dp pod spodem. Pozostałe: Light `drugi`.
- „···” otwiera arkusz od dołu z dwoma kółkami wyboru: **licznik 1–12** i **mianownik 2/4/8/16**.
  Bieżąca pozycja 28 sp `tekst`, sąsiednie 15 sp `drugi`. Wybór działa od razu, bez przycisku „Gotowe”.
  Arkusz ma tło `tlo`, górną krawędź 1 dp `linia` i zaokrąglenie 24 dp.
- Gdy ustawione metrum jest spoza szybkich wyborów (np. 5/4), w miejscu „···” pokazujemy je jako wybrane (np. „5/4”). Dotknięcie otwiera arkusz.
- Zmiana w trakcie gry: nowy takt od następnego uderzenia (zgodnie z wymaganiami), a kropki zmieniają się razem z dźwiękiem.

### 4.6 Dolny pasek (72 dp)
Trzy strefy: lewa 96 dp, środek, prawa 96 dp.
- **Lewo, „STUKNIJ”:** przycisk tekstowy 96 × 48 dp. Kilka stuknięć w rytmie ustawia średnie tempo, a po przerwie > 2 s liczy od nowa.
  Przy każdym stuknięciu napis błyska (`akcent`, krycie 1 → 0,5 → 1 w 140 ms).
- **Środek, Start / Stop:** koło 72 dp, obrys 1,5 dp `akcent`.
  - Stoi: trójkąt „odtwórz” 18 dp `akcent`, przesunięty optycznie 2 dp w prawo.
  - Gra: kwadrat 16 dp, zaokrąglenie 2 dp, `akcent`.
  - Zmiana ikony: przenikanie 120 ms.
- **Prawo, przełącznik „raz”:** podpis „raz” i tor 32 × 18 dp. Wł.: tor `akcent`, kciuk 14 dp `tlo` po prawej.
  Wył.: tor `linia`, kciuk po lewej. Animacja 150 ms. Cały obszar 96 × 48 dp jest dotykowy.

## 5. Ruch

- **Wahadło:** kąt `θ(t) = 28° · cos(π · faza)`, gdzie faza to położenie między uderzeniami liczone z próbki słyszanej
  w głośniku (`AudioTrack.getTimestamp`). W chwili każdego uderzenia igła jest w skrajnym położeniu, na przemian w lewo i w prawo.
  Pierwsze uderzenie: lewo.
- **Start:** igła przechodzi z pionu do skrajnego położenia w ok. 60 ms (pierwsze uderzenie pada w skrajnym położeniu).
- **Stop:** igła wraca do pionu z zanikiem ok. 120 ms (ease-out), bez kołysania.
- **Błysk:** 140 ms, zanik wykładniczy, przy końcu igły po właściwej stronie.
- **Cyfra i kropki:** zmiana skokowa w chwili uderzenia.
- **Ciężarek:** przesuwa się 150 ms po zmianie BPM.
- **Zmiana motywu:** przenikanie kolorów 200 ms (`animateColorAsState`).

## 6. Okno „O programie” (makieta `MglaInfo.dc.html`)

Pełnoekranowe okno (arkusz na całą wysokość), tło `tlo`, te same marginesy co ekran główny, odstęp między sekcjami 22 dp,
między sekcjami kreska 1 dp `linia`.
- Nagłówek: „O programie” 28 sp Light i przycisk zamknięcia: koło 48 dp z obrysem `linia` i krzyżykiem 14 dp, linia 1,2 dp `tekst`.
- Nagłówki sekcji: 11 sp Medium, odstęp 0,24 em, wersaliki, `drugi`.
- **MOTYW:** siatka 3 kolumn, odstęp 12 dp, każda próbka to przycisk 104 dp wysokości:
  koło 52 dp w kolorze `tlo` danego motywu, ze środkową kropką 14 dp w kolorze `akcent` tego motywu, a pod spodem nazwa 14 sp.
  Wybrany motyw: obręcz 2 dp w kolorze `akcent` **bieżącego** motywu w odległości 4 dp od koła i nazwa Medium `tekst`.
  Pozostałe: nazwa Normal `drugi`. Próbka Mgły ma dodatkowo obrys 1 dp `linia`, żeby była widoczna na jasnym tle.
- **DŹWIĘK:** dwa akapity 14 sp, interlinia 1,5:
  1. „Każde uderzenie brzmi tak samo. „Raz” jest wyróżniony tylko na ekranie i możesz to wyłączyć przełącznikiem „raz”.”
  2. „Dźwięk tyknięcia, wahadło i ikony są zrobione w tym programie.”
- **NIE NASZE:** lista. Każda pozycja to nazwa 14 sp `tekst` i pod nią 12 sp `drugi`:
  - Kotlin, biblioteka standardowa, kotlinx.coroutines · JetBrains · Apache 2.0
  - AndroidX Core, Activity, Lifecycle · Google / AOSP · Apache 2.0
  - Jetpack Compose, Material 3 · Google / AOSP · Apache 2.0
  - Czcionka Roboto · systemowa czcionka telefonu, nie jest dołączona do programu
  - Włoskie nazwy tempa · tradycyjne określenia, zakresy BPM umowne
- Na dole wyśrodkowane: „wersja {versionName} ({versionCode})”, 12 sp `drugi`.

## 7. Stany ekranu (pkt 5 wymagań)

1. **Stoi:** igła w pionie, ciężarek na swoim miejscu, brak błysku. Duża cyfra pokazuje „1” w kolorze `linia` (przygaszona),
   wszystkie kropki są nieaktywne (`linia`), podpis „Z n” bez zmian. Start/Stop pokazuje trójkąt.
2. **Gra, „raz”:** cyfra 1 i kropka 1 w kolorze `akcent`, błysk przy końcu igły.
3. **Gra, inne uderzenie:** cyfra i kropka w kolorze `tekst`.
4. **„Raz” wyłączony:** wszystkie uderzenia w kolorze `tekst`.
5. **Skrajne wartości:** 20 BPM (Larghissimo, ciężarek na 86%), 300 BPM (Prestissimo, ciężarek na 30%, igła bardzo szybka,
   błysk dalej 140 ms; jeśli okres < 280 ms, skróć błysk do połowy okresu). 12/8: kropki 10 dp, cyfra 104 sp.
6. **„O programie”:** pkt 6.
7. **Powiadomienie:** ciche, stałe. Tytuł „96 BPM · 3/4”, tekst „Andante”, akcja „Zatrzymaj”, dotknięcie otwiera program.
   Wygląd zależy od systemu (jasna i ciemna zasłona), więc kolorów nie ustawiamy, poza mała ikoną.
8. **Ikona programu:** pkt 8.

## 8. Ikony (własne, wektorowe)

- **Mała ikona powiadomienia** (24 dp, jednokolorowa, biała na przezroczystym tle, `ic_stat_metronom`):
  - łuk: `M4.5 8.5 A16 16 0 0 1 19.5 8.5`, linia 1,5, zaokrąglone końce;
  - igła: od (12, 21.5) do (15.8, 6.5), linia 1,5, zaokrąglone końce (wychylona w prawo);
  - ciężarek: koło r = 2,2 w (14.6, 11.2), wypełnione;
  - podstawka: `M9 22 H15`, linia 1,5.
- **Ikona programu (adaptacyjna, 108 dp):** tło w kolorze `tlo` motywu Mgła (`#E9EDF0`). Pierwszy plan: ten sam rysunek
  przeskalowany do bezpiecznego pola 66 dp. Igła i łuk w kolorze `#1F2B36`, ciężarek `#3D5A73`. Kreski skrajne ±28° na łuku też `#3D5A73`.
- **Ikona jednokolorowa** (ikony tematyczne Androida 13+): sam rysunek pierwszego planu, jeden kolor.

## 9. Otwarte pytania do Pawła (bez zmian, z `WYMAGANIA_UI.md`, pkt 8)

- Tylko pion czy też poziom.
- Głośność w programie czy systemowa.
- Znaczenie BPM w metrach ósemkowych.
(Pytanie o motyw jest rozstrzygnięte: trzy motywy do wyboru, domyślnie Mgła.)
