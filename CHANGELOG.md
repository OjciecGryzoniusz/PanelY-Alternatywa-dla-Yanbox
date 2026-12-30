# Historia zmian

## 3.0 alpha 1 · kompilacja 7

- Uzupełniono instrukcję, zrzuty, listę protokołów, porównanie 51 obszarów i wyniki prób.

- Rozszerzono katalog do 100 liczbowych PID-ów trybu 01 i 158 pól. Doprecyzowano warunki kasowania oraz dodano narzędzia testowe Androida.
- Udostępniono dziewięć sekcji OBD, profile, skanowanie Bluetooth, edytor wskaźników, wykresy, nagrania i eksport CSV, JSON oraz PDF.
- Połączono niezależną usługę OBD z Panelem i sesjami AA. Dodano kolejkę, priorytety, ponawianie, lokalne raporty i zapis próbek z czasem.
- Dodano sterowniki Classic, BLE, USB OTG i TCP, strukturę profili i lokalną bazę SQLite.
- Dodano detekcję PID, wieloramkowe odpowiedzi ECU, obliczenia zużycia paliwa, raporty DTC, Freeze Frame, monitory oraz odczyty UDS.
- Analiza OBD i przygotowanie projektu na bazie wydania 2.2 beta 1.

## 2.2 beta 1 · 29 grudnia 2026

- Start po podłączeniu ładowarki, radia Bluetooth lub obu urządzeń.
- Ustawienia jasności, obrotu i opóźnienia rozłączenia.
- Sprawdzanie aktualizacji, nowe motywy i opcjonalne zamykanie Yanosika.

## 2.1 beta 1 · 29 grudnia 2026

- Poprawiono powrót do Yanosika po odliczaniu.
- Dodano osobne menu ustawień.
- Ładowarka może teraz włączać i wyłączać tryb AA.

## 2.0 r2 · 28 grudnia 2026

- Nowe zrzuty ekranu i krótsza instrukcja. Funkcje bez zmian.
- Instalator ma nowy klucz podpisujący i numer kompilacji 4. Przejście z 1.1 lub 2.0 wymaga odinstalowania wcześniejszej wersji Panelu Y.

## 2.0 · 28 grudnia 2026

### Uruchamianie

- Jedno dotknięcie kafelka otwiera Yanosika, daje mu czas na start i łączy się z jego usługą samochodową. Wersja 1.1 wymagała wcześniejszego uruchomienia Yanosika.
- Czas na start można ustawić od 0 do 24 sekund co 2 sekundy. Domyślna wartość to 8 sekund. Przy 0 sekundach Panel pomija wstępne uruchomienie.
- Po potwierdzeniu połączenia Panel ponownie otwiera Yanosika. Jeśli w trakcie startu przejdziesz do innej aplikacji, możesz dokończyć uruchamianie z powiadomienia.

### Dźwięk

- Przełącznik „Wycisz telefon” włącza własną regułę trybu „Nie przeszkadzać” podczas sesji. Domyślnie jest wyłączony.
- Po rozłączeniu Panel usuwa swoją regułę. Dodano sprawdzanie stanu wyciszenia i usuwanie reguły po przerwanym połączeniu.
- Włączenie tej funkcji wymaga dostępu do trybu „Nie przeszkadzać”. Może wyciszyć również ostrzeżenia Yanosika oraz alarmy.

### Wygląd i informacje

- Do wyboru są motywy żółty, niebieski i zielony.
- Opcjonalne kolory dynamiczne pobierane z palety Androida 12+ lub z kolorów tapety na Androidzie 9–11. Gdy paleta jest niedostępna, zostaje poprzedni motyw.
- Okno o autorze i wsparciu z przełącznikiem „Nie pokazuj ponownie”. Można je ponownie włączyć w ustawieniach. Kafelek omija to okno.
- Miejsce na przyszły odnośnik PayPal pozostaje nieaktywne.

## 1.1 ·

Pierwsza wersja udostępniona w repozytorium.

- Kafelek „Yanosik AA” w szybkich ustawieniach Androida.
- Włączenie widoku zgłoszeń i powrót do zwykłego widoku dla uruchomionego wcześniej Yanosika.
- Powiadomienie z przyciskiem „Rozłącz” oraz możliwość anulowania łączenia.
- Limit 45 sekund na połączenie z usługą i sprawdzanie, czy jest aktywna projekcja Android Auto.
- Obsługa Androida od wersji 9 
