# Cyber Kotek 0.3 — silnik zachowań

Emocja i zachowanie są osobnymi osiami modelu:
- emocja opisuje bieżący nastrój i wybiera twarz z atlasu 4×4,
- zachowanie opisuje czynność wykonywaną w danej chwili i steruje ruchem.

## Zachowania
| Zachowanie | Ruch | Wpływ |
|---|---|---|
| Odpoczynek / bezczynność | pozostaje w miejscu | delikatne oddychanie |
| Spacer | płynne przemieszczanie | rytmiczne kołysanie |
| Skradanie | wolne przemieszczanie | niższe tempo i pochylenie |
| Zabawa | szybsze przemieszczanie | energiczniejsze podskoki |
| Węszenie | krótkie przemieszczenia | sygnały przy pyszczku |
| Obserwowanie | pauza | delikatne przechylenie |
| Mycie futerka | pauza | kołysanie i drobny akcent |
| Przeciąganie się | pauza | subtelne rozciągnięcie sylwetki |
| Mruczenie | pauza | pulsujące fale |
| Drzemka | pauza | spokojny oddech i znacznik snu |

## Wybór zachowania
Priorytety: sen → odpoczynek przy niskiej energii → węszenie przy dużym głodzie → czynności dopasowane do emocji → losowe zachowania neutralne. Zachowanie ma określony przedział czasu i jest zmieniane przez usługę nakładki.

## Gesty
- Pojedyncze dotknięcie: głaskanie / mruczenie.
- Podwójne dotknięcie (do 320 ms): zabawa.
- Długie przytrzymanie: otwarcie panelu.
- Przeciągnięcie: ręczne przesunięcie kota.

## Wydajność
Poprzedni zapis stanu aktualizował SharedPreferences przy niemal każdej klatce pętli 30 FPS. W 0.3 wartości potrzeb i zegary są checkpointowane najwyżej co minutę, a wcześniej tylko wtedy, gdy upłynie pełna jednostka potrzeby albo nastąpi interakcja. Dzięki temu główna pętla animacji nie generuje ciągłych zapisów.

## Ograniczenia
To model zachowań wirtualnego pupila, a nie symulacja biologiczna. Dla atlasu obraz jest transformowany jako całość; osobna animacja kończyn i niezależny rig ogona wymagają osobnych warstw/klatek.
