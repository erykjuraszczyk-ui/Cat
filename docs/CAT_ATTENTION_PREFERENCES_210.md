# Cyber Kotek 2.1.0 — Kocia uwaga i pamięć preferencji

## Cel
Wersja 2.1.0 rozwija kontakt wzrokowy oraz wykorzystuje dotychczasową pamięć aktywności do subtelnego personalizowania mikrozachowań.

## Uwaga wzrokowa
- Wektorowa mimika przesuwa źrenice w kierunku palca podczas dotykania i przesuwania po powierzchni Cyber Kotka.
- Ruch ma niewielki zakres, aby nie powodować gwałtownych skoków spojrzenia.
- Po zakończeniu dotyku spojrzenie łagodnie wraca do pozycji neutralnej.
- Zdarzenia są dostarczane przez onTouchEvent własnego widoku kotka. Aplikacja nie odczytuje dotyku z innych aplikacji, nie robi zrzutów ekranu i nie korzysta z Accessibility Service.

## Pamięć preferencji
CatPersonalityMemory już przechowuje liczniki interakcji i wybiera ulubioną aktywność. Silnik mikrozachowań wykorzystuje te dane:
- Głaskanie i spokojny kontakt zwiększają szanse powolnego mrugania oraz subtelnych ruchów wąsów.
- Zabawa zwiększa szanse ruchów łap i ogona.
- Dotykanie ucha/noska i węszenie zwiększają szanse przechylenia głowy oraz ruchu nosa.
- Karmienie, odpoczynek i pochwały mają własne, drobne akcenty.

Panel pokazuje liczbę interakcji przypadających na aktualnie ulubioną aktywność. Nie wprowadzono nowego magazynu danych ani migracji — używane są istniejące liczniki w SharedPreferences.

## Prywatność i kompatybilność
Brak nowych uprawnień, usług sieciowych, mikrofonu, czujników, dodatkowych bibliotek i monitorowania innych aplikacji. Zmiany pozostają lokalne i współpracują z Androidem API 26+.

## Kontrola jakości
- GitHub Actions: kompilacja debug APK.
- Sprawdzić śledzenie spojrzeniem podczas dotyku oraz powrót do centrum po odjęciu palca.
- Sprawdzić, czy ulubiona aktywność wpływa na gesty bez dominowania nad nastrojem i zachowaniem.
- Zweryfikować płynność na fizycznym REDMAGIC 7 z Androidem 13; CI nie zastępuje testu na urządzeniu.
