package pl.calisil.panel;

import java.util.*;

public final class PidList {
    public static void main(String[] args) {
        Set<String> ids=new HashSet<>();
        for(Pids.Def d:Pids.all.values())if(d.size>0)ids.add(d.cmd);
        System.out.println("# Pola diagnostyki OBD\n");
        System.out.println("Katalog zawiera "+Pids.all.size()+" pól. Obejmuje "+ids.size()+" różnych PID-ów liczbowych trybu 01, odczyt napięcia adaptera i oszacowania. Jeden PID może dostarczyć kilka pól. Dostępność w konkretnym aucie wyznaczają maski ECU. Dodatkowe odpowiedzi tekstowe, maski i raporty są opisane poniżej.\n");
        System.out.println("Dane po identyfikatorze są numerowane od zera. Liczba jest odczytywana w kolejności big-endian. Wynik otrzymujemy, mnożąc ją przez skalę i dodając przesunięcie. Brak danych lub bitu dostępności powoduje pominięcie odczytu. Wartość FF korekty w 0114–011B oznacza brak korekty.\n");
        System.out.println("| Żądanie | Klucz | Nazwa | Jednostka | Bajty | Liczba | Skala | Dodaj | Wymagany bit A |\n|---|---|---|---|---|---|---|---|---|");
        for(Pids.Def d:Pids.all.values()){
            String value=d.size==0?d.id.equals("ATRV")?"ATRV":"≈":d.cmd;
            String bytes=d.size==0?"—":d.size==1?""+d.off:d.off+"–"+(d.off+d.size-1);
            String calc=d.size==0?"— | — | — | —":(d.signed?"ze znakiem":"bez znaku")+" | "+d.factor+" | "+d.bias+" | "+(d.bit<0?"—":d.bit);
            System.out.println("| "+value+" | "+d.id+" | "+d.name+" | "+d.unit+" | "+bytes+" | "+calc+" |");
        }
        System.out.println("\n## Odczyty opisowe i surowe\n");
        System.out.println("- 0100–01E0 co 0x20 odczytują maski. 0101 i 0141 podają gotowość, 0102 kod wyzwalający, 0103 stan układu paliwowego, 0112 powietrze wtórne, 011E PTO, 0151 rodzaj paliwa. 017A/7B pozostają w HEX. Nieznany PID z maski można odczytać ręcznie.");
        System.out.println("- 02 PID 00 daje Freeze Frame 0. 03, 07 i 0A zwracają kody DTC. 04 jest oddzielną operacją po potwierdzeniu. 06 MID na CAN daje testy z wartościami i limitami w skali surowej.");
        System.out.println("- 0902, 0904, 0906, 090A, 0908 i 090B zwracają identyfikację i liczniki. UDS na CAN obejmuje 1902FF, 22F190, 22F187, 22F189, 22F18C i ręczne odczyty 22.");
        System.out.println("- Szacunki BOOST = MAP − ciśnienie atmosferyczne, AFR = lambda × AFR stechiometryczny. RATE opiera się na MAF, gęstości paliwa i AFR. Jeśli nie ma zmierzonej lambdy, obliczenie RATE zakłada lambda 1. Pierwszeństwo ma bezpośredni przepływ z 015E. Przepływ i prędkość integrowane są metodą trapezów. Wyliczenia chwilowe wymagają ruchu, średnia wymaga wspólnych próbek na odcinku min. 50 m. Zasięg wymaga pojemności zbiornika, poziomu i średniej. Dla profilu LPG zasięg jest wyłączony. Moment i moc opierają się na 0162, 0163 i 010C.");
    }
}
