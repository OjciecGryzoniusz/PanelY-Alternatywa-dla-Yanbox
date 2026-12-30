# Panel Y 3.0 alpha 1 · wyniki testów

Stan na 29 grudnia 2026 r. Weryfikacja obejmuje komputer, programowy emulator Androida 9 x86 bez przyspieszenia KVM oraz symulator ELM327 i dwóch ECU podłączony przez lokalny TCP. Nie podłączano adaptera sprzętowego, auta ani prawdziwego Yanosika.

## Wyniki

| Obszar | Co sprawdzono | Wynik |
|---|---|---|
| Logika Panelu Y | Dotychczasowy RulesTest, w tym warunki automatyki, opóźnienie, porównanie wersji i logika ekranu | 3070 asercji zaliczonych |
| Protokół i transport | ObdTest z serwerem TCP, reset, identyfikacja, maski, ISO-TP, KWP/ISO, obliczenia, odczyt VIN, napięcia, DTC, Freeze Frame, Mode 06 i UDS, błędy CAN, utrata łącza, timeout i powrót | 131 asercji zaliczonych |
| Walidacja danych | MoreObdTest, zbyt krótki bufor dla każdego dekodera, bity dostępności, wybrane skale i wartości, dwie przeplatane transmisje, błędna suma kontrolna, filtry komend i blokady kasowania | 365 asercji zaliczonych |
| Aplikacja w Androidzie | Osobny pakiet testowy z kodem aplikacji. Profil Honda, wybór VIN, izolacja historii, SQLite, pola CSV i JSON, nagłówek lub długość PDF, usuwanie, otwarcie ekranów, foreground service, ELM, automatyczny zapis, znacznik, DTC, tło, zerwanie TCP i ponowne połączenie, zamknięcie zapisu i usługi | 35 sprawdzeń zaliczonych |
| Instalacja | Zainstalowano podpisaną 2.2 beta 1 i uruchomiono aktualizację do wersji 3.0 alpha 1 w tym samym pakiecie. Android PackageManager potwierdził zachowanie danych i nazwę nowej wersji. Wcześniejsze preferencje są oddzielone od magazynu ustawień OBD. | Powodzenie na API 28. Nie weryfikowano migracji każdej kombinacji ustawień AA. |
| Wyświetlanie | Zrzuty rzeczywistej karty Panelu Y i ekranu Dane OBD2 po otwarciu z aplikacji bez Yanosika. Powtórzono obrót do poziomu i z powrotem. | Ekran dostępny w pionie 432×960 i w poziomie 960×432. Próba bez aktywnego adaptera. |
| Kompilacja | AAPT2, AIDL, javac, D8, zipalign, apksigner, android.jar API 35. Te same zależności Shizuku, minSdk 28. | APK zbudowany, podpis i zgodność certyfikatu z 2.2 sprawdzone. Nie wykonano synchronizacji projektu w Android Studio. |
| Przygotowanie Git | Lokalna gałąź oparta na commicie 581c19a. Porównanie drzew Git, import przyrostowej paczki do osobnej kopii i próba fast-forward | Bez konfliktu z tą bazą. Próba integracji poprzedziła publikację wersji testowej. |

Liczby powyżej to wykonane asercje i sprawdzenia. Część pochodzi z pętli po polach lub wariantach, część obejmuje ponowne wykonanie próby po błędzie. Nie są to liczby odrębnych modeli samochodów, przypadków drogowych ani procent pokrycia. Wyliczono 496 sprawdzeń OBD na JVM. Testy granic tablic nie stanowią niezależnego potwierdzenia wszystkich współczynników.

Test kasowania na JVM wykorzystuje wbudowaną, sztuczną odpowiedź stacjonarnego ECU. Zweryfikowano brak komendy 04 podczas skanu, odmowę przy braku raportu, braku potwierdzenia, wygaśnięciu zgody, niepełnej ramce, brakującej prędkości i niezerowych obrotach. Po pozytywnym scenariuszu symulacja nie pozwoliła powtórzyć operacji bez nowego skanu. Nie sprawdzano kasowania na samochodzie.

W trakcie startu emulatora Android zgłaszał brak odpowiedzi **System UI** jeszcze przed otwarciem aplikacji. Zdarzenie powtórzyło się przy zmianach stanu emulatora. Po wznowieniu interfejsu przeprowadzono ponowną próbę obrotu z widoczną kartą OBD. Nie wykorzystano czasu reakcji programowej emulacji do oceny wydajności na radiu RK3326. Kompilator zgłosił ostrzeżenia dotyczące brakujących adnotacji AndroidX w ręcznym zestawie zależności oraz przestarzałych wywołań zgodności Androida.

## Powtarzanie

Z katalogu projektu uruchom `sh tests/run.sh` w środowisku z JDK 17 i Pythonem 3. Skrypt tworzy katalog tymczasowy, uruchamia serwer tylko na pętli lokalnej i porównuje katalog PID z definicjami programu. Po zmianie dekoderów odtwórz listę poleceniem `UPDATE_PID=1 sh tests/run.sh`.

Na czystym emulatorze z uruchomionym ADB wykonaj testy instrumentacyjne. Użyj nieobfuskowanej kompilacji z jednym plikiem classes.dex i odpowiadających jej klas javac. Skrypt korzysta z narzędzi Android SDK 35, JDK, zip i unzip. Klucz tymczasowego pakietu jest generowany na czas budowania. Przy kolejnym uruchomieniu na tym samym emulatorze usuń tylko stary pakiet testowy pl.calisil.panel.obdtest. Do powtarzania testu nie potrzebujesz klucza wydania.

```bash
bash tests/android/build.sh /sciezka/aplikacja.apk /sciezka/klasy-javac /tmp/panel-test.apk
python3 -u tests/elm_sim.py 35000 --trace --stopped
```

W drugiej konsoli użyj tej samej instancji emulatora.

```bash
adb reverse tcp:35000 tcp:35000
adb install /tmp/panel-test.apk
adb shell am instrument -w pl.calisil.panel.obdtest/pl.calisil.panel.ObdAndroidTest
```

Wynik końcowy ma postać `result=OK 35`. Symulator i instrumentacja znajdują się wyłącznie w katalogu tests, poza gotowym APK. Wersja ze znacznikiem --stopped ustawia pierwszy sterownik w stanie spoczynku. Drugi odpowiada niezerowymi obrotami do sprawdzania rozbieżności.

## Co pozostaje do sprawdzenia

- Bluetooth SPP i BLE na fizycznych urządzeniach, skanowanie, odrzucenie uprawnień, dobór UUID i zerwanie w trakcie transmisji.
- Trasa gniazda do sieci adaptera Wi-Fi, współistnienie z projekcją bezprzewodową. USB OTG, zgody po ponownym podłączeniu, zasilanie i dobór prędkości.
- Odpowiedzi ELM327, klonów i STN na CAN 11/29, ISO 9141, KWP i J1850. Sprawdzenie odczytów i jednostek względem niezależnego urządzenia.
- Civic VIII R18A2 na benzynie i LPG. Porównanie banków, MAF, temperatur, napięcia, korekt mieszanki, statusów i odczytów z kilku sterowników. Weryfikacja VIN, dokładności szacunków oraz różnic w wariantach ECU.
- Testy trybu 04 wyłącznie w kontrolowanych warunkach serwisowych, po archiwizacji oraz przy uzasadnionej potrzebie. Nie kasuj kodów w sprawnym pojeździe dla samej próby.
- Zachowanie na RK3326 z Androidem 10 po uśpieniu, odcięciu zasilania i ponownym starcie. Obciążenie procesora, RAM, pobór prądu, długie sesje i rozmiar bazy.
- Fizyczna Xperia I4113, składany Galaxy, Android 12–16 i przyznawanie uprawnień w nowych wersjach. Jednoczesna aktywność Yanosika, Android Auto, Open Headunit, ładowarki, Shizuku i usług Panelu.
- Pełna próba ręczna edytora, skalowania gestami, odtwarzania długich sesji, dialogów uprawnień, powiadomień i ekranu wyboru docelowej aplikacji do udostępniania. W testach programowych zweryfikowano tworzenie danych do eksportu. Nie sprawdzono każdego zewnętrznego odbiorcy.
