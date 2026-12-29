# Analiza i granice zgodności

## Zakres badania Car Scanner

Zbadano statycznie pojedynczy APK `com.ovz.carscanner` 2.1.15 (42001015), ARM64, minSdk 21, target 35, SHA-256 `d66a10eca7de1eef9f653af660fa87a04bf706396a785a0ec2b878b371d5d5e2`. Sprawdzono manifest aapt2, układ ZIP, trzy pliki DEX, nazwy bibliotek, metadane zestawów Mono i identyfikatory funkcji w warstwie zarządzanej. Kontener zawiera 187 sygnatur XALZ. Analiza metadanych i nazw w zdekompresowanym zestawie CarScannerMaui (38 341 632 bajty) jest tutaj przydatniejsza niż dekompilowanie samych klas Java. Nie uruchamiano aplikacji ARM64 na emulatorze x86. Identyfikator funkcji potwierdza jej ślad w pakiecie, lecz nie gwarantuje dostępności dla konkretnego auta, licencji czy platformy. Nie kopiowano kodu, formuł własnościowych, kluczy ani baz producenta.

- Warstwa prezentacji wykorzystuje .NET MAUI, XAML, modele widoków, SkiaSharp, obsługę gestów, mapy i kontrolki wykresów. Widoczne są selektory profilu, marki, Bluetooth i BLE, diagnostyka połączenia, ustawienia czasów i kopii. Uprawnienia i biblioteki obejmują GPS, sieć, Bluetooth, powiadomienia i usługę connectedDevice.
- Ślady Plugin.BLE, BTDeviceSelector, BTLEDeviceSelector, BindSocketToWiFiNetwork oraz strony producenta wskazują Bluetooth klasyczny, BLE i TCP po Wi-Fi. Producent nie deklaruje USB w tej aplikacji. Obsługa USB w Panelu Y jest osobnym rozszerzeniem.
- W warstwie komunikacji występują identyfikacja i reset ELM, ustawienia echa, spacji, nagłówków, czasu, wyboru protokołu, filtry i sterowanie przepływem CAN. Są identyfikatory rozpoznawania wadliwych adapterów, oczekiwania na odpowiedź, opóźnienia po rozłączeniu, adaptacyjnego czasu i optymalizacji kolejki według nagłówka. Nie można ustalić jednej stałej częstotliwości ani jednej sekwencji inicjalizacji dla wszystkich profili na podstawie tych danych.
- Widoczne są żądania standardowych PID-ów 01, maski wsparcia, odczyty identyfikacyjne 09, krótkie i rozszerzone nagłówki CAN, dekodery KWP, OBD-II i UDS, narzędzia DTC, Freeze Frame, Mode 06, własne czujniki, parser matematyczny i nadpisania PID-ów. Rozszerzenia OEM zależą od konkretnej jednostki. Same ciągi szesnastkowe nie stanowią wiarygodnej listy PID-ów ani specyfikacji skalowania.
- Rejestrator ma listy plików, ślady mapy, wykresy łączone i oddzielne, podgląd DTC, eksport CSV i statystyki cyklu jazdy. Obecne są SQLite-net, JSON/BSON i kompresja. Nie przypisano im nieweryfikowalnych formatów. W pakiecie są też elementy reklam, płatności, map i kontaktu. Nie da się na tej podstawie przypisać każdego działania do konkretnej usługi zdalnej.
- Moduły kodowania, adaptacji, funkcji serwisowych i testów elementów wykonawczych obejmują odrębne przepływy. Potrzebują specyfikacji sterownika i testów na stanowisku. Nie włącza się ich do odczytu standardowych parametrów. Pełne porównanie dostępnego zakresu zawiera tabela w dokumentacji.

## Panel Y przed zmianą

Na main był projekt Java z układem `src`, `res`, manifestem w katalogu głównym i kodem 5. Zintegrowano lokalny kod 6 z modułem AIDL. Panel oraz Options budują ekrany Android Views. Quick otwiera SwitchPanel. Link nadzoruje połączenie z Yanosikiem, PowerWatch łączy reguły zasilania i wybranego radia, Quiet obsługuje ciszę, ScreenPolicy zapisuje i odtwarza jasność oraz obrót. StopBridge dotyczy opcjonalnego zatrzymania Yanosika. Karta OBD wyświetlała zapowiedź. Roadmapa przewidywała Bluetooth i USB w 3.0. Pozostawiono technologię i minSdk 28. Moduł nie wymaga Yanosika, konta ani uprawnień Shizuku.

## Materiały odniesienia

- [Car Scanner – adaptery](https://www.carscanner.info/choosing-obdii-adapter/) i [kompatybilność](https://www.carscanner.info/compatibility/)
- [Opis ELM327](https://www.artisantg.com/info/Elm_Electronics_ELM_327_Datasheet_202065103456.pdf)
- [Standardowe PID-y](https://www.csselectronics.com/pages/obd2-pid-table-on-board-diagnostics-j1979) i [zestawienie pól odpowiedzi](https://en.wikipedia.org/wiki/OBD-II_PIDs)
- [Uprawnienia Bluetooth](https://developer.android.com/develop/connectivity/bluetooth/bt-permissions) i [usługi Androida](https://developer.android.com/develop/background-work/services/fgs/service-types)
- [usb-serial-for-android](https://github.com/mik3y/usb-serial-for-android/tree/v3.9.0)
