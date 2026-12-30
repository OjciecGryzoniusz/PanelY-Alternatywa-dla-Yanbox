# Panel Y · stan prac nad OBD

Gałąź `feature/obd-diagnostics` bazuje na wydaniu 2.2 beta 1 z `581c19a8e905af6d44100adbfb66f881fc9e8501`. GitHub wskazał publiczną widoczność. Baza aplikacji to lokalna 2.2 beta 1, pakiet `pl.calisil.panel`, minSdk 28. Wersja rozwojowa 3.0 alpha 1 ma versionCode 7. Na main opublikowano osobno 2.2 beta 1.

## Wznowienie

Otwórz projekt w Android Studio z JDK 17 i SDK 35. Uruchom `sh tests/run.sh` oraz `gradle assembleDebug` (Gradle 8.9). Podpis wydania jest poza projektem. Przed wysłaniem gałęzi sprawdź widoczność repozytorium i aktualny stan main. Nie dołączaj pliku wzorcowego, kluczy ani danych z samochodu.

## Kolejność

1. Analiza i integracja 2.2.
2. Protokół, dekodery, symulacja.
3. Transport i przechowywanie danych.
4. Usługa i integracja AA.
5. Panel, rejestrator, eksport.
6. Regresja, raport i przygotowanie do integracji.

## Dziennik


### Integracja funkcji 2.2 i analiza OBD

Przeniesiono funkcje wydania testowego 2.2. Zestawiono możliwości aplikacji referencyjnej.

Regresja logiki 2.2 w tests/run.sh. Drzewo źródłowe bazowego commitu potwierdzone po identyfikatorze Git. Zbudowano APK i zweryfikowano podpis.

Kolejny krok obejmuje protokół i dekodery. Zobacz docs/ANALIZA-OBD.md.

### Dekodery OBD-II, ISO-TP i symulator TCP

Dodano detekcję PID, wieloramkowe odpowiedzi ECU, obliczenia zużycia paliwa, raporty DTC, Freeze Frame, monitory oraz odczyty UDS.

96 asercji OBD i 3070 regresji logiki. Scenariusz TCP obejmuje dwa ECU, niepełne dane, CAN ERROR, timeout i ponowne otwarcie. Poprawiono niepoprawny znak I w testowym VIN. Zbudowano APK i zweryfikowano podpis.

Kolejny krok obejmuje sterowniki Android i lokalny zapis.

### Adaptery i lokalna baza danych

Dodano sterowniki Classic, BLE, USB OTG i TCP, strukturę profili i lokalną bazę SQLite.

Sprawdzono rozmowę TCP z symulatorem i regresję protokołu. Dostęp do fizycznych portów pozostaje niezweryfikowany. Zbudowano APK i zweryfikowano podpis.

Następny etap łączy sterowniki z usługą. Opis połączeń w docs/TRANSPORT.md.

### Usługa OBD i integracja z Panelem Y

Połączono niezależną usługę OBD z Panelem i sesjami AA. Dodano kolejkę, priorytety, ponawianie, lokalne raporty i zapis próbek z czasem.

Przetestowano priorytety, chwilowy brak odpowiedzi i wznowienie odczytów. Integracja ekranów i usługi wymaga prób w systemie Android. Zbudowano APK i zweryfikowano podpis.

Następny etap obejmuje interfejs, historię sesji i eksport.

### Pulpity, diagnostyka, historia i eksport

Udostępniono dziewięć sekcji OBD, profile, skanowanie Bluetooth, edytor wskaźników, wykresy, nagrania i eksport CSV, JSON oraz PDF.

Ponownie sprawdzono 131 asercji OBD i 3070 regresji logiki. Poprawiono zamykanie dokumentu PDF i wybór systemowego schowka. Zbudowano APK i zweryfikowano podpis.

Następny etap to testy integracji na Androidzie i dokumentacja.

### Weryfikacja dekoderów i integracji Androida

Rozszerzono katalog do 100 liczbowych PID-ów trybu 01 i 158 pól. Doprecyzowano warunki kasowania oraz dodano narzędzia testowe Androida.

3070 asercji logiki Panelu, 131 testów OBD i 365 dodatkowych sprawdzeń. Android 9 przyjął aktualizację z 2.2 i wyświetlił ekran w pionie i poziomie. W wersji z etapu 5 wykonano 35 sprawdzeń integracyjnych na Androidzie w tym SQLite, CSV, JSON, PDF i ponowne połączenie z symulatorem. Zbudowano APK i zweryfikowano podpis.

Kolejny krok obejmuje ponowną weryfikację finalnej kompilacji, tabelę zgodności, raport, pakowanie i próbę integracji Git.
## Stan przekazania

Opublikowana osobno 2.2 beta 1 ma tag v2.2-beta1 i commit 581c19a. Wydanie ustawiono jako prerelease. SHA-256 APK podany przez GitHub to ffe82d7d11aba8191bbbc46f7b7e552d589d2755f669210aee112cce65fcaa68. Przed przekazaniem ponownie sprawdzono, że repozytorium pozostaje publiczne i main nadal wskazuje tę bazę. Kod OBD pozostaje na lokalnej gałęzi. W archiwum źródłowym jest przyrostowy pakiet Git i instrukcja odtworzenia gałęzi bez zmiany main. Nie utworzono publicznej gałęzi ani wydania 3.0.

- Zakończono kolejne uruchomienie 35 sprawdzeń na emulatorze z kodem etapu 6. Obie próby zakończyły się wynikiem OK 35. Ponowne wykonanie tych samych asercji nie zwiększa liczby przypadków. Podpisana kompilacja 3.0 została ponownie przyjęta przez PackageManager.
- Zrzuty dołączone do dokumentacji przedstawiają rzeczywistą kartę w obu orientacjach z etapu 5. Nie drukowano na nich przykładowych wartości. W trakcie kolejnych prób emulowane urządzenie zwracało także puste obrazy z bufora klatek. Nie udało się potwierdzić na obrazie pełnej ścieżki ręcznego wprowadzania adresu Wi-Fi. Test połączenia instrumentacyjnego ustawia adres lokalny w profilu.
- Główne pliki to [analiza](docs/ANALIZA-OBD.md), [instrukcja](docs/OBD.md), [porównanie](docs/POROWNANIE.md), [katalog pól](docs/PID.md), [protokoły](docs/TRANSPORT.md) i [wyniki](docs/TESTY-OBD.md). Własne urządzenia i logi należy testować osobno, bez wprowadzania danych identyfikujących do historii Git.
- Kolejny etap wymaga próby fizycznych transportów, oceny zasilania oraz rozpoznania ECU na docelowych autach. Zachować rozdział między odczytem a operacjami zmieniającymi stan pojazdu. Dane OEM, aktywne procedury, pełne testy AA i profilowanie sprzętowe pozostają otwarte.

### Dokumentacja i przygotowanie prywatnego pakietu 3.0 alpha 1

Uzupełniono instrukcję, zrzuty, listę protokołów, porównanie 51 obszarów i wyniki prób.

Przeszło 3070 asercji dotychczasowej logiki i 496 sprawdzeń OBD na JVM. Próbne odtworzenie i scalenie lokalne przez fast-forward powiodło się. Zbudowano APK i zweryfikowano podpis.

W pierwszej kolejności zweryfikować łączność na docelowym adapterze i radiu. Przed integracją ponownie sprawdzić prywatność repozytorium.
