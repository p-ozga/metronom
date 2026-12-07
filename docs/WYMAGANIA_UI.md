# Metronom – wymagania dla projektu interfejsu (dla Claude Design)

Wersja 2026-12-07. Silnik dźwięku jest już napisany i przetestowany, więc w tym opisie są zasady
działania, które interfejs musi pokazać. Projekt ekranu jest otwarty: obecny ekran w kodzie to tylko szkic
i zostanie zastąpiony projektem.

## 1. Dla kogo i na co

- Telefon: Sony Xperia 10 VI, ekran 6,1", 1080 × 2520 px (21:9, bardzo wysoki i wąski), Android 14/15,
  nawigacja gestami, pełny ekran (treść pod paskami systemu, z marginesami na nie).
- Użytkownik: Paweł, ćwiczy grę. Głowa „ciągnie” go do liczenia na 4/4, więc metronom ma mu pomagać
  **trzymać liczenie w wybranym metrum**, np. w trójkach: 1–2–3, 1–2–3.
- Charakter: **minimalistyczny i estetyczny**. Jeden ekran, bez menu i bez zakładek. Ma być czytelny z odległości
  ok. 1 m, gdy telefon stoi na pulpicie albo leży na instrumencie.
- Tylko pion (bez obracania ekranu). To decyzja do potwierdzenia, patrz pkt 8.

## 2. Zasady, których projekt nie może złamać

1. **Każde uderzenie brzmi identycznie**: „raz”, środek i ostatnie uderzenie taktu mają ten sam dźwięk.
   Akcent wolno pokazać **tylko obrazem**, nigdy dźwiękiem. Nie projektujemy żadnych ustawień w rodzaju
   „dźwięk akcentu”, „inny dźwięk na raz” ani wyboru brzmień.
2. Wyróżnienie „raz” na ekranie da się **wyłączyć** (przełącznik). Wtedy wszystkie uderzenia wyglądają tak samo.
3. Wahadło jest zsynchronizowane z dźwiękiem: **w chwili każdego uderzenia jest w skrajnym położeniu**,
   na przemian w prawo i w lewo. Między uderzeniami przechodzi przez pion jak prawdziwe wahadło (ruch kosinusowy).
   Projekt może zmienić wygląd wahadła, ale nie tę zasadę.
4. Wszystko, co jest w programie, ma być nasze albo wyraźnie opisane jako cudze. Dotyczy to grafik, ikon,
   czcionek i dźwięków. Nie kopiujemy cudzych zasobów ani wyglądu konkretnych istniejących aplikacji.
   Czcionka dołączona do programu musi mieć wolną licencję (np. SIL OFL) i trafia na listę „nie nasze”.
   Prościej jest użyć czcionek systemowych telefonu.
5. Dźwięk tyknięcia jest własny, generowany w programie. Projekt nie dostarcza dźwięków.

## 3. Funkcje (co musi być na ekranie)

### 3.1 Tempo (BPM)
- Zakres **20–300 BPM**, krok 1. Ustawienie ma być szybkie i dokładne. W szkicu są na to trzy sposoby:
  - przyciski − / + (przytrzymanie powtarza krok: start po ok. 0,4 s, potem co ok. 60 ms),
  - suwak 20–300,
  - „stuknij tempo”: kilka stuknięć w rytmie daje średnie tempo, a po przerwie > 2 s liczy od nowa.
  Projekt może zmienić formę (np. przeciąganie po liczbie albo pokrętło), ale musi zostać i szybka zmiana
  o 1 BPM, i szybki przeskok o dużo.
- Liczba BPM jest duża, to główna informacja obok wahadła.
- **BPM = liczba uderzeń (tyknięć) na minutę**, jedno tyknięcie na każdą jednostkę metrum
  (w 6/8 tyka każda ósemka). Dobrze, żeby ekran tego nie zaciemniał.
- Zmiana tempa w trakcie gry działa „od ostatniego uderzenia”, bez zatrzymywania.

### 3.2 Nazwa tempa
Nad wahadłem (albo w innym miejscu wybranym przez projekt) pokazujemy włoską nazwę dla bieżącego BPM,
do tego krótki polski opis i umowny zakres. Zakresy przylegają do siebie, więc każde BPM ma dokładnie jedną nazwę:

| BPM | Nazwa | Opis |
|---|---|---|
| 20–24 | Larghissimo | najwolniej, jak się da |
| 25–39 | Grave | poważnie, bardzo wolno |
| 40–59 | Largo | szeroko, wolno |
| 60–65 | Larghetto | dość szeroko |
| 66–75 | Adagio | spokojnie, swobodnie |
| 76–107 | Andante | w tempie spokojnego kroku |
| 108–119 | Moderato | umiarkowanie |
| 120–155 | Allegro | szybko, wesoło |
| 156–175 | Vivace | żywo |
| 176–199 | Presto | bardzo szybko |
| 200–300 | Prestissimo | najszybciej |

Przy przesuwaniu suwaka nazwa zmienia się od razu. Projekt może zaproponować łagodne przejście,
ale bez opóźniania informacji.

### 3.3 Metrum
- Ustawiane **osobno** od tempa.
- Licznik (uderzenia w takcie): **1–12**. Mianownik: **2, 4, 8, 16**. Mianownik służy tylko do zapisu,
  bo tyka każda jednostka.
- Paweł najczęściej używa trójek (3/4). Jeśli projekt uzna to za pomocne, mogą być szybkie wybory, np. 2/4, 3/4, 4/4, 6/8,
  ale bez zaśmiecania ekranu.
- Zmiana metrum w trakcie gry: **nowy takt zaczyna się od następnego uderzenia**, a rytm się nie przesuwa.
- „3/3”: znaczenie nie jest jeszcze ustalone, patrz pkt 8.

### 3.4 Licznik miary (najważniejsza pomoc w liczeniu)
- Wyraźnie widać, **które to uderzenie taktu**: duża cyfra 1, 2, 3… oraz rząd znaczników
  (kropek) z całym taktem, w którym świeci bieżące uderzenie.
- „Raz” wyróżniony tylko wizualnie (kolor, wielkość). Wyróżnienie jest wyłączane przełącznikiem.
- Każde uderzenie daje krótki błysk: pełna jasność w chwili uderzenia, potem wygasa przez ok. 0,14 s
  (zanik wykładniczy). Projekt może zmienić czas i formę błysku.
- Po zmianie metrum w trakcie gry kropki zmieniają się na następnym uderzeniu, razem z dźwiękiem.
- Gdy metronom stoi, licznik jest przygaszony albo w stanie spoczynku, a kropki pokazują ustawiony takt.

### 3.5 Wahadło
- Wychylenie stałe, w szkicu ±28°.
- W szkicu ciężarek przesuwa się po pręcie z tempem, jak w prawdziwym metronomie: im wolniej, tym wyżej
  (20 BPM ok. 86% długości pręta, 300 BPM ok. 30%). To propozycja do przyjęcia albo odrzucenia.
- Na start wahadło w ok. 60 ms dochodzi z pionu do skrajnego położenia, bo pierwsze uderzenie wypada w skrajnym położeniu.
- Po zatrzymaniu spokojnie wraca do pionu (zanik ok. 0,12 s, do decyzji projektu).
- Rysowane kodem (Compose Canvas): projekt powinien dać proporcje, grubości linii (dp), kolory i ruch,
  a nie obraz bitmapowy.

### 3.6 Start / stop
- Jeden duży przycisk. Stan „gra” musi być widoczny na pierwszy rzut oka.
- Gdy metronom gra, a program jest na ekranie, ekran sam nie gaśnie. Wygaszony przyciskiem zasilania nie przerywa gry.
- Przy pierwszym starcie na Androidzie 13+ system pyta o zgodę na powiadomienia (jednorazowo).
  Bez zgody metronom i tak gra, tylko nie widać powiadomienia.

### 3.7 Gra w tle i powiadomienie
- Metronom gra przy wygaszonym ekranie i po przejściu do innej aplikacji.
- Powiadomienie (ciche, stałe): tytuł np. „80 BPM · 3/4”, tekst: nazwa tempa, przycisk **„Zatrzymaj”**,
  a dotknięcie otwiera program. Potrzebna jest ikona powiadomienia: jednokolorowa, prosta, własna (24 dp).

### 3.8 O programie
- Małe, dyskretne wejście (w szkicu „i” w rogu) otwiera okno z:
  - informacją, że każde uderzenie brzmi tak samo, a „raz” jest wyróżniony tylko obrazem;
  - informacją, że dźwięk, wahadło i ikony są własne;
  - **listą elementów, które nie są nasze** (obowiązkowo, wyraźnie):
    Kotlin, biblioteka standardowa i kotlinx.coroutines (JetBrains, Apache 2.0); AndroidX Core/Activity/Lifecycle
    i Jetpack Compose z Material 3 (Google / AOSP, Apache 2.0); czcionki (systemowe albo dołączona, z nazwą i licencją);
    włoskie nazwy tempa jako tradycyjne określenia z umownymi zakresami.
  - numer wersji.

### 3.9 Ikona programu
Własna, adaptacyjna (tło + pierwszy plan 108 dp) oraz wersja jednokolorowa dla ikon tematycznych Androida.

## 4. Czego NIE ma (świadomie)
- Żadnych innych dźwięków, akcentów dźwiękowych, wyboru brzmień ani podziałów (ósemki, triole).
- Żadnych kont, reklam, sieci, statystyk.
- Brak głośności w programie: działa systemowa głośność multimediów. Do decyzji, patrz pkt 8.

## 5. Stany ekranu do zaprojektowania
1. Stoi (ustawienia widoczne, wahadło w pionie).
2. Gra, chwila uderzenia „raz” (z wyróżnieniem).
3. Gra, chwila innego uderzenia (np. „2” z 3).
4. Gra, wyróżnienie „raz” wyłączone.
5. Skrajne ustawienia: 20 BPM (Larghissimo) i 300 BPM (Prestissimo); metrum 12/8 (12 kropek musi się zmieścić).
6. Okno „O programie”.
7. Powiadomienie (w zasłonie systemu, jasnej i ciemnej).
8. Ikona programu.

## 6. Czego oczekujemy od projektu
- Makiety stanów z pkt 5 w rozmiarze telefonu: 411 × 960 dp (1080 × 2520 px przy ok. 2,625 px/dp).
- Paleta kolorów (hex), typografia (krój, rozmiary w sp, grubości), odstępy i rozmiary w dp.
- Opis ruchu: wahadło, błysk uderzenia, przejścia przy start/stop i przy zmianie nazwy tempa, z czasami w ms.
- Elementy dotykowe min. 48 × 48 dp, kontrast tekstu co najmniej WCAG AA.
- Wszystko do odtworzenia w Jetpack Compose (kształty, gradienty, Canvas). Bez cudzych grafik i ikon.

## 7. Co jest już zrobione (nie do projektowania, tylko informacyjnie)
- Silnik: `AudioTrack` w strumieniu, tyknięcia wpisywane co do próbki, bez narastania błędu
  (test: pół godziny gry, każde uderzenie w wyliczonej próbce).
- Wahadło czyta, którą próbkę słychać teraz w głośniku (`AudioTrack.getTimestamp`), więc obraz zgadza się z dźwiękiem.
- Usługa pierwszoplanowa z powiadomieniem i blokadą uśpienia procesora.
- Ustawienia (BPM, metrum, wyróżnienie „raz”) są zapamiętywane między uruchomieniami. Domyślnie 80 BPM, 3/4.

## 8. Otwarte pytania do Pawła (przed projektem)
1. *(Rozstrzygnięte 2026-12-07: „3/3” = trzy uderzenia bez wyróżnienia „raz”, osobny przycisk w szybkich wyborach.)*
   **Co znaczy „3/3”?** Czy to 3/2 (trzy półnuty), trzy uderzenia bez żadnego wyróżnienia „raz”,
   czy coś innego? Na razie metrum ustawia się dowolnie (1–12 / 2–16), a wyróżnienie „raz” można wyłączyć,
   więc każda z tych możliwości już działa. Pytanie brzmi, czy „3/3” ma mieć osobny przycisk albo nazwę.
2. Motyw: tylko ciemny (jak w szkicu), tylko jasny czy według ustawień telefonu?
3. Tylko pion, czy też poziom (np. telefon leżący na pulpicie nut)?
4. Czy potrzebna jest głośność tyknięcia w programie, czy wystarczy głośność systemowa?
5. Czy tempo w metrach ósemkowych (6/8) ma dalej znaczyć „ósemki na minutę”, czy np. „ćwierćnuty z kropką na minutę”?
   Ta druga możliwość zmienia sposób liczenia uderzeń.
