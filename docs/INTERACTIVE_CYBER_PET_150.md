# Cyber Kotek 1.5.0 — Interactive Cyber Pet

## Reakcja na palec
- CyberCatView emituje znormalizowane współrzędne dotyku wyłącznie w obrębie własnej nakładki.
- Głowa obraca się w kierunku palca; pod palcem pojawia się krótki pierścień świetlny.
- Brak monitorowania dotyku w innych aplikacjach, Accessibility Service, mikrofonu i dodatkowych uprawnień.

## Zabawa w chowanego
- Ręcznie uruchamiana z panelu MainActivity.
- Czas trwania: 16 sekund; krótkie chowanie trwa 620 ms, kolejne pojawienia co około 2,1–3,6 s.
- Kotek wybiera nowy bezpieczny cel w granicach obszaru roboczego ekranu.
- Dotknięcie kotka kończy zabawę i przywraca normalne zachowanie.
- Zabawa nie startuje podczas snu, przy energii poniżej 28 lub głodzie 78+.
- Aktywność zapisuje się w osobowości jako hide_seek i zwiększa koszt energii/głodu.

## Pamięć miejsc
- Ekran jest dzielony na siatkę 3×3.
- Postój kota zapisuje odwiedzoną komórkę co najmniej raz na 18 sekund.
- Panel wyświetla komórkę z największą liczbą wizyt.
- 28% nowych celów spaceru może przypaść na ulubioną komórkę; pozostałe cele są losowe.
- Pamięć jest lokalna, trwała i nie zawiera zrzutów ekranu ani nazw uruchomionych aplikacji.

## Wersja
- versionCode 16
- versionName 1.5.0
