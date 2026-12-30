# Pola diagnostyki OBD

Katalog zawiera 158 pól. Obejmuje 100 różnych PID-ów liczbowych trybu 01, odczyt napięcia adaptera i oszacowania. Jeden PID może dostarczyć kilka pól. Dostępność w konkretnym aucie wyznaczają maski ECU. Dodatkowe odpowiedzi tekstowe, maski i raporty są opisane poniżej.

Dane po identyfikatorze są numerowane od zera. Liczba jest odczytywana w kolejności big-endian. Wynik otrzymujemy, mnożąc ją przez skalę i dodając przesunięcie. Brak danych lub bitu dostępności powoduje pominięcie odczytu. Wartość FF korekty w 0114–011B oznacza brak korekty.

| Żądanie | Klucz | Nazwa | Jednostka | Bajty | Liczba | Skala | Dodaj | Wymagany bit A |
|---|---|---|---|---|---|---|---|---|
| 0104 | 04 | Obciążenie silnika | % | 0 | bez znaku | 0.39215686274509803 | 0.0 | — |
| 0105 | 05 | Płyn chłodzący | °C | 0 | bez znaku | 1.0 | -40.0 | — |
| 0106 | 06 | STFT · B1 | % | 0 | bez znaku | 0.78125 | -100.0 | — |
| 0107 | 07 | LTFT · B1 | % | 0 | bez znaku | 0.78125 | -100.0 | — |
| 0108 | 08 | STFT · B2 | % | 0 | bez znaku | 0.78125 | -100.0 | — |
| 0109 | 09 | LTFT · B2 | % | 0 | bez znaku | 0.78125 | -100.0 | — |
| 010A | 0A | Ciśnienie paliwa | kPa | 0 | bez znaku | 3.0 | 0.0 | — |
| 010B | 0B | Ciśnienie MAP | kPa | 0 | bez znaku | 1.0 | 0.0 | — |
| 010C | 0C | Obroty | obr./min | 0–1 | bez znaku | 0.25 | 0.0 | — |
| 010D | 0D | Prędkość | km/h | 0 | bez znaku | 1.0 | 0.0 | — |
| 010E | 0E | Wyprzedzenie zapłonu | ° | 0 | bez znaku | 0.5 | -64.0 | — |
| 010F | 0F | Dolot IAT | °C | 0 | bez znaku | 1.0 | -40.0 | — |
| 0110 | 10 | Przepływ MAF | g/s | 0–1 | bez znaku | 0.01 | 0.0 | — |
| 0111 | 11 | Przepustnica | % | 0 | bez znaku | 0.39215686274509803 | 0.0 | — |
| 0114 | 14 | Sonda 1 · napięcie | V | 0 | bez znaku | 0.005 | 0.0 | — |
| 0114 | 14t | Sonda 1 · korekta | % | 1 | bez znaku | 0.78125 | -100.0 | — |
| 0124 | 24 | Sonda 1 · λ (V) | λ | 0–1 | bez znaku | 3.0517578125E-5 | 0.0 | — |
| 0124 | 24v | Sonda 1 · szerokopasmowa | V | 2–3 | bez znaku | 1.220703125E-4 | 0.0 | — |
| 0134 | 34 | Sonda 1 · λ (mA) | λ | 0–1 | bez znaku | 3.0517578125E-5 | 0.0 | — |
| 0134 | 34i | Sonda 1 · prąd | mA | 2–3 | bez znaku | 0.00390625 | -128.0 | — |
| 0115 | 15 | Sonda 2 · napięcie | V | 0 | bez znaku | 0.005 | 0.0 | — |
| 0115 | 15t | Sonda 2 · korekta | % | 1 | bez znaku | 0.78125 | -100.0 | — |
| 0125 | 25 | Sonda 2 · λ (V) | λ | 0–1 | bez znaku | 3.0517578125E-5 | 0.0 | — |
| 0125 | 25v | Sonda 2 · szerokopasmowa | V | 2–3 | bez znaku | 1.220703125E-4 | 0.0 | — |
| 0135 | 35 | Sonda 2 · λ (mA) | λ | 0–1 | bez znaku | 3.0517578125E-5 | 0.0 | — |
| 0135 | 35i | Sonda 2 · prąd | mA | 2–3 | bez znaku | 0.00390625 | -128.0 | — |
| 0116 | 16 | Sonda 3 · napięcie | V | 0 | bez znaku | 0.005 | 0.0 | — |
| 0116 | 16t | Sonda 3 · korekta | % | 1 | bez znaku | 0.78125 | -100.0 | — |
| 0126 | 26 | Sonda 3 · λ (V) | λ | 0–1 | bez znaku | 3.0517578125E-5 | 0.0 | — |
| 0126 | 26v | Sonda 3 · szerokopasmowa | V | 2–3 | bez znaku | 1.220703125E-4 | 0.0 | — |
| 0136 | 36 | Sonda 3 · λ (mA) | λ | 0–1 | bez znaku | 3.0517578125E-5 | 0.0 | — |
| 0136 | 36i | Sonda 3 · prąd | mA | 2–3 | bez znaku | 0.00390625 | -128.0 | — |
| 0117 | 17 | Sonda 4 · napięcie | V | 0 | bez znaku | 0.005 | 0.0 | — |
| 0117 | 17t | Sonda 4 · korekta | % | 1 | bez znaku | 0.78125 | -100.0 | — |
| 0127 | 27 | Sonda 4 · λ (V) | λ | 0–1 | bez znaku | 3.0517578125E-5 | 0.0 | — |
| 0127 | 27v | Sonda 4 · szerokopasmowa | V | 2–3 | bez znaku | 1.220703125E-4 | 0.0 | — |
| 0137 | 37 | Sonda 4 · λ (mA) | λ | 0–1 | bez znaku | 3.0517578125E-5 | 0.0 | — |
| 0137 | 37i | Sonda 4 · prąd | mA | 2–3 | bez znaku | 0.00390625 | -128.0 | — |
| 0118 | 18 | Sonda 5 · napięcie | V | 0 | bez znaku | 0.005 | 0.0 | — |
| 0118 | 18t | Sonda 5 · korekta | % | 1 | bez znaku | 0.78125 | -100.0 | — |
| 0128 | 28 | Sonda 5 · λ (V) | λ | 0–1 | bez znaku | 3.0517578125E-5 | 0.0 | — |
| 0128 | 28v | Sonda 5 · szerokopasmowa | V | 2–3 | bez znaku | 1.220703125E-4 | 0.0 | — |
| 0138 | 38 | Sonda 5 · λ (mA) | λ | 0–1 | bez znaku | 3.0517578125E-5 | 0.0 | — |
| 0138 | 38i | Sonda 5 · prąd | mA | 2–3 | bez znaku | 0.00390625 | -128.0 | — |
| 0119 | 19 | Sonda 6 · napięcie | V | 0 | bez znaku | 0.005 | 0.0 | — |
| 0119 | 19t | Sonda 6 · korekta | % | 1 | bez znaku | 0.78125 | -100.0 | — |
| 0129 | 29 | Sonda 6 · λ (V) | λ | 0–1 | bez znaku | 3.0517578125E-5 | 0.0 | — |
| 0129 | 29v | Sonda 6 · szerokopasmowa | V | 2–3 | bez znaku | 1.220703125E-4 | 0.0 | — |
| 0139 | 39 | Sonda 6 · λ (mA) | λ | 0–1 | bez znaku | 3.0517578125E-5 | 0.0 | — |
| 0139 | 39i | Sonda 6 · prąd | mA | 2–3 | bez znaku | 0.00390625 | -128.0 | — |
| 011A | 1A | Sonda 7 · napięcie | V | 0 | bez znaku | 0.005 | 0.0 | — |
| 011A | 1At | Sonda 7 · korekta | % | 1 | bez znaku | 0.78125 | -100.0 | — |
| 012A | 2A | Sonda 7 · λ (V) | λ | 0–1 | bez znaku | 3.0517578125E-5 | 0.0 | — |
| 012A | 2Av | Sonda 7 · szerokopasmowa | V | 2–3 | bez znaku | 1.220703125E-4 | 0.0 | — |
| 013A | 3A | Sonda 7 · λ (mA) | λ | 0–1 | bez znaku | 3.0517578125E-5 | 0.0 | — |
| 013A | 3Ai | Sonda 7 · prąd | mA | 2–3 | bez znaku | 0.00390625 | -128.0 | — |
| 011B | 1B | Sonda 8 · napięcie | V | 0 | bez znaku | 0.005 | 0.0 | — |
| 011B | 1Bt | Sonda 8 · korekta | % | 1 | bez znaku | 0.78125 | -100.0 | — |
| 012B | 2B | Sonda 8 · λ (V) | λ | 0–1 | bez znaku | 3.0517578125E-5 | 0.0 | — |
| 012B | 2Bv | Sonda 8 · szerokopasmowa | V | 2–3 | bez znaku | 1.220703125E-4 | 0.0 | — |
| 013B | 3B | Sonda 8 · λ (mA) | λ | 0–1 | bez znaku | 3.0517578125E-5 | 0.0 | — |
| 013B | 3Bi | Sonda 8 · prąd | mA | 2–3 | bez znaku | 0.00390625 | -128.0 | — |
| 011F | 1F | Czas pracy silnika | s | 0–1 | bez znaku | 1.0 | 0.0 | — |
| 0121 | 21 | Dystans z MIL | km | 0–1 | bez znaku | 1.0 | 0.0 | — |
| 0122 | 22 | Ciśnienie szyny względem MAP | kPa | 0–1 | bez znaku | 0.079 | 0.0 | — |
| 0123 | 23 | Ciśnienie szyny | kPa | 0–1 | bez znaku | 10.0 | 0.0 | — |
| 012C | 2C | Wysterowanie EGR | % | 0 | bez znaku | 0.39215686274509803 | 0.0 | — |
| 012D | 2D | Odchyłka EGR | % | 0 | bez znaku | 0.78125 | -100.0 | — |
| 012E | 2E | Zawór EVAP | % | 0 | bez znaku | 0.39215686274509803 | 0.0 | — |
| 012F | 2F | Poziom paliwa | % | 0 | bez znaku | 0.39215686274509803 | 0.0 | — |
| 0130 | 30 | Rozgrzania od skasowania DTC | cykli | 0 | bez znaku | 1.0 | 0.0 | — |
| 0131 | 31 | Od skasowania DTC | km | 0–1 | bez znaku | 1.0 | 0.0 | — |
| 0132 | 32 | Ciśnienie EVAP | Pa | 0–1 | ze znakiem | 0.25 | 0.0 | — |
| 0133 | 33 | Atmosfera | kPa | 0 | bez znaku | 1.0 | 0.0 | — |
| 013C | 3C | Katalizator B1S1 | °C | 0–1 | bez znaku | 0.1 | -40.0 | — |
| 013D | 3D | Katalizator B2S1 | °C | 0–1 | bez znaku | 0.1 | -40.0 | — |
| 013E | 3E | Katalizator B1S2 | °C | 0–1 | bez znaku | 0.1 | -40.0 | — |
| 013F | 3F | Katalizator B2S2 | °C | 0–1 | bez znaku | 0.1 | -40.0 | — |
| 0142 | 42 | Zasilanie ECU | V | 0–1 | bez znaku | 0.001 | 0.0 | — |
| 0143 | 43 | Obciążenie bezwzględne | % | 0–1 | bez znaku | 0.39215686274509803 | 0.0 | — |
| 0144 | 44 | Zadana lambda | λ | 0–1 | bez znaku | 3.0517578125E-5 | 0.0 | — |
| 0145 | 45 | Przepustnica względna | % | 0 | bez znaku | 0.39215686274509803 | 0.0 | — |
| 0146 | 46 | Otoczenie | °C | 0 | bez znaku | 1.0 | -40.0 | — |
| 0147 | 47 | Przepustnica B | % | 0 | bez znaku | 0.39215686274509803 | 0.0 | — |
| 0148 | 48 | Przepustnica C | % | 0 | bez znaku | 0.39215686274509803 | 0.0 | — |
| 0149 | 49 | Pedał gazu D | % | 0 | bez znaku | 0.39215686274509803 | 0.0 | — |
| 014A | 4A | Pedał gazu E | % | 0 | bez znaku | 0.39215686274509803 | 0.0 | — |
| 014B | 4B | Pedał gazu F | % | 0 | bez znaku | 0.39215686274509803 | 0.0 | — |
| 014C | 4C | Sterowanie przepustnicą | % | 0 | bez znaku | 0.39215686274509803 | 0.0 | — |
| 014D | 4D | Czas pracy z MIL | min | 0–1 | bez znaku | 1.0 | 0.0 | — |
| 014E | 4E | Czas od skasowania DTC | min | 0–1 | bez znaku | 1.0 | 0.0 | — |
| 014F | 4F.0 | Maksymalna lambda | λ | 0 | bez znaku | 1.0 | 0.0 | — |
| 014F | 4F.1 | Maksymalne napięcie sondy | V | 1 | bez znaku | 1.0 | 0.0 | — |
| 014F | 4F.2 | Maksymalny prąd sondy | mA | 2 | bez znaku | 1.0 | 0.0 | — |
| 014F | 4F.3 | Maksymalne ciśnienie MAP | kPa | 3 | bez znaku | 10.0 | 0.0 | — |
| 0150 | 50 | Maksymalny MAF | g/s | 0 | bez znaku | 10.0 | 0.0 | — |
| 0152 | 52 | Etanol | % | 0 | bez znaku | 0.39215686274509803 | 0.0 | — |
| 0153 | 53 | Ciśnienie bezwzględne EVAP | kPa | 0–1 | bez znaku | 0.005 | 0.0 | — |
| 0154 | 54 | Ciśnienie par EVAP | Pa | 0–1 | ze znakiem | 1.0 | 0.0 | — |
| 0155 | 55 | STFT wtórna · B1 | % | 0 | bez znaku | 0.78125 | -100.0 | — |
| 0155 | 55b | STFT wtórna · B3 | % | 1 | bez znaku | 0.78125 | -100.0 | — |
| 0156 | 56 | LTFT wtórna · B1 | % | 0 | bez znaku | 0.78125 | -100.0 | — |
| 0156 | 56b | LTFT wtórna · B3 | % | 1 | bez znaku | 0.78125 | -100.0 | — |
| 0157 | 57 | STFT wtórna · B2 | % | 0 | bez znaku | 0.78125 | -100.0 | — |
| 0157 | 57b | STFT wtórna · B4 | % | 1 | bez znaku | 0.78125 | -100.0 | — |
| 0158 | 58 | LTFT wtórna · B2 | % | 0 | bez znaku | 0.78125 | -100.0 | — |
| 0158 | 58b | LTFT wtórna · B4 | % | 1 | bez znaku | 0.78125 | -100.0 | — |
| 0159 | 59 | Szyna bezwzględna | kPa | 0–1 | bez znaku | 10.0 | 0.0 | — |
| 015A | 5A | Względne położenie gazu | % | 0 | bez znaku | 0.39215686274509803 | 0.0 | — |
| 015B | 5B | Kondycja akumulatora HV | % | 0 | bez znaku | 0.39215686274509803 | 0.0 | — |
| 015C | 5C | Olej silnikowy | °C | 0 | bez znaku | 1.0 | -40.0 | — |
| 015D | 5D | Kąt wtrysku | ° | 0–1 | bez znaku | 0.0078125 | -210.0 | — |
| 015E | 5E | Zużycie paliwa ECU | l/h | 0–1 | bez znaku | 0.05 | 0.0 | — |
| 0161 | 61 | Żądany moment | % | 0 | bez znaku | 1.0 | -125.0 | — |
| 0162 | 62 | Rzeczywisty moment | % | 0 | bez znaku | 1.0 | -125.0 | — |
| 0163 | 63 | Moment odniesienia | Nm | 0–1 | bez znaku | 1.0 | 0.0 | — |
| 0164 | 64.0 | Moment · punkt 0 | % | 0 | bez znaku | 1.0 | -125.0 | — |
| 0164 | 64.1 | Moment · punkt 1 | % | 1 | bez znaku | 1.0 | -125.0 | — |
| 0164 | 64.2 | Moment · punkt 2 | % | 2 | bez znaku | 1.0 | -125.0 | — |
| 0164 | 64.3 | Moment · punkt 3 | % | 3 | bez znaku | 1.0 | -125.0 | — |
| 0164 | 64.4 | Moment · punkt 4 | % | 4 | bez znaku | 1.0 | -125.0 | — |
| 0166 | 66.0 | MAF 1 | g/s | 1–2 | bez znaku | 0.03125 | 0.0 | 0 |
| 0167 | 67.0 | Płyn 1 | °C | 1 | bez znaku | 1.0 | -40.0 | 0 |
| 0168 | 68.0 | Dolot 1 | °C | 1 | bez znaku | 1.0 | -40.0 | 0 |
| 0178 | 78.0 | Spaliny B1S1 | °C | 1–2 | bez znaku | 0.1 | -40.0 | 0 |
| 0178 | 78.1 | Spaliny B1S2 | °C | 3–4 | bez znaku | 0.1 | -40.0 | 1 |
| 0178 | 78.2 | Spaliny B1S3 | °C | 5–6 | bez znaku | 0.1 | -40.0 | 2 |
| 0178 | 78.3 | Spaliny B1S4 | °C | 7–8 | bez znaku | 0.1 | -40.0 | 3 |
| 0166 | 66.1 | MAF 2 | g/s | 3–4 | bez znaku | 0.03125 | 0.0 | 1 |
| 0167 | 67.1 | Płyn 2 | °C | 2 | bez znaku | 1.0 | -40.0 | 1 |
| 0168 | 68.1 | Dolot 2 | °C | 2 | bez znaku | 1.0 | -40.0 | 1 |
| 0179 | 79.0 | Spaliny B2S1 | °C | 1–2 | bez znaku | 0.1 | -40.0 | 0 |
| 0179 | 79.1 | Spaliny B2S2 | °C | 3–4 | bez znaku | 0.1 | -40.0 | 1 |
| 0179 | 79.2 | Spaliny B2S3 | °C | 5–6 | bez znaku | 0.1 | -40.0 | 2 |
| 0179 | 79.3 | Spaliny B2S4 | °C | 7–8 | bez znaku | 0.1 | -40.0 | 3 |
| 017C | 7C.0 | Temperatura DPF 1 | °C | 1–2 | bez znaku | 0.1 | -40.0 | 0 |
| 017C | 7C.1 | Temperatura DPF 2 | °C | 3–4 | bez znaku | 0.1 | -40.0 | 1 |
| 017C | 7C.2 | Temperatura DPF 3 | °C | 5–6 | bez znaku | 0.1 | -40.0 | 2 |
| 017C | 7C.3 | Temperatura DPF 4 | °C | 7–8 | bez znaku | 0.1 | -40.0 | 3 |
| 017F | 7F | Rozszerzony czas pracy silnika | s | 1–4 | bez znaku | 1.0 | 0.0 | 0 |
| 0184 | 84 | Powierzchnia kolektora | °C | 0 | bez znaku | 1.0 | -40.0 | — |
| 018D | 8D | Przepustnica G | % | 0 | bez znaku | 0.39215686274509803 | 0.0 | — |
| 018E | 8E | Moment tarcia | % | 0 | bez znaku | 1.0 | -125.0 | — |
| 01A2 | A2 | Dawka na cylinder | mg/suw | 0–1 | bez znaku | 0.03125 | 0.0 | — |
| 01A4 | A4 | Przełożenie skrzyni |  | 2–3 | bez znaku | 0.001 | 0.0 | 1 |
| 01A5 | A5 | Zadana dawka płynu SCR | % | 1 | bez znaku | 0.5 | 0.0 | 0 |
| 01A6 | A6 | Przebieg | km | 0–3 | bez znaku | 0.1 | 0.0 | — |
| ATRV | ATRV | Napięcie adaptera | V | — | — | — | — | — |
| ≈ | BOOST | Doładowanie netto | kPa | — | — | — | — | — |
| ≈ | AFR | AFR |  | — | — | — | — | — |
| ≈ | RATE | Spalanie z MAF | l/h | — | — | — | — | — |
| ≈ | NOW | Spalanie chwilowe | l/100 km | — | — | — | — | — |
| ≈ | AVG | Średnie spalanie | l/100 km | — | — | — | — | — |
| ≈ | RANGE | Zasięg | km | — | — | — | — | — |
| ≈ | TRIP | Dystans sesji | km | — | — | — | — | — |
| ≈ | USED | Zużyte paliwo | l | — | — | — | — | — |
| ≈ | TORQUE | Moment | Nm | — | — | — | — | — |
| ≈ | KW | Moc silnika | kW | — | — | — | — | — |

## Odczyty opisowe i surowe

- 0100–01E0 co 0x20 odczytują maski. 0101 i 0141 podają gotowość, 0102 kod wyzwalający, 0103 stan układu paliwowego, 0112 powietrze wtórne, 011E PTO, 0151 rodzaj paliwa. 017A/7B pozostają w HEX. Nieznany PID z maski można odczytać ręcznie.
- 02 PID 00 daje Freeze Frame 0. 03, 07 i 0A zwracają kody DTC. 04 jest oddzielną operacją po potwierdzeniu. 06 MID na CAN daje testy z wartościami i limitami w skali surowej.
- 0902, 0904, 0906, 090A, 0908 i 090B zwracają identyfikację i liczniki. UDS na CAN obejmuje 1902FF, 22F190, 22F187, 22F189, 22F18C i ręczne odczyty 22.
- Szacunki BOOST = MAP − ciśnienie atmosferyczne, AFR = lambda × AFR stechiometryczny. RATE opiera się na MAF, gęstości paliwa i AFR. Jeśli nie ma zmierzonej lambdy, obliczenie RATE zakłada lambda 1. Pierwszeństwo ma bezpośredni przepływ z 015E. Przepływ i prędkość integrowane są metodą trapezów. Wyliczenia chwilowe wymagają ruchu, średnia wymaga wspólnych próbek na odcinku min. 50 m. Zasięg wymaga pojemności zbiornika, poziomu i średniej. Dla profilu LPG zasięg jest wyłączony. Moment i moc opierają się na 0162, 0163 i 010C.
