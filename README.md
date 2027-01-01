# Cyber Kotek — Android Tamagotchi

Natywny, offline'owy wirtualny cyber-kotek dla Androida. Pierwszy cel sprzętowy: REDMAGIC 7 (Android 13).

## MVP
- Nakładka TYPE_APPLICATION_OVERLAY nad innymi aplikacjami, uruchamiana ręcznie przez użytkownika. Automatycznie chowa się, gdy otwierasz panel Cyber Kotka, po czym wraca na zapamiętaną pozycję.
- Przeciąganie kotka palcem i autonomiczne, łagodne wędrówki po ekranie.
- 16 emocji; pełny atlas 4×4 jest opcjonalnym zasobem, a czytelny renderer wektorowy działa także bez dodatkowych plików.
- Osobny silnik zachowań: spacer, skradanie, zabawa, węszenie, obserwowanie, rozglądanie się, stukanie łapką, podskoki, mycie futerka, przeciąganie, mruczenie, odpoczynek, drzemka i autonomiczne zaproszenie do kontaktu.
- 12 stref dotyku: czoło, lewe/prawe ucho, lewy/prawy policzek, nosek, głowa, tułów, grzbiet, brzuszek, łapa i ogon — każda uruchamia właściwą reakcję, animację i wpis do lokalnej historii.
- Niezależne warstwy animacji: cztery łapy, oddychający tułów, głowa i segmentowany ogon; naprzemienny chód diagonalny, zwinięta pozycja snu, krótkie reakcje dotykowe, losowe mruganie i ruch dopasowany do temperamentu.
- Pamięć osobowości offline: ciekawość, chęć zabawy, zaufanie, pewność siebie, samodzielność, ulubiona aktywność, licznik wspólnych interakcji i kamienie milowe więzi; dziennik ostatnich 20 zdarzeń można wyczyścić bez resetowania profilu.
- Karmienie, głaskanie, zabawa i odpoczynek; zapis potrzeb i nastroju lokalnie. Offline'owy dialog reaguje na głód, energię, nastrój i poznane preferencje.
- Powiadomienie usługi z akcją zatrzymania; długie przytrzymanie kotka otwiera panel.
- Brak internetu, mikrofonu, śledzenia ekranu i Accessibility Service. Uszy reagują na kierunek ruchu i nastrój; aplikacja nie nasłuchuje otoczenia. Światełko jest osobną, nieklikalną nakładką i nie przechwytuje dotyku.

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
Wydanie 1.4.0 dodaje lokalny profil ruchu wyliczany z pięciu cech osobowości: tempo spaceru, częstotliwość chodu, długość kroku, ruch głowy, ogon i sprężystość są dostrajane do temperamentu. Dodano trzy mini-zachowania: rozglądanie się z niezależnym ruchem uszu, stukanie łapką i podskoki; silnik wybiera je zgodnie z ciekawością, chęcią zabawy, energią i nastrojem. Panel pokazuje nazwę stylu ruchu. Wydanie 1.3.0 dodaje lokalny system krótkich wypowiedzi zależnych od potrzeb i nastroju, wybór ulubionej interakcji na podstawie trwałych liczników, delikatne dostosowanie wag zachowań do preferencji oraz kamienie milowe wspólnej historii (1, 10, 25, 50, 100 interakcji). Dane pozostają offline; to deterministyczny silnik reguł, nie zewnętrzny LLM. Wydanie 1.2.0 dodaje 12 stref dotyku z odrębnymi reakcjami i wpisami do pamiętnika, wyraźny puls reakcji na miejscu dotknięcia, oddychanie tułowia oraz bardziej zwiniętą pozycję podczas snu i odpoczynku. Panel pokazuje cztery czytelne mierniki głodu, energii, radości i więzi z kolorem zależnym od poziomu potrzeby. Wydanie 1.1.0 usprawnia współpracę nakładki z panelem: kotek jest ukrywany na czas widoczności MainActivity, usługa i zachowanie pozostają aktywne, a po zamknięciu panelu kotek wraca na poprzednią pozycję. Pozycja jest zapisywana lokalnie także przy zamknięciu usługi. Status panelu odróżnia przyznaną zgodę od faktycznie działającej usługi. Wydanie 1.0.0 dodaje kartę profilu z archetypem osobowości, poziomami pięciu cech i poziomem więzi oraz lokalny dziennik 20 ostatnich interakcji z czasem zdarzenia. Dziennik można wyczyścić z panelu bez kasowania statystyk osobowości. MVP 0.9.0 dodaje rytm dobowy (poranek, dzień, wieczór, noc) wpływający na wagi zachowań bez wymuszania snu, profilowanie preferencji na podstawie historii głaskań i zabawy oraz krótkie wizualne zaproszenie do interakcji po 7 minutach bez kontaktu. Zaproszenie ma 25-minutową przerwę, nie wysyła powiadomień i jest wyłączone w fazie nocnej. MVP 0.8.0 dodaje reakcje na cztery strefy dotyku (głowa, tułów, łapy, ogon), goniące światełko jako osobną nieklikalną nakładkę oraz 11-sekundową zabawę w pogoń. Etap naprawia też błąd kompilacji 0.7.0: stan mrugnięcia jest teraz przekazywany do renderera głowy. MVP 0.7.0 dodaje naprzemienny diagonalny cykl chodu z unoszeniem każdej łapy, realistyczne mruganie w losowych odstępach, ogon reagujący na emocje i zabawę oraz przeciąganie przez 2,65 s po wybudzeniu z drzemki. Uszy subtelnie dostosowują się do kierunku ruchu; nie używamy mikrofonu. MVP 0.6.0 koryguje proporcje: głowa jest renderowana w skali 82% względem poprzedniej wersji, dzięki czemu odsłania tułów i przednie łapy. Dodaje delikatny, osobny ruch głowy oraz niezależne drgania uszu przy nasłuchiwaniu/ciekawości. Nakładka pozostaje 196 dp. Pełny atlas może być dodany jako app/src/main/assets/cyber_cat_emotions.webp; nie jest częścią bieżącego APK. MVP 0.5.1 poprawia czytelność awaryjnego rysunku: jaśniejsze metaliczne wypełnienia głowy, tułowia i łap oraz mocniejsze obrysy. MVP 0.4 dodaje prosty rig 2D (niezależne łapy, tułów, głowę i ogon), animacje reaktywne na zachowanie oraz lokalną pamięć osobowości. MVP 0.3 dodaje niezależny od emocji silnik zachowań i oszczędniejszy zapis stanu. MVP 0.2 dodaje renderer sprite-sheet 4×4. Opcjonalny atlas app/src/main/assets/cyber_cat_emotions.webp powinien mieć siatkę 4×4 i kolejność zgodną z CatMood. Gdy plik istnieje, renderer wybiera pełną sylwetkę odpowiednią dla nastroju; w przeciwnym razie używa wypełnionego, wektorowego riga. Klatka zależy od CatMood.ordinal, a ruch ma osobną animację oddechu, kołysania i podskoku. Atlas głów dla wariantu z grafiką umieść jako app/src/main/assets/cyber_cat_heads.webp (640×640, 4×4 komórki); bez tego pliku działa wektorowa głowa i ten sam rig. Nadal potrzebne są testy dotykowe i wydajnościowe na fizycznym REDMAGIC 7.

Kod: MIT. Prawa do ilustracji referencyjnych pozostają przy ich właścicielu; nie są dystrybuowane w tym repozytorium.
