# Metronom

Prosty, minimalistyczny metronom na Androida (Sony Xperia 10 VI, arm64).

**Twórca programu: Claude** (model AI firmy Anthropic). Pomysł: Paweł (p-ozga).

## Autorstwo

**Program napisał Claude** (model AI firmy Anthropic, w Claude Code): kod, silnik rytmu, dźwięki tyknięcia,
testy, ikony i wdrożenie projektu ekranu.
**Paweł (p-ozga)** jest autorem pomysłu: przedstawił potrzebę (metronom, który pomaga trzymać liczenie
w trójkach), wybrał i dopracował wygląd (projekt „Mgła”) i wskazał, jak ma brzmieć kliknięcie.

## Co umie

- **Wahadło** wychyla się w rytm. W chwili każdego uderzenia igła jest w skrajnym położeniu (pierwsze uderzenie: lewo),
  ciężarek przesuwa się z tempem (wolno = wysoko) jak w prawdziwym metronomie.
- **Tempo** 20–300 BPM: pokrętło (przeciąganie po pierścieniu = szybki przeskok), przyciski −/+ (przytrzymanie
  powtarza krok), „STUKNIJ” (tempo ze stuknięć). W pokrętle włoska nazwa tempa (Largo, Adagio, Andante, Moderato,
  Allegro, Presto…), opis i umowny zakres.
- **Metrum**: szybkie wybory 2/4 · 3/4 · 3/3 · 4/4 · 6/8 i „···” (licznik 1–12, mianownik 2/4/8/16).
  **3/3** to trzy uderzenia bez wyróżnienia „raz” – wszystkie wyglądają (i jak zawsze brzmią) tak samo. Duża cyfra i kropki
  pokazują, które to uderzenie taktu (1–2–3…), żeby łatwiej trzymać liczenie np. w trójkach.
- **Każde uderzenie brzmi tak samo.** „Raz” jest wyróżniony tylko obrazem (kolor akcentu), da się to wyłączyć
  przełącznikiem „raz”.
- **Dwa dźwięki do wyboru** (O programie → Dźwięk): „Zegar” (krótkie, suche tyknięcie) i „Metronom” (drewniany stuk
  mechanicznego metronomu). Oba są generowane w programie – to nie są nagrania. Wybór dotyczy wszystkich uderzeń;
  zmiana w trakcie gry wchodzi od następnego uderzenia.
- **Trzy motywy kolorystyczne** (O programie → Motyw): Mgła (jasny, domyślny), Grafit, Czerń. Zmiana działa od razu.
- BPM = liczba uderzeń (tyknięć) na minutę – jedno na każdą jednostkę metrum (w 6/8 tyka każda ósemka).
- Gra przy wygaszonym ekranie i w tle (usługa pierwszoplanowa z powiadomieniem „Zatrzymaj”). Gdy program jest
  na ekranie i metronom gra, ekran sam nie gaśnie.

## Jak to działa (dokładność rytmu)

`AudioTrack` w trybie strumieniowym (float, mono, natywna częstotliwość telefonu) wypełniany jest blokami po 10 ms
przez `BeatScheduler`. Uderzenia liczone są od kotwicy (`kotwica + n · odstęp` w liczbach zmiennoprzecinkowych)
i zaokrąglane do konkretnej próbki – rytm nie zależy od wątków, `Handler`/`delay` ani od wygaszenia ekranu,
a błąd nie narasta (test: pół godziny przy 97 BPM / 44,1 kHz, każde uderzenie w wyliczonej próbce).
Wahadło pyta `AudioTrack.getTimestamp` (którą próbkę słychać teraz w głośniku), więc jest zsynchronizowane z dźwiękiem.

Zmiana tempa liczy się od ostatniego uderzenia; zmiana metrum zaczyna nowy takt od następnego uderzenia.

## Budowa

Narzędzia w `D:\Soft\Android` (JDK 17, SDK 35, Gradle 8.11.1) – te same co dla Szkła.

```powershell
D:\Soft\Metronom\scripts\buduj.ps1
```

Skrypt buduje APK debug, uruchamia testy jednostkowe i lint, a APK kopiuje do `dist\Metronom-<wersja>-arm64.apk`.
Testy zapisują też próbki obu dźwięków do odsłuchu: `app\build\probki\*.wav`.

Projekt ekranu: [docs/PROJEKT_UI_MGLA.md](docs/PROJEKT_UI_MGLA.md) (makiety w `docs/projekt_ui/`),
wymagania: [docs/WYMAGANIA_UI.md](docs/WYMAGANIA_UI.md).

Elementy, które nie są nasze: [THIRD_PARTY.md](THIRD_PARTY.md).

## Licencja

[MIT](LICENSE). Program napisał Claude (Anthropic). Licencji udziela właściciel repozytorium, Paweł (p-ozga),
bo model AI nie może być właścicielem praw autorskich. Nie zmienia to tego, kto jest twórcą kodu.
