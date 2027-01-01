# Cyber Kotek 0.4 — rig 2D i pamięć osobowości

## Warstwy renderowania
Renderer rysuje oddzielnie: segmentowany ogon, tylne łapy, tułów, przednie łapy i głowę. Każda łapa obraca się wokół własnego punktu zaczepienia, a ruch łap jest zsynchronizowany z tempem zachowania:
- spacer: naprzemienny cykl o średniej amplitudzie,
- skradanie: krótszy i wolniejszy krok,
- zabawa: szybsze, wyższe ruchy,
- mycie: naprzemienne podnoszenie przednich łap,
- przeciąganie: łapy wysunięte i szersza sylwetka.

Ogon jest rysowany jako osobna krzywa Béziera z neonowym gradientem i pierścieniami segmentów. Amplituda i częstotliwość zależą od nastroju. Głowa ma własny obrót i małe przesunięcie w kierunku, w którym kot porusza się po ekranie.

## Atlas emocji
Aplikacja może wczytać przezroczysty atlas 4×4 z głowami:
app/src/main/assets/cyber_cat_heads.webp

Atlas ma mieć 640×640 px, po 160×160 px na komórkę, w kolejności zgodnej z CatMood. Jeśli pliku nie ma, aplikacja rysuje głowę wektorowo. Poprzedni pełny atlas cyber_cat_emotions.webp pozostaje obsługiwany jako starszy renderer zapasowy.

## Pamięć osobowości
Dane pozostają lokalnie w SharedPreferences. Profil przechowuje ciekawość, chęć zabawy, zaufanie, pewność siebie, samodzielność oraz liczbę karmień, głaskań i zabaw. Interakcje zmieniają wybrane cechy w małych krokach, a silnik zachowań używa profilu jako wag, a nie twardych reguł.

## Gesty
Pojedynczy tap jest opóźniony o 320 ms, aby rozpoznać podwójny tap. Wykrycie drugiego tapu anuluje pojedyncze głaskanie i uruchamia tylko zabawę. Przytrzymanie anuluje oczekujący tap i otwiera panel.

## Ograniczenia
To lekki, proceduralny rig 2D, a nie pełny system kości z edytora animacji. Niezależne łapy, ogon i głowa są już poruszane osobno; źródłowy atlas jest pojedynczą warstwą głowy. Fizyczne testy na REDMAGIC 7 są nadal wymagane.
