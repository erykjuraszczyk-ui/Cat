# Cyber Kotek 0.6.0 — korekta proporcji i animacja uszu

## Problem zaobserwowany na REDMAGIC 7
Głowa zajmowała zbyt dużą część nakładki i zasłaniała klatkę piersiową oraz przednie łapy. Efekt był daleki od proporcji z planszy koncepcyjnej.

## Zmiany
- Cała warstwa głowy (bitmapa albo renderer wektorowy) jest skalowana do 82% w obrębie własnego punktu centralnego.
- Głowa ma niezależne, bardzo delikatne kołysanie.
- Lewe i prawe ucho wykonują osobne, subtelne ruchy; ciekawość i strach modyfikują ich pozycję.
- Korpus, łapy i ogon zachowują własne animacje.
- Wersja aplikacji 0.6.0, versionCode 7.
- Rozmiar okna nakładki pozostaje 196 dp.

## Oczekiwany rezultat
Mniejsza głowa, widoczny tułów, lepiej odseparowane przednie łapy i mniej mechaniczna mimika.

## Testy
GitHub Actions sprawdza kompilację. Ostateczne proporcje należy ocenić na fizycznym REDMAGIC 7 — skala 82% jest pierwszym dopasowaniem na podstawie przesłanego zrzutu, a nie pomiarem fizycznej grafiki.
