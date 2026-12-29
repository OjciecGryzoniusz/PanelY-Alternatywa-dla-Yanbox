<p align="center">
  <img src="docs/logo-panel-y.png" width="112" alt="Logo Panelu Y">
</p>
<h1 align="center">Panel Y</h1>

Panel Y zamienia telefon w panel zgłoszeń podobny do YANBOX-a. Masz stary telefon w szafie i uchwyt do samochodu? Może czas to wykorzystać?

## Czym w ogóle ten projekt jest?

Potrzebowałem taniej alternatywy dla fizycznego urządzenia Yanbox, więc wykorzystałem mechanizmy wbudowane w aplikację Yanosik. PanelY pozwala zamienić stary, nieużywany smartfon w dedykowany asystent drogowy, bez narażania głównego telefonu na zużycie.

# Dlaczego PanelY?

• Ochrona głównego telefonu – Długie trasy wypalają ekrany OLED/AMOLED. Zamiast niszczyć swój codzienny smartfon, wrzucasz do auta stary telefon, o który nie musisz się martwić.
• Lekkość (brak emulacji Android Auto) – Aplikacja nie obciąża sprzętu emulacją pełnego Android Auto ani renderowaniem mapy w tle. Wyświetla jedynie uproszczony interfejs ostrzeżeń i łatwego zgłaszania.
• Automatyczny powrót do widoku – Dopóki PanelY działa w tle, każde ponowne wejście do Yanosika automatycznie wymusi tryb „Yanboxa”.
[!NOTE]
Zdaję sobie sprawę, że sam Yanosik posiada wbudowany tryb przypominający Yanboxa. Projekt powstał jednak typowo „pod siebie”, ponieważ chciałem, aby całość działała dokładnie na moich zasadach – stąd prośba o wyrozumiałość.

## Roadmap

### Dostępne do wersji 2.1 beta 1

- [x] Przełączanie mapy i widoku zgłoszeń AA z aplikacji lub kafelka.
- [x] Regulowany czas startu i powrót do Yanosika po odliczaniu.
- [x] Osobne ustawienia, motywy, dynamiczne kolory i opcjonalne wyciszenie.
- [x] Automatyczne uruchamianie i rozłączanie trybu AA za pomocą ładowarki.

### 2.2 · W przygotowaniu

- [ ] Start po połączeniu z wybranym urządzeniem Bluetooth, także w połączeniu z ładowarką.
- [ ] Opóźnienie rozłączenia od 0 do 120 sekund.
- [ ] Automatyczna jasność i sterowanie autoobrotem na czas sesji.
- [ ] Sprawdzanie aktualizacji z GitHuba w kanale stabilnym lub beta.
- [ ] Opcjonalne zamykanie Yanosika przez Shevery lub Shizuku.
- [ ] Ukryte tło dopasowane do koloru motywu.
- [ ] Przycisk „Dane OBD2” z zapowiedzią obsługi adapterów.

### 3.0 · W planach

- [ ] Obsługa adapterów OBD2 przez Bluetooth i USB.
- [ ] Odczyt i wyświetlanie danych samochodu w Panelu Y.

## Instalacja i pierwszy start

**0.1.** Zainstaluj [Yanosika z Google Play](https://play.google.com/store/apps/details?id=pl.neptis.yanosik.mobi.android), zaloguj się i zezwól na dostęp do lokalizacji. Pomiń, jeśli Yanosik jest już skonfigurowany.

1. **Pobierz [Panel Y 2.1 beta 1 (APK)](https://github.com/OjciecGryzoniusz/PanelY-Alternatywa-dla-Yanbox/releases/download/v2.1-beta1/Panel-Y-2.1-beta1.apk)** lub [wersję stabilną 2.0 r2](https://github.com/OjciecGryzoniusz/PanelY-Alternatywa-dla-Yanbox/releases/tag/v2.0-r2). Betę możesz zainstalować jako aktualizację 2.0 r2.
2. **Otwórz APK.** Jeśli Android poprosi o zgodę, wybierz **Ustawienia → Zezwól z tego źródła**. Wróć, zainstaluj aplikację i cofnij zgodę.
3. **Na postoju** zakończ nawigację, odłącz Android Auto i w Panelu Y włącz widok AA. Na Androidzie 10 i nowszym zezwól Panelowi Y na wyświetlanie nad innymi aplikacjami, aby mógł wrócić do Yanosika po odliczaniu.
4. **Dodaj kafelek** w sekcji **Ustawienia → Szybkie ustawienia**. Dotknij **Yanosik AA**, żeby przełączyć widok.
5. **Opcjonalnie** włącz **Ustawienia → Steruj ładowarką**. Kolejne podłączenie zasilania włączy widok AA po odblokowaniu telefonu. Odłączenie zakończy tylko sesję uruchomioną ładowarką.

> Zmiana widoku może przerwać trasę. Na pierwszy test pozostaw opcję **Wycisz telefon** wyłączoną, żeby słyszeć ostrzeżenia.

<p align="center">
  <img src="docs/Kafelek.png" width="195" alt="Kafelek Yanosik AA w szybkich ustawieniach">
  <img src="docs/O-projekcie.png" width="195" alt="Okno powitalne z podpisem Ojciec Gryzoniusz">
  <img src="docs/Panel.png" width="195" alt="Ekran główny Panelu Y">
  <img src="docs/Ustawienia.png" width="195" alt="Sterowanie ładowarką i szybkie ustawienia">
</p>

[Ustawienia i pomoc](docs/POMOC.md) · [Historia zmian](CHANGELOG.md) · [Testy](docs/TESTY.md)

**Ojciec Gryzoniusz** · Niezależny projekt fanowski. Za zgłoszenia i ostrzeżenia odpowiada Yanosik. Jego twórców możesz [wesprzeć subskrypcją bez reklam](https://yanosik.pl/blog/yanosik-bez-reklam-tak-to-mozliwe-i84i01adwdwy8i0zgu4xhol9).
