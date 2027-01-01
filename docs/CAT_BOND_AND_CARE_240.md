# Cyber Kotek 2.4.0 — Więź i opieka

Wydanie 2.4.0 formalizuje więź z kotkiem w poziomy, dodaje narracyjny
dziennik dnia, delikatne przypomnienia o przerwie w panelu oraz pierwsze
testy jednostkowe i ich uruchomienie w CI. Bez nowych uprawnień, bez
internetu i bez zależności zewnętrznych w aplikacji (jedyna nowa zależność
to JUnit wyłącznie do testów lokalnych).

## Poziom więzi

- Pięć poziomów: 1 Poznajemy się (0 pkt), 2 Znajomi (40), 3 Przyjaciele
  (120), 4 Bliska więź (260), 5 Najlepsi towarzysze (480).
- Punkty za pozytywne interakcje: zabawa/pogoń/chowanego 4, głaskanie,
  powitanie, pochwała i spokojna chwila 3, karmienie i delikatne gesty 2,
  ogon/węszenie/odpoczynek 1. Sen i nieznane akcje: 0.
- Limit 36 pkt dziennie — więź rośnie powoli i nie da się jej „wyfarmić”
  klikaniem w jeden wieczór.
- Migracja: istniejący kotek dostaje punkty startowe z dotychczasowej
  historii (2 pkt za interakcję + zaufanie, maks. 300), więc aktualizacja
  nie zeruje relacji.
- Odblokowania: cieplejsze powitania (2), szturchnięcie głową i osobiste
  dialogi w panelu (3), powitalny tryl głosowy przy zawołaniu i pochwale
  (4), wyjątkowe dialogi i częstsze gesty zaufania (5). Mikrozachowania
  uwzględniają poziom więzi (powolne mruganie, szturchnięcie, radosny błysk).
- Panel pokazuje poziom, punkty, postęp procentowy do kolejnego poziomu
  i to, co odblokuje.

## Dziennik kotka

- Krótkie narracyjne wpisy generowane lokalnie z wydarzeń: pierwsza wspólna
  chwila dnia, awans poziomu więzi, zabawa, posiłek, spokojna chwila,
  zawołanie po imieniu, rytuał pory dnia, samodzielna wyprawa do lokacji
  oraz przerwa od ekranu.
- Zwykłe zdarzenia zapisują się najwyżej raz dziennie, identyczna wyprawa
  lub rytuał też raz dziennie — dziennik ma być opowieścią, nie logiem.
- Limit 30 wpisów, panel pokazuje 6 najnowszych z czasem. Dziennik można
  wyczyścić osobno, bez kasowania więzi ani profilu. Wpisy zawierają tylko
  imię kotka i nazwę lokacji/rytuału — żadnych danych osobowych.

## Przypomnienia opiekuńcze

- Po 45 minutach ciągłej sesji panelu kotek delikatnie proponuje przerwę
  dla oczu; po 90 minutach dłuższą. Przypomnienie najwyżej raz na 45 minut.
- Działa wyłącznie w panelu aplikacji i mierzy tylko czas otwartego panelu —
  nie obserwuje innych aplikacji, nie wysyła powiadomień systemowych.
- Przycisk „Robię przerwę” resetuje licznik sesji i dopisuje wpis do
  dziennika.

## Testy i CI

- Pierwsze testy jednostkowe w `app/src/test/`: logika więzi
  (`CatBondLogicTest`), dziennik i przypomnienia
  (`CatDiaryAndCareLogicTest`) oraz istniejące moduły `CatDailyRhythm`
  i `CatMotionProfile`. Czysta logika 2.4.0 jest wydzielona do
  `CatBondAndCare.kt` bez zależności od Androida; persystencja siedzi
  w `CatBondMemory.kt`.
- CI uruchamia teraz także `testDebugUnitTest` (blokująco) oraz `lintDebug`
  jako krok nieblokujący (`continue-on-error`) — istniejący kod nigdy nie
  przechodził lintu, więc raport ma najpierw pokazać skalę uwag, zanim
  stanie się bramką. Raporty lintu są wgrywane jako artefakt workflow.

## Prywatność

Wszystkie dane 2.4.0 (punkty więzi, dziennik, licznik sesji panelu) leżą
lokalnie w SharedPreferences `cyber_cat_bond`. Brak nowych uprawnień,
brak sieci, brak mikrofonu — jak w poprzednich wydaniach.
