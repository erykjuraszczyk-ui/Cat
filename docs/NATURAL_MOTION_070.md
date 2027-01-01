# Cyber Kotek 0.7.0 — Natural Motion

## Motoryka łap
- Ruch ma fazy dla czterech kończyn.
- Przednie i tylne łapy pracują w diagonalnych parach.
- Każda łapa ma kąt obrotu oraz osobną wysokość uniesienia; podczas biegu amplituda wzrasta, a podczas skradania maleje.
- Zachowanie zabawy uruchamia szybszy, wyższy krok.

## Mimika i uszy
- Mrugnięcie jest krótkie (125 ms) i zaplanowane w zmiennych odstępach 2,6–5,4 s, zamiast powtarzać się w mechanicznym rytmie sinusoidy.
- Uszy wykonują niezależne, drobne ruchy, a kierunek ich pochylenia uwzględnia kierunek przemieszczania się kotka i nastrój.
- Nie jest wykorzystywany mikrofon ani nagrywanie dźwięku.

## Ogon
Częstotliwość, amplituda i opadanie ogona zależą od nastroju i zachowania: złość daje mocniejsze ruchy, zabawa i radość wyraźniejsze machanie, a senność opuszcza ogon.

## Przeciąganie po drzemce
Usługa śledzi zmianę stanu snu. Przejście ze snu do czuwania uruchamia zachowanie STRETCH na 2,65 sekundy, zanim kot wybierze kolejną autonomiczną czynność.

## Wersja
- versionCode 8
- versionName 0.7.0
- Android minSdk 26, JDK 17
