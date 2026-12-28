<p align="center">
  <img src="docs/logo-panel-y.png" width="144" alt="Logo Panelu Y – litera Y w kształcie drogi pod tarczą prędkościomierza">
</p>

<h1 align="center">Panel Y</h1>
<p align="center"><strong>Widok zgłoszeń Yanosika na telefonie z Androidem</strong></p>

Masz w szufladzie drugi telefon? Panel Y pozwala wykorzystać go w samochodzie jako osobny ekran do zgłaszania zagrożeń na drodze. Po konfiguracji wystarczy dotknąć kafelka **Yanosik AA** w szybkich ustawieniach Androida. Drugie dotknięcie przywraca zwykły widok aplikacji.

Projekt powstał z myślą o kierowcach, którzy chcą korzystać z telefonu w roli osobnego panelu, podobnie jak z urządzenia **YANBOX**. Panel Y zastępuje w tym zastosowaniu część funkcji urządzenia. Za lokalizację, zgłoszenia i ostrzeżenia nadal odpowiada oficjalna aplikacja Yanosik. Nie trzeba podłączać radia, uruchamiać projekcji Android Auto ani mieć roota.

<p align="center">
  <a href="https://github.com/FroggySHV/Panel-Y---Alternative-for-Yanbox/raw/refs/heads/main/wydania/v2.0/Panel-Y-2.0.apk"><strong>Pobierz Panel Y 2.0 na Androida</strong></a> ·
  <a href="CHANGELOG.md">Historia zmian</a> ·
  <a href="docs/TESTY.md">Wyniki testów</a>
</p>

<p align="center">
  <img src="docs/Panel.png" width="230" alt="Główny ekran Panelu Y">
  <img src="docs/Motywy.png" width="230" alt="Ustawienia kolorów">
  <img src="docs/O-projekcie.png" width="230" alt="Okno informacji o projekcie">
</p>

## Instalacja i pierwszy test

1. Na postoju odłącz Android Auto, zakończ nawigację i wyłącz wcześniejszą sesję Panelu. Przełączenie widoku może przerwać trasę i ostrzeżenia.
2. Zainstaluj oficjalnego Yanosika zgodnego z telefonem. Przejdź pierwszą konfigurację, zaakceptuj wymagane zgody i sprawdź pozycję GPS. Potem możesz zamknąć aplikację.
3. Zainstaluj plik APK Panelu Y 2.0. Wersję 1.1 z tym samym podpisem możesz zaktualizować w miejscu. Zachowaj dane Yanosika.
4. Otwórz Panel Y. W oknie o projekcie możesz zaznaczyć **Nie pokazuj ponownie**. Następnie wybierz **Przejdź do panelu** i zatwierdź włączenie widoku AA. Dla każdej nowej wersji Yanosika potwierdzenie jest wymagane ponownie.
5. Dwukrotnie rozwiń szybkie ustawienia i w edycji przeciągnij kafelek **Yanosik AA**. Na Androidzie 13 lub nowszym możesz też użyć przycisku w aplikacji.
6. Sprawdź najpierw działanie z wyłączonym wyciszeniem. Zamknij Yanosika, dotknij kafelka raz i zaczekaj. W trakcie przełączenia zwykły ekran może na chwilę zniknąć. Sprawdź widok zgłoszeń, GPS oraz dźwięk. Kafelek wskazuje wyłącznie stan połączenia z usługą.

## Ustawienia

**Czas na start Yanosika** wynosi początkowo 8 sekund. Przy wolnym rozruchu spróbuj 12 lub 16 sekund. Suwak pozwala wybrać od 0 do 24 sekund co 2 sekundy. Wartość 0 zachowuje działanie znane z wersji 1.1, w której aplikacja nawigacyjna powinna już działać. Uruchomienie wymaga odblokowanego telefonu. Jeśli przejdziesz do innej aplikacji i Panel nie wróci na ekran, dotknij jego powiadomienia, by dokończyć start.

**Wycisz telefon** jest domyślnie wyłączone. Aby użyć tej opcji, pozwól Panelowi Y zarządzać trybem „Nie przeszkadzać” w ustawieniach Androida. Po połączeniu Panel dodaje własną regułę ciszy na tym telefonie. Może ona wyciszyć multimedia, dzwonek, alarmy, wibracje i ostrzeżenia Yanosika. Dźwięk trwających rozmów telefonicznych pozostaje dostępny. Po zakończeniu Panel usuwa swoją regułę, pozostawiając inne reguły i pozycje suwaków głośności bez zmian. Jeśli wyłączysz aplikację siłowo, otwórz Panel ponownie i sprawdź regułę „Panel Y · jazda” w ustawieniach telefonu.

**Kolory dynamiczne** korzystają z palety Androida od wersji 12, a na systemach 9–11 z kolorów tapety udostępnianych przez Androida. Jeżeli system nie poda palety, Panel użyje wybranego koloru. Wybór żółtego, niebieskiego lub zielonego wyłącza automatykę. Kolor dotyczy Panelu Y. Wygląd systemowego kafelka kontroluje telefon.

**Pokaż opis przy starcie** przywraca okno powitalne. Przycisk **O projekcie i wsparciu** otwiera je na żądanie. Kafelek pomija okno. Wersja 2.0 nie pobiera pieniędzy. Link do PayPala pozostaje nieaktywny.

## Działanie i ograniczenia

Panel otwiera zwykłą aktywność startową Yanosika, odczekuje ustawiony czas i przez `bindService` łączy się z udostępnioną usługą `CarAppService`. W wersji Yanosika 26.11.1 utworzenie usługi zamyka jego wcześniejsze okna. Gdy Panel wraca na pierwszy plan i otrzyma potwierdzenie połączenia, ponownie otwiera Yanosika. To Yanosik wybiera ekran. Panel nie odczytuje obrazu ekranu ani gotowości GPS.

Panel nie używa roota ani Shizuku, nie żąda uprawnień do internetu lub lokalizacji i nie przesyła obrazu na radio. Nie zawiera kodu, zasobów ani instalatora Yanosika. Nie uruchamiaj go jednocześnie z rzeczywistym Android Auto. Wykrywanie projekcji zależy od telefonu. Aktualizacja Yanosika może zmienić zachowanie tego nieoficjalnego rozwiązania.

Aby rozłączyć i otworzyć zwykły widok, użyj kafelka albo przycisku w Panelu Y. **Rozłącz** w powiadomieniu kończy połączenie bez otwierania Yanosika.

## Budowanie

Projekt Java, minSdk 28, compileSdk i targetSdk 35, Android Gradle Plugin 8.7.3. Użyj Android Studio lub Gradle 8.9 z JDK 17 i Android SDK 35. Z katalogu projektu wykonaj `gradle assembleDebug`. Instalator trafi do `build/outputs/apk/debug/`. Własna kompilacja ma inny podpis i nie zastąpi dostarczonego APK bez odinstalowania Panelu. Repozytorium nie zawiera prywatnego klucza.

## Projekt fanowski i wsparcie Yanosika

**Panel Y jest niezależnym projektem fanowskim.** Nie jest oficjalnym produktem firmy Neptis ani częścią aplikacji Yanosik. Nazwy Yanosik i YANBOX należą do ich właścicieli.

Jeśli korzystasz z Yanosika i masz taką możliwość, zachęcam Cię do wspierania jego twórców. Nawet jeśli nie planujesz zakupu urządzenia YANBOX, możesz rozważyć [wykupienie subskrypcji bez reklam w aplikacji Yanosik](https://yanosik.pl/blog/yanosik-bez-reklam-tak-to-mozliwe-i84i01adwdwy8i0zgu4xhol9). To dzięki Yanosikowi możemy nawzajem ostrzegać się o zagrożeniach na drodze. Warto wspierać zespół, który rozwija to narzędzie.

Dziękuję każdemu, kto zgłasza zagrożenia i pomaga innym kierowcom.

**FroggySHV**
