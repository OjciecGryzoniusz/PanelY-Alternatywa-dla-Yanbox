package pl.calisil.panel;

import java.util.*;

final class Faults {
    static String code(int a,int b) {
        return ""+"PCBU".charAt(a>>6)+(a>>4&3)+Frames.hex(a).charAt(1)+Frames.hex(b);
    }
    static String describe(String code){
        if(code.length()!=5)return "Kod sterownika · sprawdź dokumentację";
        switch(code){
            case "P0010":return "Obwód nastawnika wałka A, bank 1";
            case "P0011":return "Rozrząd A zbyt wczesny, bank 1";
            case "P0016":return "Korelacja położenia wału i wałka A, bank 1";
            case "P0087":return "Za niskie ciśnienie paliwa w szynie";
            case "P0088":return "Za wysokie ciśnienie paliwa w szynie";
            case "P0100":return "Obwód przepływomierza MAF";
            case "P0101":return "MAF poza zakresem pracy";
            case "P0102":return "Niski sygnał MAF";
            case "P0103":return "Wysoki sygnał MAF";
            case "P0106":return "Nieprawidłowy zakres MAP / BARO";
            case "P0107":return "Niski sygnał MAP";
            case "P0108":return "Wysoki sygnał MAP";
            case "P0112":return "Niski sygnał temperatury dolotu IAT";
            case "P0113":return "Wysoki sygnał temperatury dolotu IAT";
            case "P0117":return "Niski sygnał czujnika temperatury płynu";
            case "P0118":return "Wysoki sygnał czujnika temperatury płynu";
            case "P0121":return "Czujnik przepustnicy / pedału A poza zakresem";
            case "P0128":return "Temperatura płynu poniżej progu termostatu";
            case "P0130":return "Obwód sondy lambda B1S1";
            case "P0131":return "Niskie napięcie sondy B1S1";
            case "P0132":return "Wysokie napięcie sondy B1S1";
            case "P0133":return "Powolna reakcja sondy B1S1";
            case "P0134":return "Brak aktywności sondy B1S1";
            case "P0135":return "Obwód grzałki sondy B1S1";
            case "P0136":return "Obwód sondy B1S2";
            case "P0141":return "Obwód grzałki sondy B1S2";
            case "P0171":case "P0174":return "Mieszanka uboga, bank "+(code.endsWith("1")?1:2);
            case "P0172":case "P0175":return "Mieszanka bogata, bank "+(code.endsWith("2")?1:2);
            case "P0217":return "Nadmierna temperatura silnika";
            case "P0234":return "Nadmierne doładowanie";
            case "P0299":return "Niedostateczne doładowanie";
            case "P0300":return "Losowe lub wielokrotne wypadanie zapłonów";
            case "P0325":return "Obwód czujnika spalania stukowego 1";
            case "P0335":return "Obwód czujnika położenia wału A";
            case "P0340":return "Obwód czujnika wałka rozrządu A";
            case "P0400":return "Nieprawidłowy przepływ EGR";
            case "P0401":return "Niewystarczający przepływ EGR";
            case "P0402":return "Nadmierny przepływ EGR";
            case "P0403":return "Obwód sterowania EGR";
            case "P0404":return "EGR poza zakresem";
            case "P0420":case "P0430":return "Sprawność katalizatora poniżej progu, bank "+(code.equals("P0420")?1:2);
            case "P0440":return "Usterka EVAP";
            case "P0441":return "Niewłaściwe odpowietrzanie EVAP";
            case "P0442":return "Mała nieszczelność EVAP";
            case "P0455":return "Duża nieszczelność EVAP";
            case "P0500":return "Sygnał prędkości pojazdu";
            case "P0505":return "Sterowanie biegiem jałowym";
            case "P0506":return "Za niskie obroty jałowe";
            case "P0507":return "Za wysokie obroty jałowe";
            case "P0562":return "Zbyt niskie napięcie instalacji";
            case "P0563":return "Zbyt wysokie napięcie instalacji";
            case "P0700":return "Sterownik skrzyni żąda włączenia MIL";
            case "P2002":return "Niska skuteczność DPF, bank 1";
            case "P2463":return "Nagromadzenie sadzy w DPF";
            case "U0100":return "Utrata komunikacji ze sterownikiem silnika";
            case "U0101":return "Utrata komunikacji ze sterownikiem skrzyni";
            case "U0121":return "Utrata komunikacji z ABS";
            case "U0155":return "Utrata komunikacji z zespołem wskaźników";
        }
        if(code.matches("P03(0[1-9]|1[0-2])"))return "Wypadanie zapłonu, cylinder "+Integer.parseInt(code.substring(3));
        if(code.matches("P02(0[1-9]|1[0-2])"))return "Obwód wtryskiwacza, cylinder "+Integer.parseInt(code.substring(3));
        if(code.matches("P035[1-9]"))return "Obwód cewki zapłonowej "+(char)('A'+code.charAt(4)-'1');
        return (code.charAt(0)=='B'?"Nadwozie":code.charAt(0)=='C'?"Podwozie":code.charAt(0)=='U'?"Komunikacja":"Napęd")+" · brak potwierdzonego opisu";
    }
    static List<String> read(int[] data,boolean can){
        int pos=can?1:0;
        if(can && (data.length==0 || 1+2*data[0]!=data.length) || !can && (data.length==0 || data.length%2!=0))
            throw new IllegalArgumentException("Niezgodna długość DTC");
        List<String> result=new ArrayList<>();
        for(;pos<data.length;pos+=2)if(data[pos]+data[pos+1]!=0){
            String key=code(data[pos],data[pos+1]);result.add(key+" · "+describe(key));
        }
        return result;
    }
    static List<String> uds(int[] d){
        if(d.length<1||(d.length-1)%4!=0)throw new IllegalArgumentException("Długość DTC UDS");
        List<String> result=new ArrayList<>();
        for(int i=1;i<d.length;i+=4){
            StringBuilder flags=new StringBuilder();
            String[] labels={"aktywny","w tym cyklu","oczekujący","potwierdzony","bez testu od kasowania","od kasowania","bez testu w cyklu","żądanie lampki"};
            for(int bit=0;bit<8;bit++)if((d[i+3]&d[0]&(1<<bit))!=0)flags.append(" · ").append(labels[bit]);
            result.add("UDS "+Frames.hex(d[i])+Frames.hex(d[i+1])+Frames.hex(d[i+2])+" ["+Frames.hex(d[i+3])+"]"+flags);
        }
        return result;
    }
}

