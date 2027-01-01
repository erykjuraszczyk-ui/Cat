# Cyber Kotek 2.0.0 — Mikronawyki i ekspresja

## Cel
Wersja 2.0.0 dodaje subtelną warstwę krótkich, autonomicznych gestów. Ma ona uzupełniać istniejące 16 nastrojów, zachowania i animowany rig 2D, a nie zastępować ich logikę.

## Repertuar
- Powolne mruganie, dobierane niezależnie od zwykłego mrugnięcia.
- Niezależne drgnięcia lewego lub prawego ucha.
- Krótkie przechylenie głowy.
- Mikroruch nosa i wąsów.
- Delikatne poruszenie łapą albo ogonem.
- Małe świetlne akcenty radości oraz subtelne drgnięcie podczas snu.

## Dobór
Silnik wybiera gest po losowej, kilkusekundowej przerwie. Wagi uwzględniają nastrój, ciekawość, zabawowość i zaufanie. Podczas snu repertuar jest ograniczony do gestów odpoczynku; aktywność nie wybudza kotka i nie zmienia jego potrzeb. Aktualny gest jest krótkotrwały i nie jest zapisywany jako trwała potrzeba.

## Renderowanie
CyberCatView odczytuje jedną, małą strukturę pozy i renderuje ją w istniejącej pętli klatek. Korzysta z wektorowego riga oraz dotychczasowych atlasów, gdy są dostępne. Nie wymaga nowych bitmap ani dodatkowych bibliotek.

## Prywatność i energia
Wszystkie decyzje są lokalne. Funkcja nie dodaje internetu, mikrofonu, czujników, uprawnień, powiadomień ani monitorowania innych aplikacji. Animacja korzysta z istniejącej pętli nakładki i jest wstrzymywana wraz z ekranem przez dotychczasową obsługę zdarzeń ekranu.

## Kontrola jakości
- Sprawdzić build debug APK w GitHub Actions.
- Na emulatorze Android 8+ sprawdzić, czy gesty zmieniają się nieregularnie i nie blokują zwykłych zachowań.
- Na fizycznym REDMAGIC 7 / Android 13 sprawdzić płynność, widoczność nakładki i zużycie energii.
- Weryfikacji fizycznej urządzenia nie zastępuje udany build CI.
