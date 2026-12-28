<p align="center">
  <img src="docs/logo-panel-y.png" width="144" alt="Logo Panelu Y – litera Y w kształcie drogi pod tarczą prędkościomierza">
</p>

<h1 align="center">Panel Y</h1>
<p align="center"><strong>Widok zgłoszeń Yanosika na telefonie z Androidem</strong></p>

Masz w szufladzie drugi telefon? Panel Y pozwala wykorzystać go w samochodzie jako osobny ekran do zgłaszania zagrożeń na drodze. Po konfiguracji wystarczy dotknąć kafelka **Yanosik AA** w szybkich ustawieniach Androida. Drugie dotknięcie przywraca zwykły widok aplikacji.

Projekt powstał z myślą o kierowcach, którzy chcą korzystać z telefonu w roli osobnego panelu, podobnie jak z urządzenia **YANBOX**. Panel Y zastępuje w tym zastosowaniu część funkcji urządzenia. Za lokalizację, zgłoszenia i ostrzeżenia nadal odpowiada oficjalna aplikacja Yanosik. Nie trzeba podłączać radia, uruchamiać projekcji Android Auto ani mieć roota.

## Wersja 1.1

Przed dotknięciem kafelka uruchom Yanosika ręcznie i poczekaj na sygnał GPS. [Historia zmian](CHANGELOG.md) · [Testy](docs/TESTY.md)

## Pierwsze uruchomienie

1. Na postoju odłącz prawdziwe Android Auto. Zakończ nawigację. Przełączenie może zamknąć okna, zakończyć trasę i przerwać ostrzeżenia.
2. Otwórz oficjalnego Yanosika z Google Play. Przejdź konfigurację, przyznaj Yanosikowi lokalizację, zaczekaj na sygnał GPS i zostaw aplikację uruchomioną. Jeśli już działa, nie odinstalowuj jej.
3. Zainstaluj Panel Y 1.1. Otwórz Panel Y. Sprawdź wykrytą wersję i wybierz „Rozumiem, włącz widok AA”. Na Androidzie 13 lub nowszym możesz zezwolić na powiadomienia, by mieć pod ręką przycisk rozłączenia.
4. Sprawdź ekran telefonu, lokalizację i dźwięk. Aktywny kafelek potwierdza połączenie z usługą. Sam w sobie nie potwierdza właściwego widoku, pracy GPS, ostrzeżeń ani ich kompletności.
5. Dwukrotnie rozwiń szybkie ustawienia. Wybierz edycję (ołówek) i przeciągnij „Yanosik AA” do aktywnych kafelków. W nowszych wersjach możesz też użyć przycisku „Dodaj kafelek” w aplikacji.
6. Dotknij kafelka ponownie, by rozłączyć usługę i otworzyć Yanosika w zwykłym trybie. Po zmianie wersji aplikacji potwierdź ostrzeżenie jeszcze raz.

## Co się dzieje w tle

Panel korzysta z publicznie udostępnionej usługi CarAppService w pakiecie pl.neptis.yanosik.mobi.android. W sprawdzonej wersji 26.11.1 utworzenie AutoService ustawia stan wewnętrzny, który odczytuje LauncherActivity. Po otrzymaniu połączenia Panel otwiera aplikację przez jej standardową ikonę. Yanosik sam wybiera ekran. Panel nie wysyła żądań do interfejsu sterowania hostem, nie uruchamia sesji projekcji i nie tworzy ekranu wirtualnego. W trakcie pracy utrzymuje powiązanie z usługą i wyświetla powiadomienie. Nie rejestruje trasy, nie budzi telefonu cyklicznie i nie wymaga roota, Shizuku, dostępu do GPS, powiadomień innych aplikacji ani internetu.

To zachowanie Yanosika może się zmienić. Zwykła sesja Android Auto wykonuje dodatkowe czynności, w tym obsługę uruchamiania usług. Dlatego przed włączeniem trybu uruchom Yanosika normalnie. Korzystaj ze zwykłego widoku, jeśli GPS lub ostrzeżenia nie działają. Przy wykryciu aktywnej projekcji AndroidX dodatek rezygnuje z włączania, ale nie każdy telefon udostępnia taki stan. Nie podłączaj równocześnie prawdziwego AA.

## Powrót i diagnostyka

- Wybierz ponownie kafelek lub „Wróć do zwykłego widoku” w Panelu Y. Akcja „Rozłącz” w powiadomieniu tylko kończy połączenie. Po niej otwórz Yanosika samodzielnie.
- Jeśli ekran się nie zmienił, zamknij tryb, włącz Yanosika normalnie, poczekaj na pozycję i spróbuj ponownie. Nie usuwaj danych aplikacji.
- Jeśli pojawi się błąd, zanotuj wersję Androida, numer Yanosika i nazwę usługi wyświetloną na dole Panelu. Podaj, czy kafelek jest aktywny i jaki widok się otworzył. Nie przesyłaj danych konta ani lokalizacji.
- Zatrzymanie procesu przez system rozłącza usługę. Panel nie wznawia trybu po restarcie i nie ma automatycznego startu. Aby usunąć dodatek, wyłącz tryb i odinstaluj tylko Panel Y.

## Kod źródłowy

Projekt w Javie, bez dodatkowych bibliotek aplikacji. Android SDK 35, minSdk 28. Aby zbudować własną wersję, otwórz katalog projektu w Android Studio z JDK 17 i Gradle 8.9 lub uruchom w nim `gradle assembleDebug`. Klucza podpisującego nie ma w archiwum. Własny podpis nie pozwoli na aktualizację gotowego APK w miejscu.

## Projekt fanowski i wsparcie Yanosika

**Panel Y jest niezależnym projektem fanowskim.** Nie jest oficjalnym produktem firmy Neptis ani częścią aplikacji Yanosik. Nazwy Yanosik i YANBOX należą do ich właścicieli.

Jeśli korzystasz z Yanosika i masz taką możliwość, zachęcam Cię do wspierania jego twórców. Nawet jeśli nie planujesz zakupu urządzenia YANBOX, możesz rozważyć [wykupienie subskrypcji bez reklam w aplikacji Yanosik](https://yanosik.pl/blog/yanosik-bez-reklam-tak-to-mozliwe-i84i01adwdwy8i0zgu4xhol9). To dzięki Yanosikowi możemy nawzajem ostrzegać się o zagrożeniach na drodze. Warto wspierać zespół, który rozwija to narzędzie.

Dziękuję każdemu, kto zgłasza zagrożenia i pomaga innym kierowcom.

**FroggySHV**
