# Cyber Kotek 2.2.0 — Kocia inteligencja behawioralna

## Reakcje kontekstowe
CatInteractionContextMemory zapamiętuje ostatni typ interakcji, liczbę jego powtórzeń w krótkim oknie oraz wielkość bieżącej serii kontaktu. Dane są lokalne. Powtarzane głaskanie może wywołać delikatne szturchnięcie głową; powtarzana zabawa wzmacnia gesty łap i radosne akcenty; powtarzane gesty eksploracyjne sprzyjają przechyleniu głowy i ruchowi nosa. To krótkotrwałe reakcje, nie dodatkowe punkty ani wymuszanie kolejnych interakcji.

## Rytuały dobowe
- Poranek: krótkie przeciąganie i ciekawość.
- Dzień: eksploracja, obserwacja albo krótka zabawa, dobrane do temperamentu i aktualnych potrzeb.
- Wieczór: pielęgnacja lub mruczenie, zależnie od ulubionej aktywności.
- Noc: wyciszenie w pozycji odpoczynku.

Każdy rytuał może wystąpić najwyżej raz na daną fazę dnia i lokalną datę. Rytuały nie zmieniają głodu, energii, radości ani flagi snu. Są odkładane, gdy kotek śpi, jest bardzo głodny lub ma krytycznie niską energię. Nie zastępują ręcznych działań i nie blokują zabawy.

## Płynne przejścia emocji
Wektorowy renderer interpoluje otwarcie oczu, kształt ust i intensywność brwi pomiędzy poprzednim a aktualnym nastrojem. Przejście trwa około 560 ms i używa łagodnej krzywej wygładzającej. Zwykłe mruganie i śledzenie wzrokiem pozostają aktywne.

## Panel
Panel pokazuje aktualną fazę doby, ostatni rytuał oraz ostatni powtarzany gest. Istniejące profile osobowości i liczniki interakcji są zachowane; nie jest wymagana migracja.

## Prywatność i kompatybilność
Brak internetu, mikrofonu, czujników, Accessibility Service, nowych uprawnień i nowych zewnętrznych bibliotek. Aplikacja nie obserwuje dotyku poza własną nakładką. Dane kontekstu i rytuałów pozostają w SharedPreferences na urządzeniu.

## Testy
GitHub Actions buduje debug APK. Na REDMAGIC 7 / Android 13 należy dodatkowo sprawdzić płynność przejść, rytuały w czterech fazach doby oraz reakcje po powtarzaniu różnych gestów. Udany build CI nie zastępuje testu na fizycznym urządzeniu.
