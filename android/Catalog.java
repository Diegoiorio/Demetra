package it.diego.demetra;

final class Catalog {
    static final int CUSTOM=3;
    static final String[] codes={"FICUS","POTHOS","ALOE","CUSTOM","MONST","SANSE","SPATI","ORCHID","ZAMIA","FELCE","EDERA","BASIL","MENTA","ROSMAR","SALVIA","TIMO","LAVAND","GERAN","CICLAM","PETUN","ROSA","CACTUS","CRASS"};
    static final String[] names={"Ficus bonsai","Pothos","Aloe vera","Personalizzata","Monstera","Sansevieria","Spatifillo","Orchidea Phalaenopsis","Zamioculcas","Felce di Boston","Edera","Basilico","Menta","Rosmarino","Salvia","Timo","Lavanda","Geranio","Ciclamino","Petunia","Rosa nana","Cactus","Crassula ovata"};
    static final String[] groups={"Casa","Casa","Succulente","Custom","Casa","Succulente","Casa","Casa","Casa","Casa","Casa","Aromatiche","Aromatiche","Aromatiche","Aromatiche","Aromatiche","Balcone","Balcone","Balcone","Balcone","Balcone","Succulente","Succulente"};
    static final int[][] values={
        {35, 60, 15, 20, 2, 100}, // Ficus bonsai
        {30, 55, 20, 20, 2, 120}, // Pothos
        {15, 30, 10, 30, 24, 30}, // Aloe vera
        {30, 50, 15, 20, 2, 80}, // Personalizzata
        {32, 56, 18, 25, 4, 100}, // Monstera
        {14, 30, 10, 35, 24, 30}, // Sansevieria
        {43, 65, 18, 20, 3, 110}, // Spatifillo
        {23, 45, 12, 30, 12, 48}, // Orchidea Phalaenopsis
        {18, 36, 10, 35, 18, 40}, // Zamioculcas
        {48, 68, 18, 15, 2, 120}, // Felce di Boston
        {34, 55, 15, 20, 4, 90}, // Edera
        {45, 65, 20, 15, 2, 120}, // Basilico
        {48, 70, 20, 15, 2, 120}, // Menta
        {20, 40, 12, 30, 10, 48}, // Rosmarino
        {23, 42, 12, 25, 8, 60}, // Salvia
        {18, 36, 10, 30, 12, 40}, // Timo
        {18, 38, 12, 30, 12, 48}, // Lavanda
        {28, 50, 15, 20, 5, 90}, // Geranio
        {36, 56, 12, 20, 4, 72}, // Ciclamino
        {40, 62, 20, 15, 3, 120}, // Petunia
        {38, 60, 18, 20, 3, 108}, // Rosa nana
        {10, 25, 8, 40, 24, 24}, // Cactus
        {16, 34, 10, 35, 18, 40}, // Crassula ovata
    };
    static int index(String code){
        for(int i=0;i<codes.length;i++) if(codes[i].equals(code))return i;
        return -1;
    }
    static boolean valid(int[] v){
        return v.length==6 && v[0]>=1 && v[0]<v[1] && v[1]<=100 &&
            v[2]>=5 && v[2]<=25 && v[3]>=1 && v[3]<=120 && v[4]>=1 &&
            v[4]<=48 && v[5]>=v[2] && v[5]<=120;
    }
}
