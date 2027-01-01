# Cyber Kotek — sprite-sheet 0.2

Renderer obsługuje atlas 4×4 w formacie WebP z kanałem alfa.

## Instalacja assetu
Skopiuj wygenerowany arkusz do:
app/src/main/assets/cyber_cat_emotions.webp

Wymiary: 768×768 px. Komórki: 192×192 px. Arkusz ma przezroczyste tło, bez ramek i opisów. Jeśli pliku brakuje, aplikacja automatycznie wraca do wektorowego rysunku.

## Kolejność komórek
Kolejność musi odpowiadać enumowi CatMood (wierszami, od lewej do prawej):

| Wiersz | Kolumna 1 | Kolumna 2 | Kolumna 3 | Kolumna 4 |
|---|---|---|---|---|
| 1 | Radość | Smutek | Złość | Strach |
| 2 | Spokój | Determinacja | Zakłopotanie | Zachwyt |
| 3 | Duma | Wstyd | Nuda | Podekscytowanie |
| 4 | Zaskoczenie | Miłość | Ciekawość | Senność |

## Animacja w runtime
- Nastrój wybiera komórkę przez CatMood.ordinal.
- Wędrówka dodaje rytmiczne podskakiwanie.
- Drzemka zwalnia ruch i dodaje spokojny oddech.
- Dotknięcie wywołuje krótki podskok.
- Tempo zmiany celu zależy od emocji: podekscytowany kot wędruje częściej, znudzony wolniej.

W tej wersji animacja ruchu jest transformacją całego sprite'a. Osobne klatki chodu, deformacja łap i niezależny rig ogona są planowane osobno.
