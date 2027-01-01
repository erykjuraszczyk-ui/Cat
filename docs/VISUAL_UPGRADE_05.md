# Cyber Kotek 0.5 — poprawa wyglądu nakładki

## Informacja zwrotna ze zrzutu ekranu
Na urządzeniu nakładka 0.4 była widoczna, ale bez atlasu graficznego używała uproszczonego rysunku wektorowego. Efekt różnił się od referencyjnego, pełnego cyber-kotka i sprawiał wrażenie małej, cienkiej ikonki.

## Zmiany
- Pełny atlas 4×4: 16 stanów emocjonalnych, pełna sylwetka kotka.
- Renderer preferuje pełną grafikę sprite-sheet, a rig wektorowy zostaje fallbackiem.
- Rozmiar okna nakładki wzrósł ze 156 dp do 190 dp.
- Granice spacerowania są liczone z nowym rozmiarem, aby kotek nie wychodził poza ekran.
- Wersja aplikacji 0.5.0.

## Asset
app/src/main/assets/cyber_cat_emotions.webp
512×512 px, 4×4 komórki, przezroczyste tło, kolejność zgodna z CatMood.

## Zakres weryfikacji
Build APK jest wykonywany przez GitHub Actions. Dopiero instalacja i test na fizycznym REDMAGIC 7 potwierdzi rzeczywisty rozmiar, czytelność, zachowanie przy paskach systemowych i płynność animacji.
