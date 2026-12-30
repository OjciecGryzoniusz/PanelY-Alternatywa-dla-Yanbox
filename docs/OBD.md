# Panel Y 3.0 alpha 1 · Dane OBD2

Wymagany jest Android 9 lub nowszy i interfejs rozumiejący komendy ELM327. Diagnostyka działa lokalnie i niezależnie od widoku AA. Do samego OBD nie potrzeba konta, Yanosika, Google Play, roota ani Shizuku.

## Pierwsze połączenie

1. Na postoju podłącz adapter do gniazda diagnostycznego i włącz zapłon. Zakończ połączenie z adapterem w innej aplikacji.
2. Otwórz **Panel Y → Dane OBD2 → Ustawienia → Samochód**. Wybierz profil lub dodaj własny. Dla Hondy dostępny jest **Civic VIII · R18A2 + LPG**. Wpisz swój rocznik i VIN, jeśli chcesz wybierać auto automatycznie.
3. Wybierz **Adapter i połączenie → Wybierz adapter**. Przy pierwszej próbie pozostaw **Automatyczny** w ustawieniach protokołu.
4. Naciśnij **Połącz**. W **Diagnostyce** sprawdź wersję ELM, wykryty protokół, sterowniki, czas odpowiedzi oraz stan testu. W razie braku odpowiedzi sprawdź zapłon, dostęp Androida i adres urządzenia.
5. Otwórz **Pulpit** lub **Dane na żywo**. Zmieniaj układ na postoju. Znak — oznacza brak świeżego odczytu. Symbol ≈ oznacza szacunek.

| Połączenie | Konfiguracja |
|---|---|
| Bluetooth Classic | Sparuj adapter w ustawieniach Androida. Wybierz go z listy albo wpisz adres. Wymaga profilu szeregowego SPP. |
| Bluetooth LE | Wybierz urządzenie ze skanowania. W razie niejednoznacznych usług podaj pełne UUID zapisu i powiadomień z dokumentacji adaptera. |
| Wi-Fi | Połącz Androida z siecią adaptera. Wpisz prywatny adres IPv4 i port TCP zgodnie z instrukcją interfejsu. Panel nie zmienia domyślnej sieci systemu. Adres 127.0.0.1 jest przeznaczony do testów i oznaczany jako TEST. |
| USB OTG | Wybierz wykryty konwerter szeregowy. Ustaw prędkość, zwykle 38400 lub 115200 według instrukcji urządzenia, i indeks portu, zwykle 0. Zezwól Androidowi na dostęp i wybierz **Połącz**. Po odłączeniu Android może ponownie poprosić o dostęp. |

Android 9–11 wymaga zgody na lokalizację do wyszukiwania urządzeń. System może też wymagać włączonej lokalizacji. Dla telefonów od Androida 12 nadaj dostęp do urządzeń w pobliżu. Dla widocznych ostrzeżeń w tle włącz powiadomienia Panelu Y. Radio musi udostępniać aplikacjom odpowiedni interfejs Bluetooth lub USB. Wi-Fi wykorzystywane do projekcji i sieć adaptera mogą wymagać tego samego modułu radiowego.

## Pulpit i pomiary

<p>
  <img src="OBD-pion.png" width="160" alt="Pulpit przed połączeniem, ekran pionowy">
  <img src="OBD-poziom.png" width="460" alt="Pulpit po obrocie ekranu do poziomu">
</p>


- Użyj nazwy pulpitu, aby wybrać, utworzyć lub zresetować układ. **+ Wskaźniki** dodaje lub usuwa pozycje. Dotknij karty, żeby ustalić kolejność, rozmiar i rodzaj wskaźnika. Kolory i progi są wspólne dla danego parametru w profilu auta. Włącz ostrzeżenia w ustawieniach.
- **Dane na żywo** pokazują zgłoszone pola i szacunki. Parametry bez potwierdzonego dekodera można odczytać w postaci szesnastkowej. Jeśli kilka ECU odpowie na ten sam PID, wskaźnik wybiera poprawną odpowiedź o najniższym uporządkowanym identyfikatorze i pokazuje jego źródło. **Diagnostyka → Odczytaj PID lub DID** wyświetla wszystkie odpowiedzi, np. dla 010C.
- **Wykresy** porównują do ośmiu parametrów we wspólnym czasie. Każda linia ma własne minimum i maksimum. Wartości odczytuj z legendy. Przesuwaj palcem i zmieniaj skalę gestem lub przyciskami. **Teraz** wraca do ostatniej minuty. Bufor obejmuje do 240 próbek na pole. Pełny przebieg zapisuje rejestrator.
- **Dane pojazdu** udostępniają profil, VIN, maski PID poszczególnych ECU, identyfikatory kalibracji, CVN i odczyty trybu 09. Automatyczny wybór po VIN działa, gdy połączenie z adapterem zostało już nawiązane.
- **Ustawienia OBD → Adres UDS i własne PID-y** obsługują dodatkowe odczyty 01 i 22. Podaj identyfikator, położenie, długość 1–4 bajtów, znak, mnożnik i przesunięcie ze specyfikacji. Dodaj pole do pulpitu, wykresu lub zapisu. Brak interpretera dowolnych skryptów.

## Diagnostyka i DTC

1. W **Diagnostyce** sprawdź monitory, lampkę MIL i wyniki testów pokładowych Mode 06. Mode 06 prezentuje surową wartość, minimum, maksimum i identyfikator skali. Dziennik obejmuje do 60 ostatnich komend i odpowiedzi, może zawierać VIN.
2. W **Błędach DTC** wybierz **Skanuj błędy**. Otrzymasz kody zapisane, oczekujące i permanentne oraz dostępną ramkę 0. Brak odpowiedzi ECU nie świadczy o braku błędów. Raport znajdziesz w **Historii**. Możesz zaznaczyć fragment lub skopiować całość.
3. Opcjonalne odczyty **UDS** wymagają CAN. Wpisuj wyłącznie adres diagnostyczny potwierdzony dla konkretnego sterownika. Nie ma automatycznego rozpoznawania roli modułów ABS, SRS, EPS, BCM ani profilu fabrycznego HDS. Nie ma testów wykonawczych, kodowania ani zmiany adaptacji.
4. **Kasuj DTC** to odrębna, nieodwracalna operacja trybu 04. Dotyczy odpowiadających sterowników emisji. Może usunąć informacje potrzebne do diagnozy i zresetować gotowość monitorów. Po potwierdzeniu program ponownie skanuje i zapisuje lokalny raport. Wymaga widocznej aplikacji, odpowiedzi z zerową prędkością i zerowymi obrotami. W razie błędu nie powtarza kasowania. Sprawdź wynik nowym skanem. Operacja nie usuwa przyczyny usterki. Nie zakładaj usunięcia kodów permanentnych.

## Sesje, automatyka i prywatność

W **Rejestratorze** wybierz parametry i rozpocznij zapis. Dodawaj znaczniki podczas postoju, np. „benzyna” i „LPG”. Po zakończeniu przejdź do **Historii → Sesje**. Odtwarzacz pracuje porcjami po 500 próbek, pozwala zmieniać prędkość, linie i pozycję. Przy podglądzie długie przerwy są skracane do 5 s. Dokładne znaczniki czasu pozostają w pliku.

- **CSV** w UTF-8 z przecinkiem i **JSON** zawierają pełny zapis wraz z czasem UTC oraz czasem Unix w milisekundach, jednostką, źródłem ECU i znacznikiem oszacowania. Przy imporcie arkusza wybierz przecinek jako separator, a kropkę jako znak dziesiętny. **PDF** jest raportem opisowym lub statystycznym, obejmuje do 250 znaczników sesji.
- Wybierz zapis do pliku przez Androida lub udostępnienie. Udostępniany plik trafia do prywatnej pamięci podręcznej. Przy kolejnym udostępnianiu stare kopie starsze niż doba są usuwane. Raport może zawierać VIN. Sprawdź dane przed przekazaniem pliku. Usunięcie sesji w Panelu nie usuwa wcześniej wyeksportowanych kopii.
- **Ustawienia OBD → Automatyzacja** sterują czuwaniem, łączeniem z Panelu i po starcie AA, zakończeniem przy rozłączeniu AA, automatycznym nagrywaniem, wznawianiem i działaniem w tle. Domyślnie przełączniki są wyłączone. Aby nagrywać poza ekranem OBD i Panelu, włącz tło. Widok AA z opcją łączenia po jego starcie utrzymuje połączenie w czasie sesji. Zakończenie jazdy jest wykrywane po zakończeniu sesji AA, także przez istniejące reguły ładowarki i radia. Nie jest wyznaczane z samego spadku obrotów.
- Usługa OBD ma osobne powiadomienie i przycisk rozłączenia. Utrata połączenia kończy zapis. Po wznowieniu z opcją automatycznego zapisu powstaje nowa sesja. Próbki trafiają do SQLite partiami. Nagłe odcięcie zasilania może utracić ostatnią partię i pozostawić otwartą sesję.
- Na wolniejszym radiu zacznij od sześciu pól i odstępu 150–250 ms między zapytaniami. To propozycja ustawień do sprawdzenia na RK3326. Każdy PID czeka na odpowiedź poprzedniego, dlatego odstęp nie jest gwarantowaną częstotliwością dla pojedynczej pozycji.

## Honda i LPG

Profil R18A2 zawiera m.in. STFT i LTFT banku 1, MAF, MAP, IAT, napięcie ECU, obroty i EGR. Dla porównania przejazdów wybierz także prędkość, położenie przepustnicy i dostępną lambdę. W profilu z LPG obliczenia z MAF wymagają ręcznego uzupełnienia parametrów paliwa. Nie przyjmuj, że poziom benzyny ani dawka raportowana przez ECU silnika odpowiadają ilości LPG. Osobny sterownik instalacji gazowej nie jest wykrywany automatycznie.

[Protokoły i transporty](TRANSPORT.md) · [Katalog PID](PID.md) · [Porównanie](POROWNANIE.md) · [Testy](TESTY-OBD.md)
