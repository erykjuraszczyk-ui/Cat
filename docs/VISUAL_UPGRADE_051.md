# Cyber Kotek 0.5.1 — czytelniejsza sylwetka na ekranie

Na zrzucie z REDMAGIC 7 poprzedni renderer awaryjny wyglądał jak cienki neonowy szkic, bo grafitowe wypełnienia zlewały się z ciemną tapetą. Ta wersja poprawia kontrast bez wymuszania obecności dodatkowego atlasu.

## Zmiany
- Metaliczny gradient głowy i tułowia jest jaśniejszy, z wyraźniejszą krawędzią.
- Uszy mają wypełnienia cyan/magenta, a głowa dodatkowe refleksy.
- Łapy i poduszki mają pełniejsze, wyraźniejsze kształty.
- Ogon ma dodatkową warstwę obrysu i mocniejszy gradient.
- Nakładka ma 196 dp; granice spacerowania nadal uwzględniają jej rozmiar.
- Pełny atlas cyber_cat_emotions.webp jest nadal obsługiwany, ale nie jest automatycznie dołączony do tego buildu.

## Weryfikacja
Wymagany jest nowy Build APK oraz test na fizycznym REDMAGIC 7. Samo CI potwierdza kompilację, nie wygląd na konkretnym ekranie.
