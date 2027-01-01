# Cyber Kotek 1.1.0 — Panel Focus & Overlay Lifecycle

## Problem ze zrzutów REDMAGIC 7
Gdy MainActivity była na pierwszym planie, kotek nadal pozostawał w osobnej nakładce nad ekranem i zasłaniał dolną kartę z instrukcją. Panel prezentował też status wynikający tylko ze zgody na overlay, a nie z rzeczywistego stanu usługi.

## Rozwiązanie
- MainActivity publikuje stan widoczności przez jawny, ograniczony do pakietu broadcast.
- PetOverlayService odbiera ACTION_DASHBOARD_VISIBLE i usuwa tylko widok kota oraz ewentualny punkt zabawy.
- Usługa foreground i stan zachowania nie są zatrzymywane przy otwarciu panelu.
- ACTION_DASHBOARD_HIDDEN odtwarza widok kotka, gdy Activity znika z pierwszego planu.
- Współrzędne nakładki są zachowywane w SharedPreferences i odtwarzane po ponownym dodaniu.
- Panel odróżnia brak zgody, nieuruchomioną usługę, aktywnego kotka ukrytego w panelu i kotka spacerującego nad innymi aplikacjami.

## Prywatność
Broadcasty są rejestrowane jako NOT_EXPORTED i nadawane tylko w obrębie pakietu. Brak nowych uprawnień, mikrofonu, internetu i Accessibility Service.

## Wersja
- versionCode 12
- versionName 1.1.0
