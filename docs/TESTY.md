# Panel Y 2.2 beta 1 · Testy

W emulatorze Yanosika zastąpiła prosta aplikacja testowa, która udostępnia usługę nawigacji, przechodzi na pulpit przy połączeniu i rejestruje ponowne otwarcie widoku AA. W paczce jest tylko Panel Y.

## Wyniki

| Próba | Wynik |
| --- | --- |
| Podpis i instalacja | Podpis APK zgodny z 2.1 beta 1. Aktualizacja na Androidzie 9 zachowała wybór dotyczący opisu powitalnego. |
| Automatyka na Androidzie 9 | Podłączenie zasilania otworzyło aplikację testową, po odliczaniu Panel przywrócił ją z pulpitu w trybie AA. |
| Ekran | Autoobrót zmienił się z 0 na 1, jasność ze 102 na 191 w skali systemowej. Po zakończeniu sesji wróciły 0 i 102. |
| Krótka przerwa | Przy opóźnieniu 16 s powrót zasilania przed końcem odliczania zachował to samo połączenie. Po upływie 16 s bez zasilania usługa rozłączyła się. |
| Start ręczny | Gdy automatyka i wymuszone zatrzymanie były włączone, odłączenie ładowarki nie zakończyło sesji rozpoczętej ręcznie. Przycisk powrotu przywrócił widok zwykły. |
| Bluetooth bez urządzenia | Przy braku sparowanego urządzenia Panel pokazał wskazówki i zachował dotychczasową regułę. |
| Shizuku | Oryginalny menedżer na Androidzie 9, uruchomiony przez ADB. Po wyrażeniu zgody i pełnym odliczaniu Android potwierdził zatrzymanie aplikacji testowej. |
| Wygląd | Ukryty wzór po odblokowaniu jest widoczny w panelu i ustawieniach. Sprawdzono zmianę koloru z żółtego na niebieski. |
| Wydania | Wczytano odpowiedź publicznego API GitHuba w środowisku Androida. Odczytane wersje to v2.0-r2 w kanale stabilnym i v2.1-beta1 z betami. |
| Reguły | 3070 asercji obejmujących m.in. oba kierunki harmonogramu dla każdej minuty doby, kombinacje zasilania i Bluetooth, progi jasności oraz sortowanie wersji. |

## Ograniczenia środowiska

Testy funkcjonalne wykonano na Androidzie 9. W dodatkowym emulatorze Androida 10 usługi systemowe wielokrotnie przestawały odpowiadać już przy uruchamianiu systemu. Test pełnego przełączenia na tej wersji Androida pozostaje niepotwierdzony.

## Do sprawdzenia na postoju

- [ ] Sprawdź najpierw przełączenie w obie strony z właściwą wersją Yanosika. Sprawdź osobno widok, GPS i dźwięk.
- [ ] Ustaw obrót odwrotnie niż w telefonie. Włącz i wyłącz sesję. Sprawdź też zmianę jasności o wybranej godzinie.
- [ ] Sparuj radio i wybierz je w Panelu Y. Sprawdź kolejno sam Bluetooth, oba warunki w różnej kolejności i krótką utratę połączenia.
- [ ] Opcjonalnie sprawdź wymuszone zatrzymanie przez Shevery. Testuj bez aktywnej trasy.

Nie testowano połączeń z fizycznym radiem, pomiaru światła na telefonie, Shevery ani rzeczywistej nawigacji. Odczyt danych z adapterów OBD2 zaplanowano na wersję 3.0.
