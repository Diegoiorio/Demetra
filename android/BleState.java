package it.diego.demetra;

import java.nio.charset.StandardCharsets;

final class BleState {
    private static final String[] labels={
        "Monitoraggio",
    "Irrigazione",
    "Assorbimento",
    "Attesa limite",
    "Errore",
    "Importa da app",
    "Stop manuale",
    "Diagnostica",
    "Calibrazione ADC",
    "Calibrazione pompa",
    "Avvio sicuro",
    "Attesa ARM",
    "Limite dosi raggiunto",
    "Pompa non calibrata",
    "Durata dose non valida",
    "Avvio pompa rifiutato",
    "Errore registrazione dose",
    "Umidita non aumenta",
    "ADC non calibrato",
    "ADC fuori range",
    "Guasto simulato",
    "Errore sensore",
    "Umidita non valida",
    "Sconosciuto"
    };
    private static String num(int n){return Integer.toString(n);}
    static String[] decode(byte[] b){
        if(b==null || b.length==0)return null;
        if((b[0]&255)!=0xD4){
            // Le versioni 0.4 precedenti inviavano la stessa riga testuale del Wi-Fi.
            String[] old=new String(b,StandardCharsets.US_ASCII).split("\\|");
            return old.length==18 && old[0].equals("DM3")?old:null;
        }
        if(b.length!=21)return null;
        int code=b[17]&127,legacy=((b[13]&255)>>>3)-1;
        if(code>=labels.length || legacy>22)return null;
        String[] data=new String[18];
        data[0]="DM3";
        int n=0;
        while(n<6 && b[n+1]!=0)n++;
        data[1]=new String(b,1,n,StandardCharsets.US_ASCII);
        data[2]=num(b[14]==-1?-1:b[14]&255);
        for(int i=0;i<6;i++)data[10+i]=num(b[7+i]&255);
        data[3]=legacy==0?num(Catalog.values[0][0]):data[10];
        data[4]=legacy==0?num(Catalog.values[0][1]):data[11];
        data[5]=num(b[18]&255);
        data[6]=num((b[15]&255)+256*(b[16]&255));
        data[7]=labels[code];
        data[8]=b[17]<0?"1":"0";
        data[9]=num((b[19]&255)+256*(b[20]&255));
        data[16]=num(b[13]&7);
        data[17]=num(legacy);
        return data;
    }
}
