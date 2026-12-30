# Panel Y 3.0 alpha 1

Panel Y przełącza mapę i widok zgłoszeń w Yanosiku na telefonie. Działa od Androida 9. To niezależny projekt fanowski.

Do samej diagnostyki wystarczy Panel Y i zgodny adapter. [Konfiguracja i obsługa OBD](OBD.md).

## Instalacja i pierwszy start AA

**0.1.** Zainstaluj [Yanosika](https://play.google.com/store/apps/details?id=pl.neptis.yanosik.mobi.android), zaloguj się i ustaw lokalizację. Pomiń, jeśli masz to za sobą.

1. Otwórz **Panel-Y-3.0-alpha1.apk**. W razie potrzeby wybierz **Ustawienia → Zezwól z tego źródła**. Wróć, wybierz instalację lub aktualizację i cofnij zgodę.
2. Na postoju odłącz Android Auto, zakończ trasę i włącz widok AA w Panelu Y. Sprawdź GPS i dźwięk. Na Androidzie 10 i nowszym zezwól na wyświetlanie nad innymi aplikacjami, aby ułatwić powrót do Yanosika po odliczaniu.
3. W menu **Ustawienia → Szybkie ustawienia** dodaj kafelek **Yanosik AA**. Na Androidzie 9–12 dodasz go ołówkiem po rozwinięciu paska powiadomień.
4. Opcjonalnie w **Automatyce** wybierz ładowarkę, sparowane radio Bluetooth lub oba warunki. Ustaw opóźnienie i włącz automatykę. Jeśli wybierasz radio, najpierw sparuj je w Androidzie.
5. W sekcji **Ekran** wybierz autoobrót i jasność. Zezwól na modyfikację ustawień systemowych, jeśli chcesz z nich korzystać.

**Zmiana widoku może przerwać trasę.** Wyciszenie może wyłączyć również ostrzeżenia Yanosika.

## Co się zmieniło

- Automatyka czeka na odblokowanie telefonu. Utrata warunku startu rozłącza tylko sesję uruchomioną automatycznie. Jeśli połączenie wróci przed upływem wybranych 0–120 s, sesja trwa dalej.
- Obrót i jasność dotyczą całego telefonu podczas aktywnego widoku AA. Po zakończeniu sesji Panel przywraca poprzednie wartości. Po wymuszonym zamknięciu samego Panelu otwórz go ponownie. Jeśli cofnąłeś zgodę w trakcie sesji, przywróć ją w sekcji **Ekran**.
- **Aktualizacje** sprawdzają publiczne wydania na GitHubie. Wybierz stabilne lub stabilne i beta. Automatyczne sprawdzanie przy otwarciu jest domyślnie wyłączone. Pobranie i instalację potwierdzasz sam.
- Siedem dotknięć logo odkrywa motyw szczurków. Przełącznik zostaje w sekcji **Wygląd**.
- **Dane OBD2** otwierają pulpit, prowadzą do raportów i pozwalają skonfigurować rejestrator.

## Opcjonalne zamykanie Yanosika

Do samego przełączania widoku, obsługi ładowarki, Bluetooth, obrotu i jasności wystarczy Android.

1. Zainstaluj [Shevery (zalecane)](https://hmndev-tech.github.io/shevery/#setup) lub [Shizuku](https://shizuku.rikka.app/guide/setup/).
2. Uruchom usługę zgodnie z instrukcją w wybranej aplikacji. Na Androidzie 9–10 użyj komputera i ADB przez USB. Od Androida 11 możesz użyć debugowania bezprzewodowego. Po restarcie sprawdź stan usługi.
3. Wybierz **Panel Y → Ustawienia → Automatyka → Zamknij też Yanosika**. Potwierdź i zezwól Panelowi Y na dostęp w menedżerze. Wyłącz tę opcję, jeśli chcesz zachować działającą nawigację.

Opcja wymusza zatrzymanie Yanosika po automatycznym rozłączeniu. Może przerwać również ostrzeżenia. Bez dostępu Panel rozłączy sam widok AA.

## Zrzuty ekranu

<p>
  <img src="Panel.png" width="190" alt="Panel Y z żółtymi konturami szczurków">
  <img src="Motywy.png" width="190" alt="Niebieski motyw w ustawieniach">
  <img src="Ekran.png" width="190" alt="Autoobrót i harmonogram jasności">
</p>

[Automatyka](Automatyka.png) · [Dane OBD2](OBD-pion.png) · [OBD w poziomie](OBD-poziom.png)

## Projekt

Otwórz ten folder w Android Studio z JDK 17 i Android SDK 35. Do kompilacji można też użyć Gradle 8.9 i polecenia `gradle assembleDebug`. Testy reguł uruchomisz przez `sh tests/run.sh`. Własna kompilacja ma inny podpis.

[Repozytorium i roadmapa](https://github.com/OjciecGryzoniusz/PanelY-Alternatywa-dla-Yanbox#roadmap) · [Testy 2.2](TESTY.md) · [Testy OBD](TESTY-OBD.md) · [Shizuku API 13.1.5, MIT](../res/raw/shizuku_license.txt)

**Ojciec Gryzoniusz**
