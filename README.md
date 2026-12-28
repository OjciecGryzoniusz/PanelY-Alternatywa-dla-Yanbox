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

## Instalacja i pierwszy start

**0.1.** Zainstaluj [Yanosika z Google Play](https://play.google.com/store/apps/details?id=pl.neptis.yanosik.mobi.android), zaloguj się i zezwól na dostęp do lokalizacji. Pomiń, jeśli Yanosik jest już skonfigurowany.

1. **Pobierz [Panel Y 2.0 r2 (APK)](https://github.com/OjciecGryzoniusz/Panel-Y---Alternative-for-Yanbox/raw/refs/heads/main/wydania/v2.0-r2/Panel-Y-2.0-r2.apk).** Jeśli masz starszą wersję, odinstaluj **tylko Panel Y**. Zmienił się podpis APK, więc Panel trzeba skonfigurować od nowa.
2. **Otwórz APK.** Jeśli Android poprosi o zgodę, wybierz **Ustawienia → Zezwól z tego źródła** dla przeglądarki lub menedżera plików. Wróć, stuknij **Zainstaluj**, a potem cofnij zgodę.
3. **Dodaj kafelek.** Dwa razy rozwiń szybkie ustawienia, stuknij ołówek i przeciągnij **Yanosik AA** do aktywnych kafelków.
4. **Na postoju** zakończ nawigację i odłącz Android Auto. Otwórz Panel Y i wybierz **Przejdź do panelu → Rozumiem, włącz widok AA**. Po około 8 sekundach sprawdź GPS i dźwięk.
5. **Przełączaj widok.** Stuknij **Yanosik AA**, żeby wrócić do mapy. Kolejne stuknięcie otworzy ekran zgłoszeń.

> Zmiana widoku może przerwać trasę. Na pierwszy test pozostaw opcję **Wycisz telefon** wyłączoną, żeby słyszeć ostrzeżenia.

<p align="center">
  <img src="docs/Kafelek.png" width="195" alt="Kafelek Yanosik AA w szybkich ustawieniach">
  <img src="docs/O-projekcie.png" width="195" alt="Okno powitalne z podpisem Ojciec Gryzoniusz">
  <img src="docs/Panel.png" width="195" alt="Przycisk pierwszego uruchomienia widoku AA">
  <img src="docs/Motywy.png" width="195" alt="Ustawienia wyglądu i czasu startu">
</p>

[Ustawienia i pomoc](docs/POMOC.md) · [Historia zmian](CHANGELOG.md) · [Testy](docs/TESTY.md)

**Ojciec Gryzoniusz** · Niezależny projekt fanowski. Za zgłoszenia i ostrzeżenia odpowiada Yanosik. Jego twórców możesz [wesprzeć subskrypcją bez reklam](https://yanosik.pl/blog/yanosik-bez-reklam-tak-to-mozliwe-i84i01adwdwy8i0zgu4xhol9).
