<p align="center">
  <img src="docs/logo-panel-y.png" width="112" alt="Logo Panelu Y">
</p>
<h1 align="center">Panel Y</h1>

Panel Y zamienia telefon w panel zgłoszeń Yanosika podobny do YANBOX-a. Od wersji 3.0 możesz też podłączyć adapter OBD2, obserwować parametry auta na żywo, odczytywać błędy i rejestrować pomiary.

> [!IMPORTANT]
> **Moduł OBD2 jest w trakcie testów.** Jeśli coś nie działa, proszę, [zgłoś błąd na GitHubie](https://github.com/OjciecGryzoniusz/PanelY-Alternatywa-dla-Yanbox/issues/new?template=obd2.yml). Podaj wersję Androida, model auta i adaptera oraz kroki, po których pojawił się problem. Ze zrzutów i logów usuń VIN oraz inne dane prywatne.

**[Pobierz Panel Y 3.0 alpha 1 (APK)](https://github.com/OjciecGryzoniusz/PanelY-Alternatywa-dla-Yanbox/releases/download/v3.0-alpha1/Panel-Y-3.0-alpha1.apk)** · [Jak połączyć adapter OBD2](docs/OBD.md) · [Wszystkie wydania](https://github.com/OjciecGryzoniusz/PanelY-Alternatywa-dla-Yanbox/releases)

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

### 2.2 beta 1 · Dostępne

- [x] Start po połączeniu z wybranym urządzeniem Bluetooth, także w połączeniu z ładowarką.
- [x] Opóźnienie rozłączenia od 0 do 120 sekund.
- [x] Automatyczna jasność i sterowanie autoobrotem na czas sesji.
- [x] Sprawdzanie aktualizacji z GitHuba w kanale stabilnym lub beta.
- [x] Opcjonalne zamykanie Yanosika przez Shevery lub Shizuku.
- [x] Ukryte tło dopasowane do koloru motywu.
- [x] Przycisk „Dane OBD2” z zapowiedzią obsługi adapterów.

### 3.0 alpha 1 · Wersja testowa

- [x] Integracja z bazą 2.2 i osobna usługa diagnostyczna.
- [x] Bluetooth Classic, BLE, USB OTG i Wi-Fi w kodzie Androida.
- [x] Pulpity i wykresy, 100 liczbowych PID-ów trybu 01 i profile aut.
- [x] DTC, Freeze Frame, monitory, identyfikacja i odczyty UDS.
- [x] Rejestrator i eksport CSV, JSON oraz PDF.
- [x] Próby z symulatorem ELM327 i na emulatorze Androida 9.
- [ ] Próby sprzętowe z adapterami i potwierdzenie pracy na RK3326, Xperii i Foldzie.
- [ ] Weryfikacja rozszerzeń konkretnych sterowników i profili producentów.

Do samej diagnostyki wystarczy Panel Y i zgodny adapter. Na postoju otwórz **Dane OBD2 → Adapter**, wybierz urządzenie i naciśnij **Połącz**. Yanosik i konto nie są wymagane.

[Obsługa OBD](docs/OBD.md) · [Protokoły](docs/TRANSPORT.md) · [PID-y](docs/PID.md) · [Porównanie](docs/POROWNANIE.md) · [Testy OBD](docs/TESTY-OBD.md) · [Przebieg prac](OBD_PROGRESS.md)

## Instalacja i pierwszy start widoku AA

**0.1.** Zainstaluj [Yanosika z Google Play](https://play.google.com/store/apps/details?id=pl.neptis.yanosik.mobi.android), zaloguj się i zezwól na dostęp do lokalizacji. Pomiń, jeśli Yanosik jest już skonfigurowany.

1. **Wybierz wydanie** na [GitHubie](https://github.com/OjciecGryzoniusz/PanelY-Alternatywa-dla-Yanbox/releases). Do testowania OBD2 pobierz APK [3.0 alpha 1](https://github.com/OjciecGryzoniusz/PanelY-Alternatywa-dla-Yanbox/releases/tag/v3.0-alpha1). Dostępna jest też [poprzednia wersja 2.2 beta 1](https://github.com/OjciecGryzoniusz/PanelY-Alternatywa-dla-Yanbox/releases/tag/v2.2-beta1).
2. **Otwórz APK.** Jeśli Android poprosi o zgodę, wybierz **Ustawienia → Zezwól z tego źródła**. Wróć, zainstaluj aplikację i cofnij zgodę.
3. **Na postoju** zakończ nawigację, odłącz Android Auto i w Panelu Y włącz widok AA. Na Androidzie 10 i nowszym zezwól Panelowi Y na wyświetlanie nad innymi aplikacjami, aby mógł wrócić do Yanosika po odliczaniu.
4. **Dodaj kafelek** w sekcji **Ustawienia → Szybkie ustawienia**. Dotknij **Yanosik AA**, żeby przełączyć widok.
5. W **Ustawienia → Automatyka** wybierz ładowarkę, sparowane radio Bluetooth lub oba warunki. Włącz automatykę i ustaw czas do rozłączenia.
6. W **Ustawienia → Ekran** opcjonalnie ustaw obrót i jasność na czas sesji. Android poprosi o zgodę na zmianę ustawień systemowych.

> Zmiana widoku może przerwać trasę. Na pierwszy test pozostaw opcję **Wycisz telefon** wyłączoną, żeby słyszeć ostrzeżenia.

<p align="center">
  <img src="docs/Kafelek.png" width="195" alt="Kafelek Yanosik AA w szybkich ustawieniach">
  <img src="docs/O-projekcie.png" width="195" alt="Okno powitalne z podpisem Ojciec Gryzoniusz">
  <img src="docs/Panel.png" width="195" alt="Ekran główny Panelu Y">
  <img src="docs/Ustawienia.png" width="195" alt="Menu ustawień Panelu Y">
</p>

[Ustawienia i pomoc](docs/POMOC.md) · [Historia zmian](CHANGELOG.md) · [Testy](docs/TESTY.md)

**Ojciec Gryzoniusz** · Niezależny projekt fanowski. Za zgłoszenia i ostrzeżenia odpowiada Yanosik. Jego twórców możesz [wesprzeć subskrypcją bez reklam](https://yanosik.pl/blog/yanosik-bez-reklam-tak-to-mozliwe-i84i01adwdwy8i0zgu4xhol9).
