# Cyber Kotek — Android Tamagotchi

Natywny, offline'owy wirtualny cyber-kotek dla Androida. Pierwszy cel sprzętowy: REDMAGIC 7 (Android 13).

## MVP
- Nakładka TYPE_APPLICATION_OVERLAY nad innymi aplikacjami, uruchamiana ręcznie przez użytkownika.
- Przeciąganie kotka palcem i autonomiczne, łagodne wędrówki po ekranie.
- 16 stanów emocjonalnych z proceduralną mimiką, mruganiem, ruchem ogona i lekkim podskakiwaniem.
- Karmienie, głaskanie, zabawa i odpoczynek; zapis potrzeb i nastroju lokalnie.
- Powiadomienie usługi z akcją zatrzymania; długie przytrzymanie kotka otwiera panel.
- Brak internetu, mikrofonu, śledzenia ekranu i Accessibility Service.

## Wymagania
- Android Studio z Android SDK 36.
- JDK 17.
- Android Gradle Plugin 9.4.1 / Gradle 9.6.0. AGP 9+ ma wbudowaną obsługę Kotlin.

## Uruchomienie
1. Otwórz repozytorium w Android Studio i poczekaj na synchronizację Gradle.
2. Uruchom konfigurację app na telefonie lub emulatorze (min. Android 8.0 / API 26).
3. Naciśnij URUCHOM KOTKA i zezwól aplikacji na wyświetlanie nad innymi aplikacjami.
4. Zezwól na powiadomienia, aby widzieć stan usługi i łatwo zatrzymać kotka.

## APK
W Android Studio wybierz Build → Build APK(s). APK debug znajdziesz w app/build/outputs/apk/debug/app-debug.apk. GitHub Actions buduje plik po pushu i udostępnia go jako artefakt workflow.

## Uprawnienia i ograniczenia
Android wymaga ręcznego przyznania SYSTEM_ALERT_WINDOW. Nakładka ma ograniczony rozmiar i dotyk; dotyk poza kotkiem przechodzi do aplikacji pod spodem. Aplikacja nie próbuje zakrywać paneli systemowych ani pól wprowadzania danych. Na Androidzie 14+ usługa deklaruje typ specialUse z opisem zastosowania. Publikacja w Google Play wymaga osobnego uzasadnienia tego typu usługi i weryfikacji. System lub producent może w dowolnej chwili ukryć albo ograniczyć nakładkę.

## REDMAGIC 7
Po instalacji sprawdź zachowanie w Game Space, przy wygaszonym ekranie i po zmianie trybu oszczędzania baterii. Kotek zatrzymuje animacje, gdy ekran jest wyłączony. Nie wymusza wyłączenia optymalizacji baterii ani autostartu.

## Stan projektu
To działający szkielet MVP, nie gotowy produkt 1.0. Kotek jest rysowany wektorowo w kodzie; dostarczone plansze stanowiły referencję wyglądu, ale nie są jeszcze używane jako klatki animacji. Następny etap: sprite-sheet/rig z pełnymi klatkami, konfiguracja strefy ruchu i testy na fizycznym REDMAGIC 7.

Kod: MIT. Prawa do ilustracji referencyjnych pozostają przy ich właścicielu; nie są dystrybuowane w tym repozytorium.
