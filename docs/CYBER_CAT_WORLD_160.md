# Cyber Kotek 1.6.0 — Cyber Cat World

## Mini-świat
Natywna scena Canvas renderuje mały pokój z neonowym oknem i czterema obiektami:
- Legowisko — przełącza sen/czuwanie.
- Miseczka — uruchamia karmienie.
- Zabawka — uruchamia zabawę, jeśli kotek nie śpi, ma przynajmniej 20 energii i głód poniżej 88.
- Mata — zapewnia spokojny odpoczynek i regeneruje 16 punktów energii; nie wybudza śpiącego kota.

## Animacja i interakcja
- Dotknięcie obiektu wyznacza cel ruchu kota w scenie.
- Ruch podąża płynnie do celu, a obiekty otrzymują neonowe podświetlenie po wyborze.
- Scena nie przechwytuje dotyku poza własnym obszarem panelu.
- Projekt wykorzystuje Canvas i natywne widoki; brak dodatkowych bibliotek i grafik.

## Pamięć świata
CatWorldMemory zapisuje osobne liczniki wizyt w czterech punktach. Najczęściej odwiedzany obiekt jest wyróżniany i wyświetlany pod sceną. Dane są lokalne i nie są łączone z pamięcią pozycji overlay.

## Wersja
- versionCode 17
- versionName 1.6.0
