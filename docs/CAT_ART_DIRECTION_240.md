# Cyber Kotek 2.4.0 — ilustracyjna sylwetka

Nakładka używa teraz pliku `app/src/main/assets/cyber_cat_hero.webp`: kompaktowej ilustracji pełnej sylwetki z przezroczystym tłem, grafitowym cybernetycznym pancerzem, neonowymi detalami cyan/magenta, asymetrycznymi oczami, świecącymi uszami, obrożą i ogonem.

Zasób jest rysowany przez Canvas w istniejącym widoku kotka. Pozostają ruch po ekranie, przeciąganie, kołysanie, podskoki, zachowania, strefy dotyku, głos i pamięć. Efekty nastroju i zachowania są rysowane ponad ilustracją. Dotychczasowy renderer wektorowy pozostaje fallbackiem.

To pierwsza integracja ilustracyjnej sylwetki. Obecna poza jest statyczna, więc niezależny ruch łap, uszu i ogona nie jest jeszcze przeniesiony do bitmapy; to naturalny kierunek kolejnej iteracji.
