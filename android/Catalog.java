package it.diego.demetra;

final class Catalog {
    static final int CUSTOM=3, BASE=81, SIZE=BASE+100;
    static final String[] categories={"Casa","Bonsai","Succulente","Aromatiche","Fiori","Orto","Frutta","Tropicali"};
    static final String[] waters={"Basso","Medio","Alto"};
    static final String[] habitats={"Interno","Esterno","Interno o esterno"};
    static final String[] codes=new String[SIZE], names=new String[SIZE], groups=new String[SIZE],
        scientific=new String[SIZE], aliases=new String[SIZE], light=new String[SIZE],
        temp=new String[SIZE], tips=new String[SIZE];
    static final int[] category=new int[SIZE], habitat=new int[SIZE];
    static final int[][] values=new int[SIZE][6];
    private static void plant(int id,int group,String code,String name,String latin,String other,
                              String env,String sun,String degrees,int[] params,String tip){
        category[id]=group; groups[id]=categories[group]; codes[id]=code; names[id]=name;
        scientific[id]=latin;aliases[id]=other;temp[id]=degrees;values[id]=params;tips[id]=tip;
        habitat[id]="IEB".indexOf(env);
        light[id]=sun.equals("S")?"Sole diretto":sun.equals("M")?"Mezz’ombra":
            sun.equals("L")?"Luce intensa indiretta":"Luce diffusa";
    }
    static int water(int[] v){return v[0]<27?0:v[0]<39?1:2;}
    static String watering(int id){
        if(id==7)return "Attendi che la corteccia sia quasi asciutta e lascia scolare.";
        if(category[id]==2)return "Lascia asciugare la zolla. Riduci durante il riposo.";
        switch(water(values[id])){
            case 0:return "Attendi che il substrato si asciughi in buona parte.";
            case 1:return "Controlla lo strato superficiale e bagna quando asciuga.";
            default:return "Mantieni una leggera umidità uniforme, evitando ristagni.";
        }
    }
    static {
        plant(0,1,"FICUS","Ficus bonsai","Ficus microcarpa","Ginseng","I","L","18–26",new int[]{35,60,15,20,2,100},"Evita gli spostamenti improvvisi e le correnti fredde.");
        plant(1,0,"POTHOS","Pothos","Epipremnum aureum","Potos, Scindapsus","I","D","18–27",new int[]{30,55,20,20,2,120},"Cima i tralci per infoltire il vaso.");
        plant(2,2,"ALOE","Aloe vera","Aloe vera","Aloe barbadensis","B","S","15–28",new int[]{15,30,10,30,24,30},"Bagna il terriccio evitando il centro della rosetta.");
        plant(3,0,"CUSTOM","Personalizzata","","","B","","",new int[]{30,50,15,20,2,80},"");
        plant(4,7,"MONST","Monstera","Monstera deliciosa","Costola di Adamo","I","L","18–28",new int[]{32,56,18,25,4,100},"Offri alle radici aeree un tutore poroso.");
        plant(5,0,"SANSE","Sansevieria","Dracaena trifasciata","Sansevieria trifasciata, lingua di suocera","I","D","16–28",new int[]{14,30,10,35,24,30},"Usa un vaso forato e riduci le bagnature in inverno.");
        plant(6,0,"SPATI","Spatifillo","Spathiphyllum wallisii","Giglio della pace","I","D","18–26",new int[]{43,65,18,20,3,110},"Svuota il sottovaso dopo ogni bagnatura.");
        plant(7,4,"ORCHID","Orchidea Phalaenopsis","Phalaenopsis","Orchidea farfalla","I","L","18–28",new int[]{23,45,12,30,12,48},"In corteccia controlla le radici argentee. La percentuale della sonda è poco indicativa.");
        plant(8,0,"ZAMIA","Zamioculcas","Zamioculcas zamiifolia","Pianta ZZ","I","D","18–28",new int[]{18,36,10,35,18,40},"I rizomi trattengono acqua. Lascia asciugare bene il vaso.");
        plant(9,0,"FELCE","Felce di Boston","Nephrolepis exaltata","Nefrolepide","I","D","16–24",new int[]{48,68,18,15,2,120},"Tienila lontana da termosifoni e aria secca.");
        plant(10,0,"EDERA","Edera","Hedera helix","Edera comune","B","M","10–22",new int[]{34,55,15,20,4,90},"Preferisce ambienti freschi e ventilati.");
        plant(11,3,"BASIL","Basilico","Ocimum basilicum","Basilico genovese","B","S","18–28",new int[]{45,65,20,15,2,120},"Cima sopra una coppia di foglie per stimolare nuovi getti.");
        plant(12,3,"MENTA","Menta","Mentha spicata","Mentastro verde","B","M","14–26",new int[]{48,70,20,15,2,120},"Dedicale un vaso separato per contenere gli stoloni.");
        plant(13,3,"ROSMAR","Rosmarino","Salvia rosmarinus","Rosmarinus officinalis","E","S","12–28",new int[]{20,40,12,30,10,48},"Mescola inerti al substrato per favorire il drenaggio.");
        plant(14,3,"SALVIA","Salvia","Salvia officinalis","Salvia comune","E","S","12–26",new int[]{23,42,12,25,8,60},"Evita umidità persistente attorno al colletto.");
        plant(15,3,"TIMO","Timo","Thymus vulgaris","Timo comune","E","S","12–28",new int[]{18,36,10,30,12,40},"Scegli un vaso molto drenante in piena luce.");
        plant(16,3,"LAVAND","Lavanda","Lavandula angustifolia","Lavanda vera","E","S","12–28",new int[]{18,38,12,30,12,48},"Pota dopo la fioritura evitando il legno vecchio.");
        plant(17,4,"GERAN","Geranio","Pelargonium × hortorum","Geranio zonale","E","S","15–26",new int[]{28,50,15,20,5,90},"Elimina i fiori secchi e lascia asciugare la superficie.");
        plant(18,4,"CICLAM","Ciclamino","Cyclamen persicum","Ciclamino persiano","B","M","10–18",new int[]{36,56,12,20,4,72},"Bagna dal bordo e riduci durante il riposo estivo.");
        plant(19,4,"PETUN","Petunia","Petunia × atkinsiana","Surfinia","E","S","16–27",new int[]{40,62,20,15,3,120},"Controlla spesso i cestini sospesi durante il caldo.");
        plant(20,4,"ROSA","Rosa nana","Rosa chinensis","Rosa miniatura","E","S","15–26",new int[]{38,60,18,20,3,108},"Bagna alla base e lascia aria tra i rami.");
        plant(21,2,"CACTUS","Cactus","Mammillaria elongata","Cactus ditale","B","S","15–30",new int[]{10,25,8,40,24,24},"In riposo fresco e asciutto sospendi il programma estivo.");
        plant(22,2,"CRASS","Crassula ovata","Crassula ovata","Albero di giada","B","S","16–27",new int[]{16,34,10,35,18,40},"Le foglie carnose sono riserve idriche.");
        plant(23,0,"DRAC","Dracena","Dracaena reflexa var. angustifolia","Dracaena marginata","I","L","18–26",new int[]{28,49,15,20,5,90},"Evita il ristagno nei coprivasi.");
        plant(24,0,"BENJ","Ficus benjamin","Ficus benjamina","Fico piangente","I","L","18–26",new int[]{32,53,15,20,5,90},"Proteggilo dalle correnti fredde.");
        plant(25,0,"ELAST","Ficus elastica","Ficus elastica","Pianta della gomma","I","L","18–28",new int[]{28,49,15,20,5,90},"Pulisci le foglie grandi con un panno umido.");
        plant(26,0,"PILEA","Pilea","Pilea peperomioides","Pianta delle monete","I","L","16–24",new int[]{30,51,15,20,5,90},"Ruota il vaso per una crescita simmetrica.");
        plant(27,0,"FALAN","Falangio","Chlorophytum comosum","Nastrino, pianta ragno","I","D","15–26",new int[]{33,54,15,20,5,90},"I ciuffi sugli stoloni si possono far radicare.");
        plant(28,0,"ASPID","Aspidistra","Aspidistra elatior","Pianta di piombo","I","D","12–24",new int[]{25,46,12,30,10,48},"In poca luce aspetta più a lungo tra le bagnature.");
        plant(29,0,"PEPER","Peperomia","Peperomia obtusifolia","Peperomia foglia tonda","I","L","18–26",new int[]{24,45,12,30,10,48},"Le foglie spesse tollerano brevi periodi asciutti.");
        plant(30,0,"KENT","Kenzia","Howea forsteriana","Kentia","I","D","16–26",new int[]{32,53,15,20,5,90},"Tieni le fronde lontane dal vetro molto caldo.");
        plant(31,0,"TRAD","Tradescantia","Tradescantia zebrina","Erba miseria","I","L","16–26",new int[]{30,51,15,20,5,90},"Pizzica le cime dei fusti allungati.");
        plant(32,1,"OLMO","Olmo cinese","Ulmus parvifolia","Bonsai olmo","E","S","12–26",new int[]{38,59,18,20,3,108},"Controlla spesso il vaso basso nelle giornate ventose.");
        plant(33,1,"ACERO","Acero giapponese","Acer palmatum","Bonsai acero","E","M","12–24",new int[]{43,64,18,20,3,108},"Ripara le foglie dal sole pomeridiano estivo.");
        plant(34,1,"GINEP","Ginepro","Juniperus procumbens","Bonsai ginepro","E","S","10–26",new int[]{26,47,12,30,10,48},"Coltivalo fuori anche durante il riposo invernale.");
        plant(35,1,"CARMO","Carmona","Ehretia microphylla","Tè del Fukien","I","L","18–26",new int[]{38,59,18,20,3,108},"Mantieni stabili temperatura e luminosità.");
        plant(36,1,"OLIVO","Olivo bonsai","Olea europaea","Ulivo","E","S","14–30",new int[]{23,44,12,30,10,48},"Scegli un substrato granulare e molto drenante.");
        plant(37,1,"MELO","Melo bonsai","Malus halliana","Melo da fiore","E","S","12–25",new int[]{39,60,18,20,3,108},"Controlla l’umidità durante la crescita dei frutti.");
        plant(38,1,"ZELK","Zelkova","Zelkova serrata","Olmo giapponese","E","M","12–25",new int[]{40,61,18,20,3,108},"Evita che la zolla si asciughi completamente in estate.");
        plant(39,2,"ECHEV","Echeveria","Echeveria elegans","Rosa di pietra","B","S","15–26",new int[]{15,31,8,35,24,32},"Evita l’acqua fra le foglie della rosetta.");
        plant(40,2,"HAWOR","Haworthia","Haworthiopsis attenuata","Pianta zebra","I","L","16–26",new int[]{17,33,8,35,24,32},"Proteggila dal sole intenso dietro il vetro.");
        plant(41,2,"LITH","Lithops","Lithops lesliei","Sassi viventi","B","S","16–28",new int[]{10,26,8,35,24,32},"Durante la muta sospendi le bagnature. Richiede controllo manuale.");
        plant(42,2,"SEDUM","Sedum","Sedum morganianum","Coda di burro","B","L","15–27",new int[]{17,33,8,35,24,32},"Sposta il vaso con cautela per non perdere foglie.");
        plant(43,2,"AGAVE","Agave","Agave americana","Agave comune","E","S","14–30",new int[]{12,28,8,35,24,32},"Lascia spazio alle punte spinose.");
        plant(44,2,"KALAN","Kalanchoe","Kalanchoe blossfeldiana","Calancola","B","L","16–25",new int[]{20,41,12,30,10,48},"Rimuovi le infiorescenze appassite.");
        plant(45,2,"FICO","Fico d’India","Opuntia ficus-indica","Opunzia","E","S","16–30",new int[]{12,28,8,35,24,32},"Abitualo gradualmente al pieno sole.");
        plant(46,3,"PREZZ","Prezzemolo","Petroselinum crispum","Prezzemolo comune","B","M","12–24",new int[]{42,63,18,20,3,108},"Raccogli i gambi più esterni alla base.");
        plant(47,3,"ORIGA","Origano","Origanum vulgare","Origano comune","E","S","15–28",new int[]{21,42,12,30,10,48},"Taglia i rametti prima della piena fioritura.");
        plant(48,3,"CIPOL","Erba cipollina","Allium schoenoprasum","Cipollina","B","S","12–24",new int[]{40,61,18,20,3,108},"Taglia lasciando qualche centimetro alla base.");
        plant(49,3,"CORIA","Coriandolo","Coriandrum sativum","Cilantro","B","M","14–23",new int[]{38,59,18,20,3,108},"Riparalo dal caldo per ritardare la salita a seme.");
        plant(50,3,"MAGG","Maggiorana","Origanum majorana","Persia","E","S","16–27",new int[]{24,45,12,30,10,48},"Riparala dalle gelate.");
        plant(51,3,"MELIS","Melissa","Melissa officinalis","Cedronella","E","M","14–25",new int[]{36,57,15,20,5,90},"Cima spesso per ottenere foglie tenere.");
        plant(52,4,"AZAL","Azalea","Rhododendron simsii","Azalea indiana","B","M","12–20",new int[]{45,66,18,20,3,108},"Usa terriccio acido e acqua poco calcarea.");
        plant(53,4,"GARD","Gardenia","Gardenia jasminoides","Gelsomino del Capo","B","L","16–24",new int[]{42,63,18,20,3,108},"Mantieni la zolla uniforme durante la formazione dei boccioli.");
        plant(54,4,"BEGO","Begonia","Begonia cucullata","Begonietta","B","M","16–25",new int[]{33,54,15,20,5,90},"Bagna alla base senza inzuppare il colletto.");
        plant(55,4,"VIOLA","Viola del pensiero","Viola × wittrockiana","Pansè","E","M","8–18",new int[]{39,60,18,20,3,108},"Preferisce le stagioni fresche.");
        plant(56,4,"MARG","Margherita","Argyranthemum frutescens","Margherita delle Canarie","E","S","13–25",new int[]{34,55,15,20,5,90},"Elimina i capolini secchi per prolungare la fioritura.");
        plant(57,4,"ORTEN","Ortensia","Hydrangea macrophylla","Ortensia comune","E","M","14–24",new int[]{49,70,18,20,3,108},"Riparala dal sole forte delle ore centrali.");
        plant(58,4,"GERB","Gerbera","Gerbera jamesonii","Margherita del Transvaal","B","L","15–25",new int[]{32,53,15,20,5,90},"Mantieni asciutto il cuore della pianta.");
        plant(59,5,"POMOD","Pomodoro ciliegino","Solanum lycopersicum","Pachino, cherry","E","S","18–28",new int[]{43,64,18,20,3,108},"Usa un sostegno e limita gli sbalzi idrici.");
        plant(60,5,"CHILI","Peperoncino","Capsicum annuum","Chili","E","S","18–29",new int[]{34,55,15,20,5,90},"Proteggi dal freddo durante la fioritura.");
        plant(61,5,"LATT","Lattuga","Lactuca sativa","Insalata","E","M","10–22",new int[]{46,67,18,20,3,108},"Preferisce raccolte frequenti e temperature miti.");
        plant(62,5,"RUCOL","Rucola","Eruca vesicaria","Ruchetta","E","M","12–24",new int[]{39,60,18,20,3,108},"Semina a intervalli per scalare il raccolto.");
        plant(63,5,"ZUCCH","Zucchina","Cucurbita pepo","Zucchino","E","S","18–28",new int[]{47,68,18,20,3,108},"Serve un contenitore ampio. Ricalibra le dosi.");
        plant(64,5,"CETR","Cetriolo","Cucumis sativus","Cetriolino","E","S","18–28",new int[]{48,69,18,20,3,108},"Accompagna i tralci lungo una rete.");
        plant(65,5,"MELAN","Melanzana","Solanum melongena","Melanzana viola","E","S","20–29",new int[]{42,63,18,20,3,108},"Usa un vaso capiente e sostieni i rami carichi.");
        plant(66,5,"RAVA","Ravanello","Raphanus sativus","Rapanello","E","M","10–22",new int[]{40,61,18,20,3,108},"Evita sbalzi di umidità che spaccano le radici.");
        plant(67,5,"BIETA","Bietola","Beta vulgaris var. cicla","Bieta da coste","E","M","12–24",new int[]{42,63,18,20,3,108},"Preleva le foglie esterne e conserva il cuore.");
        plant(68,5,"SPINA","Spinacio","Spinacia oleracea","Spinaci","E","M","10–20",new int[]{44,65,18,20,3,108},"Preferisce giornate fresche e terriccio regolare.");
        plant(69,6,"LIMON","Limone","Citrus × limon","Limone in vaso","E","S","15–28",new int[]{32,53,15,20,5,90},"Ripara il vaso dalle gelate e dal vento freddo.");
        plant(70,6,"ARANC","Arancio","Citrus × sinensis","Arancia dolce","E","S","16–28",new int[]{33,54,15,20,5,90},"Lascia drenare tutta l’acqua in eccesso.");
        plant(71,6,"MAND","Mandarino","Citrus reticulata","Mandarancio","E","S","16–28",new int[]{31,52,15,20,5,90},"Controlla il fondo del vaso durante le piogge.");
        plant(72,6,"MIRT","Mirtillo","Vaccinium corymbosum","Mirtillo americano","E","M","12–24",new int[]{45,66,18,20,3,108},"Richiede substrato acido e acqua povera di calcare.");
        plant(73,6,"FRAGO","Fragola","Fragaria × ananassa","Fragolina","E","S","14–25",new int[]{41,62,18,20,3,108},"Tieni i frutti sollevati dal terriccio umido.");
        plant(74,6,"LAMP","Lampone","Rubus idaeus","Lampone rosso","E","M","12–24",new int[]{42,63,18,20,3,108},"Lega i tralci e proteggi le radici dal caldo.");
        plant(75,7,"STREL","Strelitzia","Strelitzia reginae","Uccello del paradiso","B","L","18–28",new int[]{31,52,15,20,5,90},"Aumenta gradualmente la luce diretta.");
        plant(76,7,"ALOCA","Alocasia","Alocasia amazonica","Orecchie di elefante","I","L","19–28",new int[]{40,61,18,20,3,108},"Riduci le bagnature se entra in riposo.");
        plant(77,7,"MUSA","Banano nano","Musa acuminata","Dwarf Cavendish","B","L","20–30",new int[]{46,67,18,20,3,108},"Proteggi le foglie larghe dalle correnti.");
        plant(78,7,"CALAT","Calathea","Goeppertia orbifolia","Calatea","I","D","18–26",new int[]{44,65,18,20,3,108},"Usa acqua poco mineralizzata e aria umida.");
        plant(79,7,"ANTUR","Anthurium","Anthurium andraeanum","Anturio","I","L","18–27",new int[]{35,56,15,20,5,90},"Mescola corteccia al terriccio per arieggiare le radici.");
        plant(80,7,"MARAN","Maranta","Maranta leuconeura","Pianta della preghiera","I","D","18–26",new int[]{42,63,18,20,3,108},"Le foglie si sollevano naturalmente di sera.");
    }
    static void personal(int i,String code,String name,int g,int[] v){
        plant(i,g,code,name,"","personale custom","B","","",v,"");
    }
    private static String normalize(String text){
        return java.text.Normalizer.normalize(text,java.text.Normalizer.Form.NFD)
            .replaceAll("\\p{M}+","").toLowerCase(java.util.Locale.ITALIAN)
            .replaceAll("[^a-z0-9]+"," ").trim();
    }
    static boolean matches(int i,String query,int waterFilter,int env){
        if(waterFilter>=0 && waterFilter!=water(values[i]))return false;
        if(env>=0 && habitat[i]!=2 && habitat[i]!=env)return false;
        if(query.trim().isEmpty())return true;
        String all=normalize(names[i]+" "+scientific[i]+" "+aliases[i]+" "+groups[i]+" "+
            codes[i]+" "+habitats[habitat[i]]+" "+waters[water(values[i])]+" "+light[i]+" "+tips[i]);
        for(String word:normalize(query).split(" "))if(!all.contains(word))return false;
        return true;
    }
    static byte[] command(int id,int[] v){
        byte[] frame=new byte[14];
        byte[] code=codes[id].getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        System.arraycopy(code,0,frame,0,code.length);
        frame[7]=(byte)category[id];
        for(int j=0;j<6;j++)frame[8+j]=(byte)v[j];
        return frame;
    }
    static int index(String code){
        for(int i=0;i<codes.length;i++) if(code.equals(codes[i]))return i;
        return -1;
    }
    static boolean valid(int[] v){
        return v.length==6 && v[0]>=1 && v[0]<v[1] && v[1]<=100 &&
            v[2]>=5 && v[2]<=25 && v[3]>=1 && v[3]<=120 && v[4]>=1 &&
            v[4]<=48 && v[5]>=v[2] && v[5]<=120;
    }
}
