# Połączenia

Do odczytu potrzebny jest interfejs zgodny z poleceniami tekstowymi ELM327. Panel Y nie przełącza sieci całego telefonu. TCP łączy się wyłącznie ze wskazanym lokalnym adresem IPv4.

- Classic korzysta z RFCOMM SPP. Najpierw sparuj adapter w Androidzie.
- BLE korzysta z GATT. Wykrywa parę zapisu i powiadomień w tej samej usłudze, w tym popularne UART. Gdy para jest niejednoznaczna, podaj UUID z dokumentacji adaptera.
- USB wymaga hosta OTG i zgody na urządzenie. Biblioteka [usb-serial-for-android 3.9.0](https://github.com/mik3y/usb-serial-for-android/tree/v3.9.0) jest dołączona w źródłach w src/com/hoho. Zachowano licencję MIT w res/raw/usb_serial_license.txt. W kopii usunięto adnotację kompilacyjną IntDef i wyłączono bloki BuildConfig.DEBUG. Dostępne sterowniki obejmują CDC ACM, FTDI, CP210x, PL2303 i CH34x.
- STN jest rozpoznawany poprzez STI. Komunikacja wymaga trybu kompatybilnego z ELM.
- Weryfikacja sprzętowa wszystkich transportów i szybkości USB pozostaje do wykonania. Logi i sesje pozostają w pamięci aplikacji aż do usunięcia lub odinstalowania.
