# Cyber Kotek 0.8.0 — Touch Zones & Light Chase

## Naprawa builda 0.7.0
Workflow 53114764060 ujawnił błąd Kotlin: CyberCatView.drawHead odwoływał się do lokalnego stanu blinking, który był dostępny wyłącznie w onDraw. Stan mrugnięcia jest teraz jawnie przekazywany jako argument drawHead(canvas, time, blinking).

## Strefy dotyku
- HEAD: głaskanie, zaufanie i mruczenie.
- BODY: łaskotanie, wzrost radości i chęci zabawy.
- PAW: start gonienia świetlnego punktu.
- TAIL: krótka reakcja zaskoczenia i mocny trzepot ogona.
- Double tap również uruchamia pogoń, long press nadal otwiera panel.

## Light chase
- Punkt jest osobnym małym overlayem TYPE_APPLICATION_OVERLAY z FLAG_NOT_TOUCHABLE.
- Kotek przez 11 sekund podąża za punktem, który płynnie dryfuje między losowymi celami na ekranie.
- Po dogonieniu punkt przeskakuje w nowe miejsce, a kot wykonuje krótki skok.
- Jeżeli system nie pozwoli utworzyć nakładki punktu, kot przechodzi do bezpiecznej, krótkiej zabawy bez kropki.
- Punkt jest usuwany po zakończeniu zabawy i przy zatrzymaniu usługi.

## Prywatność i uprawnienia
Nie dodano mikrofonu, internetu, Accessibility Service ani przechwytywania ekranu. Punkt nie odbiera dotyku, więc nie blokuje aplikacji pod spodem.

## Wersja
- versionCode 9
- versionName 0.8.0
- minSdk 26, JDK 17
