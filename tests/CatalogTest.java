package it.diego.demetra;

import java.io.FileOutputStream;
import java.util.HashSet;

public final class CatalogTest {
    public static void main(String[] args) throws Exception {
        HashSet<String> codes=new HashSet<>();
        int[] counts=new int[8];
        try(FileOutputStream file=new FileOutputStream(args[0])){
            for(int i=0;i<Catalog.BASE;i++){
                if(i==Catalog.CUSTOM)continue;
                assert Catalog.valid(Catalog.values[i]);
                assert !Catalog.scientific[i].isEmpty() && !Catalog.tips[i].isEmpty();
                assert Catalog.codes[i].matches("[A-Z0-9]{1,6}");
                assert codes.add(Catalog.codes[i]);
                counts[Catalog.category[i]]++;
                assert Catalog.matches(i,Catalog.scientific[i],-1,-1);
                file.write(Catalog.command(i,Catalog.values[i]));
            }
            assert codes.size()==80;
            for(int n:counts)assert n>0;
            assert Catalog.matches(0,"FICUS ginseng",1,0);
            assert !Catalog.matches(0,"FICUS",2,0);
            assert !Catalog.matches(0,"FICUS",1,1);
            assert Catalog.matches(13,"rosmarinus",-1,-1);
            assert Catalog.matches(35,"te fukien",-1,-1);
            int i=Catalog.BASE;
            Catalog.personal(i,"MIA","La mia pianta",6,new int[]{20,40,9,15,2,72});
            assert Catalog.matches(i,"MIA pianta",0,1);
            file.write(Catalog.command(i,Catalog.values[i]));
        }
        System.out.println("OK: 80 piante, filtri, sinonimi, profilo personale, DM3");
    }
}
