# Diagnostyka · porównanie funkcji

Car Scanner 2.1.15 porównano statycznie z Panelem Y 3.0 alpha 1. „Ślad” oznacza, że w badanym APK znaleziono odpowiednią klasę, nazwę strony lub identyfikator. Nie weryfikowano płatnych opcji ani rzeczywistej obsługi konkretnych sterowników przez aplikację wzorcową. Tabela nie jest deklaracją równoważności obu aplikacji. Szczegóły metody opisuje [analiza](ANALIZA-OBD.md).

Wyniki w ostatniej kolumnie dotyczą Panelu Y. JVM oznacza testy kodu na komputerze. Android oznacza emulator Androida 9. TCP oznacza własny symulator ELM i dwóch ECU. „Kod” oznacza kompilację i weryfikację implementacji bez potwierdzenia działania danej funkcji. Żaden wynik nie pochodzi z samochodu.

| Funkcjonalność | Aplikacja wzorcowa | Panel Y | Status implementacji | Status testów |
|---|---|---|---|---|
| Architektura interfejsu | MAUI, XAML, SkiaSharp | Android Views i Canvas w dotychczasowym pakiecie | Własna implementacja | Android |
| Bluetooth Classic | Selektor i połączenie szeregowe | Wyszukiwanie, parowanie w systemie, SPP i wybór ręczny | Wdrożono | Kod, potrzebny adapter |
| BLE | Plugin.BLE, selektor | Skan GATT, UART, CCCD, UUID automatyczne i ręczne | Dla zgodnych charakterystyk | Kod, potrzebny adapter |
| Wi-Fi | Powiązanie gniazda z siecią Wi-Fi | Lokalny IPv4, port TCP i wybór gniazda sieci Wi-Fi | Ręczny adres | TCP na pętli lokalnej |
| USB OTG | Nie potwierdzono obsługi | Sterowniki portów szeregowych, wybór i uprawnienie | Rozszerzenie | Kod, potrzebny host USB |
| ELM i zgodne adaptery | Reset, identyfikacja i testy | ATZ, ATI, testy konfiguracji, maski i czas odpowiedzi | Wdrożono podstawowe testy | TCP, Android |
| STN | Zakres komend nieustalony | STI i tryb zgodności z ELM | Częściowo | TCP z odpowiedzią ? |
| Wykrywanie usterek adaptera | Ślady testowania wadliwych urządzeń | Timeout, brak promptu, błędy ELM, brak odpowiedzi i uszkodzone ramki | Bez pełnej bazy wad klonów | JVM, TCP |
| Automatyczny i ręczny protokół | Profile komunikacji | ATSP0–9 | Wdrożono wybór | TCP automatyczny, reszta wymaga sprzętu |
| ISO 15765-4 | CAN z krótkimi i długimi adresami | 11 i 29 bitów, 250 i 500 kbit/s | Poprzez adapter | JVM, TCP dla 11 bitów |
| ISO 9141 i KWP2000 | Ślady dekoderów i nagłówków | ISO 9141-2, ISO 14230-4, dwie inicjalizacje | Wybrane formaty | JVM z ramkami |
| SAE J1850 | Zakres per adapter nieustalony | PWM i VPW | Wybór przez ELM | Kod |
| Wieloramkowość i wiele ECU | Różne dekodery i filtry | ISO-TP, kolejność i osobne bufory, identyfikatory źródła | Standardowe odpowiedzi | JVM, TCP |
| Sterowanie przepływem | Filtry i ustawienia CAN | ATCAF1 i ATCFC1, jawne nagłówki | Bez zaawansowanego edytora filtrów | TCP |
| Adaptacyjne czasy i kolejki | Identyfikatory optymalizacji kolejki i opóźnień | Priorytety pulpitu, zapisu i wykresów, ATAT1, limity i przerwy | Własny algorytm | JVM, Android |
| Ponowne połączenie | Ślady opóźnień po utracie łączności | Automatyczne ponawianie, nowa identyfikacja i sesja | Wdrożono | Android z zerwaniem TCP |
| Dziennik i terminal | Ślady strony terminala | Historia 60 odpowiedzi i ręczny odczyt 01 lub 22 | Ograniczony do odczytu | JVM, TCP |
| Baza profili | Marki, modele i profile ECU | Profile lokalne, parametry silnika i paliwa, Honda R18A2, dopasowanie VIN | Bez zamkniętego katalogu marek | Android |
| Wykrywanie PID-ów | 01 i maski wsparcia | Maski 00–E0 oddzielnie dla ECU, pola liczbowe i surowy HEX | Standard OBD | JVM, TCP |
| Dane silnika | Lista czujników i pulpity | Obroty, prędkość, obciążenie, temperatury, MAF, MAP, zapłon, pedał i przepustnice | Według [katalogu](PID.md) | JVM, TCP na podzbiorze |
| Paliwo i korekty | Parametry i ekonomia jazdy | STFT, LTFT, ciśnienia, 0103, 0151, przepływ, poziom | Zależnie od obsługi auta | JVM, TCP na podzbiorze |
| Ekonomia jazdy | Statystyki i zużycie | Spalanie chwilowe, średnie, dystans, paliwo, zasięg i szacunki z MAF | Bez pomiaru gazu z osobnego ECU LPG | JVM |
| Wydech i emisje | Czujniki i funkcje DPF | Sondy do 8, prąd, napięcie, lambda, EGR, EVAP i katalizatory | Standardowe PID-y | JVM na podzbiorze |
| DPF | Ślady odczytów i procedur | Temperatury 7C oraz 7A i 7B w postaci HEX | Bez inicjowania regeneracji i OEM | JVM dla dekodera |
| Elektryka | Czujniki | ATRV, 0142 i 015B | Bez pełnej diagnostyki alternatora | JVM, TCP |
| Czujniki niestandardowe i formuły | Edytor, parser wyrażeń i nadpisania | Odczyty 01 i 22, długość, przesunięcie, znak, mnożnik | Bez języka wyrażeń i globalnych nadpisań | JVM dla ograniczeń poleceń |
| Identyfikacja 09 | Ślady odczytu informacji pojazdu | VIN, CALID, CVN, nazwy ECU i liczniki | Część pozycji surowa | JVM, TCP |
| Gotowość | Monitory emisji | 0101, 0141, MIL i lista monitorów dla zapłonu iskrowego i samoczynnego | Wdrożono | TCP na podzbiorze |
| Wyniki testów pokładowych | Strona Mode 06 | MID, TID, identyfikator skali, wartości i limity na CAN | Bez pełnego słownika skal | TCP |
| Kody usterek | Kreator DTC | 03, 07 i 0A, rodziny P/B/C/U, daty i opisy po polsku | Bez prywatnych słowników OEM | JVM, TCP, Android |
| Freeze Frame | Strona ramki zamrożonej | Tryb 02, ramka 0, maski i odczyty | Jedna ramka standardowa | TCP |
| Kasowanie DTC | Obsługa DTC | 04 po potwierdzeniu, świeżym raporcie i kontroli 010D/010C | Ograniczone do emisji | JVM, wyłącznie sztuczne odpowiedzi |
| Rozszerzone UDS | Dekodery i profile | 19 02 FF, statusy, 22, ręczny nagłówek CAN | Tylko odczyt | TCP i JVM |
| Dodatkowe moduły | Zależne od profilu marki | Ręczne odczyty UDS dostępnym adresem | Bez automatycznego skanu ABS, SRS, EPS, BCM i TCM | Fizycznie niesprawdzone |
| Zegary i pulpity | Edytor i pulpity | Wiele pulpitów, rozmiar, kolejność, cyfry, łuk, pasek i linia | Własny układ siatki | Android, częściowo |
| Wygląd i gesty | Ustawienia i kontrolki gestów | Motyw, akcent, obrót, skalowanie i przesunięcie | Wdrożono | Android dla obrotu |
| Ostrzeżenia | Zależne od konfiguracji | Progi dolne i górne, kolor, stan i powiadomienie | Wizualne | Kod |
| Wykresy | Łączone i oddzielne | Do 8 linii, osobne skale, min./śr./maks., miniwykresy | Wdrożono podstawy | Android dla otwarcia |
| Rejestrator i odtwarzanie | Pliki i wykresy sesji | SQLite, znaczniki, automatyczny i ręczny zapis, odtwarzanie z wyborem linii | Bez importu plików wzorca | Android dla zapisu i znaczników |
| Historia i przegląd DTC | Rejestrator i podgląd błędów | Osobne raporty z czasem i podziałem na auta | Bez nakładania DTC na wykres przejazdu | Android |
| Eksport CSV | Potwierdzony ślad | UTC, ms, jednostka, ECU, znacznik i szacunki | Własny format | Android |
| JSON i PDF | Same biblioteki nie potwierdzają eksportu | Dane JSON, raport PDF i udostępnianie systemowe | Rozszerzenie | Android dla generowania |
| Kopie i migracja | Ustawienia kopii i serializacji | Izolowane ustawienia 2.x i 3.0, eksport danych | Bez importu konfiguracji wzorca | Instalacja aktualizacji na Androidzie |
| Usługa w tle | Usługa connectedDevice | Oddzielna usługa z powiadomieniem, automatyka Panelu Y i AA | Wdrożono | Android dla tła, AA wymaga sprzętu |
| Mapa i ślad GPS | Ślady mapy i trasy | Zapis czasu, prędkości i dystansu bez współrzędnych | Poza tą wersją | Brak |
| Pomiar osiągów | Ślady prób prędkości | Dane prędkości, moment i moc szacowana | Bez dedykowanych prób przyspieszenia | JVM dla szacunków |
| TPMS | Ślady funkcji ciśnienia w ogumieniu | Brak potwierdzonego profilu czujników | Wymaga dokumentacji auta | Brak |
| Kodowanie, w tym długie kodowanie VAG | Osobne procedury | Niedostępne | Wymaga specyfikacji i stanowiska testowego | Brak |
| Adaptacje i funkcje serwisowe | Ślady narzędzi serwisowych | Niedostępne | Wymaga walidacji dla modułu i wersji ECU | Brak |
| Testy elementów wykonawczych | Ślady sterowania | Niedostępne | Wymaga sprawdzonej sekwencji i warunków bezpieczeństwa | Brak |
| Usługi zewnętrzne | Biblioteki map, reklam, płatności i kontaktu | Zapis lokalny, eksport na polecenie, zachowano aktualizacje samego Panelu Y | Bez reklam, telemetrii i wysyłania diagnostyki | Przegląd kodu |

Dalsze rozszerzenia OEM wymagają legalnie dostępnego opisu adresowania, warunków działania, definicji DID i skalowania dla danego sterownika oraz kontrolowanych testów. W przypadku map potrzebny będzie odrębny, dobrowolny zapis pozycji i źródło map. Do testów osiągów potrzebna jest walidacja źródła prędkości i częstotliwości próbkowania. Identyfikatory znalezione w APK nie wystarczają do potwierdzenia kompletności dla wszystkich aut.
