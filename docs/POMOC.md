# Ustawienia i pomoc

**Po odliczaniu pojawia się pulpit?** W wersji 2.1 beta 1 na Androidzie 10 i nowszym wybierz **Ustawienia → Powrót do Yanosika → Zezwól na powrót**. Nadaj Panelowi Y zgodę na wyświetlanie nad innymi aplikacjami. Panel używa jej do otwierania aplikacji z tła. Możesz też zezwolić na powiadomienia i dokończyć start, dotykając powiadomienia.

**Jak działa ładowarka?** Włącz **Ustawienia → Steruj ładowarką**. Podłącz zasilanie i odblokuj telefon. Po odłączeniu Panel odczeka około 2 sekund i rozłączy automatyczną sesję AA. Ręczna sesja pozostanie aktywna. Yanosik może nadal działać w tle. Automatyka korzysta z usługi z powiadomieniem, działa bez roota i Shizuku.

**Aktualizacja z 1.1 lub 2.0?** Jeśli Android zgłosi konflikt podpisów, odinstaluj tylko Panel Y i zainstaluj nową wersję. Ustawienia Panelu trzeba wtedy skonfigurować ponownie. Wersję 2.0 r2 można zaktualizować bez usuwania aplikacji.

**Po włączeniu wciąż widać mapę?** Wydłuż **Czas na start Yanosika** do 12–16 s. Przy 0 s otwórz Yanosika przed ręcznym startem. Przy starcie ładowarką Panel użyje wtedy 8 s. Jeśli przełączanie stanęło po zmianie aplikacji, odblokuj telefon i stuknij powiadomienie Panelu Y.

**Brakuje kafelka?** Na Androidzie 13 lub nowszym użyj przycisku **Dodaj kafelek**. Na każdym obsługiwanym telefonie możesz dodać go ręcznie w edycji szybkich ustawień. Po aktualizacji Yanosika ponownie potwierdź zmianę widoku w Panelu Y.

**Jak zakończyć sesję?** Kafelek przywraca zwykły widok. Przycisk **Rozłącz** w powiadomieniu kończy połączenie bez otwierania Yanosika.

**Czy trzeba włączyć wyciszenie?** Nie. Tylko ta opcja wymaga dostępu do trybu „Nie przeszkadzać”. Może wyciszyć także połączenia, alarmy i ostrzeżenia. Jeśli po wymuszonym zatrzymaniu aplikacji telefon nadal milczy, otwórz Panel Y i sprawdź regułę „Panel Y · jazda” w ustawieniach telefonu.

**Jak zmienić wygląd?** Wybierz żółty, niebieski lub zielony albo włącz **Kolory dynamiczne**. W sekcji **Wygląd** możesz też wyłączyć **Pokaż opis przy starcie**.

## Zgodność

Panel Y korzysta z usługi udostępnionej przez Yanosika. Aktualizacja Yanosika może zmienić jej działanie. Aktywny kafelek potwierdza połączenie z usługą. GPS i ostrzeżenia sprawdź w Yanosiku. Przed przełączeniem zakończ trasę i odłącz Android Auto.

## Własna kompilacja

Użyj JDK 17, Android SDK 35 i Gradle 8.9. W katalogu projektu uruchom `gradle assembleDebug`. Instalator znajdziesz w `build/outputs/apk/debug/`. Wersja debug ma osobny podpis. Repozytorium nie zawiera prywatnego klucza wydania.
