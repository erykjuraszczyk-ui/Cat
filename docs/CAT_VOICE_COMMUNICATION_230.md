# Cyber Kotek 2.3.0 — Głos i komunikacja

## Imię
- Użytkownik może ustawić własne imię kotka z panelu.
- Imię jest oczyszczane z nieobsługiwanych znaków, ograniczone do 16 znaków i przechowywane lokalnie.
- Panel umożliwia ręczne zawołanie kotka po ustawionym imieniu. Jest to jawna akcja przyciskiem, nie nasłuch mikrofonu.

## Syntezowany głos
CatVoiceEngine generuje krótkie próbki PCM lokalnie (22,05 kHz, mono, 16 bit) i odtwarza je przez AudioTrack w osobnym wątku. Dźwięki są oryginalnymi syntezowanymi tonami o zmieniającej się częstotliwości i harmonicznych; nie korzystają z nagrań ani plików zewnętrznych.
- Karmienie: radosne miauknięcie.
- Głaskanie i spokojny kontakt: krótkie mruczenie.
- Zabawa: szybki, wyższy tryl.
- Dotknięcie noska, ucha lub eksploracja: pytające miauknięcie.
- Inne krótkie interakcje: łagodny miauk.

Poza reakcjami na dotyk kotek może czasem odezwać się samodzielnie, w odstępach od około 75 do 145 sekund. Nie mówi podczas snu. Wysoki głód, niski poziom energii i nastrój wpływają na rodzaj dźwięku.

## Kontrola
- Dźwięki można w każdej chwili wyciszyć w panelu; ustawienie jest zapamiętywane.
- Ręczne odzywanie się ma krótki cooldown, a ambientowe dźwięki znacznie dłuższy, aby uniknąć natarczywego odtwarzania.
- Głośność jest ograniczona na poziomie AudioTrack.
- Jeśli urządzenie nie udostępnia wyjścia audio lub odtwarzanie się nie powiedzie, reszta aplikacji działa dalej.

## Dialog
CatDialogue używa ustawionego imienia jako etykiety rozmówcy. Teksty nadal wynikają z lokalnych potrzeb, nastroju i ulubionych interakcji. Dialog jest deterministycznym silnikiem reguł, nie rozpoznawaniem mowy ani zewnętrznym modelem językowym.

## Prywatność i kompatybilność
Brak mikrofonu, rozpoznawania mowy, internetu, nowych uprawnień, zewnętrznych bibliotek, nagrywania lub wysyłania dźwięku. Audio jest generowane lokalnie i odtwarzane wyłącznie na urządzeniu. Wersja docelowa: Android 8+ (API 26+).

## Testy
GitHub Actions buduje debug APK. Na fizycznym REDMAGIC 7 / Android 13 należy sprawdzić głośność i jakość syntezowanych tonów, wyciszenie, reakcje po dotyku oraz zachowanie po przejściu do trybu cichego systemu.
