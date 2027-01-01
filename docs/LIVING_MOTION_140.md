# Cyber Kotek 1.4.0 — Living Motion

## Profil ruchu
CatMotionProfile wylicza lokalny styl z pięciu istniejących cech osobowości:
- Ostrożny i delikatny — spokojniejszy chód, mniejszy krok, większa czujność głowy.
- Sprężysty i figlarny — szybszy rytm łap, większy krok, żywszy ogon i podskoki.
- Ciekawski odkrywca — większe ruchy głowy i uszu, częstsze rozglądanie się.
- Pewny samotny wędrowiec — szybsze, bardziej zdecydowane przemieszczanie się.
- Spokojny i towarzyski — miękki ruch i spokojniejsze tempo.
- Zrównoważony — neutralne wartości.

## Nowe mini-zachowania
- LOOK_AROUND — rytmiczne rozglądanie się i niezależne drgania uszu.
- PAW_TAP — naprzemienne stukanie przednią łapką.
- BOUNCE — krótka sprężysta seria podskoków z ruchem łap i iskierkami.

Silnik wybiera je zależnie od osobowości, nastroju i energii. Niska energia ogranicza szansę podskoków; sen i odpoczynek nadal mają priorytet.

## Integracja
- Profil osobowości jest przekazywany do renderera na bieżąco.
- Tempo wędrówki i pogoni uwzględnia temperament.
- Panel wyświetla nazwę stylu ruchu.
- W pełnym sprite-sheet renderer nadal używa atlasu emocji, a wektorowy rig pokazuje niezależne ruchy łap, głowy i uszu.
- Brak nowych uprawnień, backendu, sieci i ciężkich bibliotek.

## Wersja
- versionCode 15
- versionName 1.4.0
