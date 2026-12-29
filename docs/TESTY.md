# Testy Panelu Y

## 2.1 beta 1 · Android 9 i 10

- Na obu emulatorach Panel Y wrócił z pulpitu do widoku AA po odliczaniu. Na Androidzie 10 sprawdzono działanie po nadaniu zgody na wyświetlanie nad innymi aplikacjami.
- Na obu systemach podłączenie zasilania uruchomiło tryb AA, a odłączenie zakończyło sesję. Na Androidzie 9 sprawdzono też aktualizację z 2.0 r2, przełączanie kafelkiem, oczekiwanie na odblokowanie oraz zachowanie sesji ręcznej po odłączeniu kabla.
- Próby wykonano z aplikacją kontrolną symulującą zniknięcie ekranu przy łączeniu. Nie obejmowały konta Yanosika, GPS ani ostrzeżeń na telefonie. Test na Androidzie 16 przerwał restart systemu emulatora przed instalacją.

## 2.0 r2 · Android 9

- Po odinstalowaniu starego Panelu nowy APK zainstalował się poprawnie. Próba instalacji na wersji 2.0 zwróciła `INSTALL_FAILED_UPDATE_INCOMPATIBLE` z powodu innego podpisu.
- Porównanie APK z wydaniem 2.0 potwierdziło identyczny kod `classes.dex`, ikony i uprawnienia. W zasobach zmieniła się tylko nazwa autora, w manifeście tylko numer kompilacji. Sprawdzono podpis v3 i sumę SHA-256 zainstalowanego APK.
- Okno powitalne pokazuje pełny podpis „Ojciec Gryzoniusz” w jednym wierszu. Sprawdzono przejście do panelu i wybór niebieskiego motywu.
- Przycisk pierwszego uruchomienia otworzył widok AA w aplikacji kontrolnej. Dwa kolejne dotknięcia kafelka przywróciły zwykły widok i ponownie otworzyły AA.
- Zrzuty ekranu pochodzą z emulatora Androida 9 (API 28, x86, 432 × 960). Podczas rozruchu emulatora wystąpiły opóźnienia systemowego interfejsu. Aplikacja kontrolna zastępowała Yanosika. Test nie obejmował konta, GPS ani ostrzeżeń na telefonie.

## Wcześniejsze testy wersji 2.0

Testy wykonywano na emulatorze Androida 9 (API 28, x86_64). To nie jest pomiar na fizycznej Xperii. W zestawie testowym użyto najpierw osobnej aplikacji kontrolnej, która wymaga wstępnego uruchomienia, a po związaniu usługi zamyka swoje okna. Pozwala to odróżnić zwykły start od otwarcia widoku AA, niezależnie od sieci i licencji.

### Instalacja i uruchomienie

- Zweryfikowano podpis APK w schemacie v3. Certyfikat jest ten sam co w Panelu Y 1.1. Android przyjął aktualizację bez usuwania danych. Zachował kafelek i zgodę dla tej samej wersji aplikacji kontrolnej.
- W wersji 1.1 próba startu z wyłączoną aplikacją kontrolną kończyła się stanem `BOUND=true READY=false` i wynikiem `FAIL_COLD`.
- Po aktualizacji do 2.0, przy domyślnych 8 sekundach i jednym dotknięciu kafelka, kolejność zdarzeń to `SCREEN=NORMAL`, `READY`, `BOUND=true READY=true`, `SCREEN=AA`. Przy wyłączonej opcji ciszy ustawienie systemowe nie zmieniło się.
- Okno o projekcie wyświetliło się po otwarciu z ikony. Użycie kafelka nie otworzyło tego okna. Po zaznaczeniu „Nie pokazuj ponownie” i ponownym uruchomieniu procesu od razu pojawił się panel sterowania.

### Dźwięk i kolory

- Na emulatorze udzielono dostępu do trybu „Nie przeszkadzać”. Samo zaznaczenie opcji nie włączyło wyciszenia. Android zgłosił tryb pełnej ciszy dopiero przy otwartym widoku AA. Dla strumienia multimediów widoczny był stan `Muted: true`.
- Po ponownym dotknięciu kafelka aplikacja kontrolna pokazała zwykły widok. System wrócił do `ZEN_MODE_OFF`, multimedia do `Muted: false`. Przypadku nałożenia się kilku harmonogramów ciszy nie sprawdzano.
- Przełączono motywy żółty, niebieski oraz zielony. Na emulatorze nie było dostępnej palety tapety, więc po włączeniu dynamicznych kolorów aplikacja pokazała informację o zachowaniu ręcznego koloru. Pobieranie rzeczywistej palety i systemowych kolorów Androida 12+ pozostaje do sprawdzenia.

### Próba z Yanosikiem 26.11.1

Zainstalowano oryginalnie podpisany wariant dla API 28 z bibliotekami x86_64. Kod czterech plików DEX był identyczny jak w wariancie tej wersji dla Androida 12L. Emulator działał bez sieci, usługi licencjonowania Google Play i skonfigurowanego konta Yanosika.

Po włączeniu z Panelu Y system zarejestrował start zwykłej aktywności, połączenie z `AutoService`, ponowne otwarcie Yanosika i próbę uruchomienia `MainReportActivity`. Wystąpiły również ekran licencji oraz zawieszenie usługi pomiarowej Google w procesie Yanosika.

W osobnej próbie po zatrzymaniu obu procesów jedno dotknięcie kafelka otworzyło Yanosika i związało usługę. Ekran licencji przerwał próbę, a proces Yanosika się zakończył. Nie potwierdzono poprawnego wyświetlenia docelowego ekranu po zimnym starcie na rzeczywistym telefonie, działania GPS ani odbioru ostrzeżeń. Wynik z aplikacją kontrolną nie rozstrzyga tych kwestii.

### Jak powtórzyć test na telefonie

1. Na postoju bez podłączonego Android Auto skonfiguruj Yanosika z Google Play i sprawdź pozycję. W Panelu Y wyłącz wyciszenie.
2. Zakończ Yanosika. Dotknij raz kafelka i sprawdź, czy po zwykłym widoku pojawi się ekran zgłoszeń. Jeśli widać tylko mapę, zwiększ opóźnienie do 12–16 sekund i ponów próbę.
3. Sprawdź komunikaty i ponownie dotknij kafelka. Sprawdź powrót do zwykłego widoku.
4. Opcjonalnie przyznaj Panelowi dostęp do trybu „Nie przeszkadzać”. Powtórz próbę z wyciszeniem i sprawdź, czy po rozłączeniu wrócił poprzedni stan dźwięku.
