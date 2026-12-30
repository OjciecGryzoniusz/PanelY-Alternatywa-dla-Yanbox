# Połączenia

Do odczytu potrzebny jest interfejs zgodny z poleceniami tekstowymi ELM327. Panel Y nie przełącza sieci całego telefonu. TCP łączy się wyłącznie ze wskazanym lokalnym adresem IPv4.

- Classic korzysta z RFCOMM SPP. Najpierw sparuj adapter w Androidzie.
- BLE korzysta z GATT. Wykrywa parę zapisu i powiadomień w tej samej usłudze, w tym popularne UART. Gdy para jest niejednoznaczna, podaj UUID z dokumentacji adaptera.
- USB wymaga hosta OTG i zgody na urządzenie. Biblioteka [usb-serial-for-android 3.9.0](https://github.com/mik3y/usb-serial-for-android/tree/v3.9.0) jest dołączona w źródłach w src/com/hoho. Zachowano licencję MIT w res/raw/usb_serial_license.txt. W kopii usunięto adnotację kompilacyjną IntDef i wyłączono bloki BuildConfig.DEBUG. Dostępne sterowniki obejmują CDC ACM, FTDI, CP210x, PL2303 i CH34x.
- STN jest rozpoznawany poprzez STI. Komunikacja wymaga trybu kompatybilnego z ELM.
- Weryfikacja sprzętowa wszystkich transportów i szybkości USB pozostaje do wykonania. Logi i sesje pozostają w pamięci aplikacji aż do usunięcia lub odinstalowania.
## Protokoły

| Ustawienie ATSP | Tryb adaptera |
|---|---|
| 0 | wyszukiwanie automatyczne |
| 1 | SAE J1850 PWM |
| 2 | SAE J1850 VPW |
| 3 | ISO 9141-2 |
| 4 | ISO 14230-4 KWP2000, inicjalizacja 5 baud |
| 5 | ISO 14230-4 KWP2000, inicjalizacja szybka |
| 6 | ISO 15765-4 CAN 11 bitów, 500 kbit/s |
| 7 | ISO 15765-4 CAN 29 bitów, 500 kbit/s |
| 8 | ISO 15765-4 CAN 11 bitów, 250 kbit/s |
| 9 | ISO 15765-4 CAN 29 bitów, 250 kbit/s |

Warstwa fizyczna zależy od interfejsu. Program przesyła polecenia ASCII i czeka na znak gotowości. Reset ATZ poprzedza ustawienie echa i formatu, identyfikację ATI i STI, włączenie nagłówków ATH1, próbę konfiguracji formatowania i kontroli przepływu CAN, czasu adaptacyjnego oraz wybór ATSP. Następują odczyt 0100, ATDP, ATDPN, kolejne maski co 32 i identyfikacja VIN. Lista wsparcia jest przechowywana w RAM dla połączenia, oddzielnie dla każdego identyfikatora. Po ponownym połączeniu następuje ponowna identyfikacja. Niezależnie od ustawienia timeoutu inicjalizacja ma dłuższy limit.

CAN obsługuje nagłówki 11- i 29-bitowe, scalanie fragmentów ISO-TP według ECU, numerowane odpowiedzi ELM oraz ograniczony UDS z 19 i 22. Przed przyjęciem odpowiedzi sprawdzane są usługa, PID lub DID, długość i kolejność fragmentów. Po ręcznie adresowanym zapytaniu UDS przywracany jest funkcjonalny nagłówek CAN. J1850 i ISO/KWP korzystają z identyfikacji według nagłówka i obsługi linii przez adapter. Niestandardowe nagłówki, warianty bez sum kontrolnych lub niepełne klony ELM mogą nie działać. Brak obsługi surowego SocketCAN, DoIP, J1939, protokołu HDS, odblokowywania bram i programowania.

## Częstotliwość

Jeden wątek obsługuje kolejkę. Domyślna przerwa wynosi 120 ms, zakres 30–5000 ms, timeout 500–15000 ms. Do czynników wydłużających odstęp należą czas odpowiedzi i tryb tła. W widoku danych na żywo do czterech zapytań priorytetowych przypada jedno mniej pilne. Odczyty z jednego PID są rozdzielane na kilka pól bez powtarzania zapytania. Po braku danych pole znika z bieżących odczytów, a zapytanie trafia na 15 sekund przerwy. Wybrane parametry pulpitu, aktywnego wykresu, rejestratora, ostrzeżeń i ekranu głównego mają priorytet.

Po zerwaniu transportu lub utracie ECU i przy włączonym ponawianiu przerwa rośnie od 2 do 30 sekund. Oczekujące żądania są usuwane, w tym potwierdzenie kasowania. Błędy konfiguracji i brak zgody mogą wymagać ręcznej ponownej konfiguracji.
