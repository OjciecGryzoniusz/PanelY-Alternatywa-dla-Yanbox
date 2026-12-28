# Testy Panelu Y

## Analiza wersji 26.11.1 (6012232)

Badany wariant APKMirror ma minSdk 32. Wariant ARM64 na Androida 9 ma minSdk 28. Wszystkie cztery pliki classes*.dex porównano bajt po bajcie między pakietami. Kod jest identyczny. Certyfikaty podpisu tych dwóch pakietów mają ten sam odcisk SHA-256.

W manifeście jest usługa `pl.neptis.features.androidauto.nav.AutoService` z filtrem `androidx.car.app.CarAppService`. Podczas tworzenia i niszczenia usługi zmienia się stan odczytywany przez `pl.neptis.user.ui.launcher.LauncherActivity`. W wersji 26.11.1 aktywny stan prowadzi do `pl.neptis.core.ui.report.MainReportActivity`. Panel nie próbuje uruchamiać wewnętrznych ekranów bezpośrednio. Włączenie i wyłączenie usługi może zamknąć okna aplikacji. Jej zakończenie zatrzymuje również usługę CommonService.

## Test kontrolny na Androidzie 9

Na czystym emulatorze zainstalowano Panel Y, sprawdzono wykrycie braku Yanosika i dodano kafelek. Następnie osobna aplikacja testowa zasymulowała cykl życia usługi i wybór ekranu przy starcie. Sprawdzono włączenie przyciskiem, powrót kafelkiem, ponowne włączenie i wyłączenie kafelkiem. Wszystkie cztery operacje dały oczekiwany stan zarówno w próbie wstępnej, jak i w wydaniu 1.1. Plik Kafelek.png pokazuje szybkie ustawienia w trakcie tego testu. Aplikacji testowej nie ma w paczce.

## Test z Yanosikiem

Test przeprowadzono w izolowanym emulatorze Androida 9. Użyto pakietu bazowego 26.11.1 dla API 28, zasobów XHDPI i biblioteki x86_64 tej samej wersji z tego samego zestawu. Pakiety zachowały podpis wydawcy. Nie przeprowadzono testu na fizycznym urządzeniu ARM64.

Pierwsza wersja Panelu z limitem 15 sekund przerwała połączenie na wolnym emulatorze. W wersji 1.1 zwiększono czas oczekiwania do 45 sekund i dodano możliwość anulowania. Po włączeniu w Panelu Y 1.1 Android potwierdził powiązanie usługi AutoService z procesem pl.calisil.panel i wskazał MainReportActivity jako aktywną. Następnie aktywna stała się LicenseActivity. W tym środowisku nie ma usługi licencjonowania Google Play, a sieć testowego Androida była wyłączona. Na zrzutach z próby widniał ekran startowy Yanosika. Nie potwierdzono ostatecznego wyglądu po załadowaniu, pracy ostrzeżeń ani powrotu do mapy w skonfigurowanym Yanosiku.

Wynik systemowy z próby (skrócony do nazw komponentów, w kolejności):

- pl.calisil.panel/.Panel
- pl.neptis.yanosik.mobi.android/pl.neptis.core.ui.report.MainReportActivity
- pl.neptis.yanosik.mobi.android/com.pairip.licensecheck.LicenseActivity

Wersji na Androida 12L nie przetestowano do końca. Emulator 12L zrestartował system podczas rozruchu. Nie mierzono temperatur ani zużycia energii. Wymagania nowej wersji Yanosika mogą się zmienić.
