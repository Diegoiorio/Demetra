package it.diego.demetra;

import java.io.DataInputStream;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;

public class BleStateTest {
    public static void main(String[] args) throws Exception {
        byte[] old="DM3|FICUS|61|35|60|15|15|Monitoraggio|0|100|35|60|15|20|2|100|1|-1".getBytes(StandardCharsets.US_ASCII);
        assert old.length==66 && BleState.decode(old)!=null;
        assert BleState.decode(new byte[]{(byte)0xd4})==null;
        Catalog.personal(Catalog.BASE,"MIA","La mia pianta",6,new int[]{20,40,9,15,2,72});
        try(DataInputStream in=new DataInputStream(new FileInputStream(args[0]))){
            for(int i=0;i<=Catalog.BASE;i++){
                if(i==Catalog.CUSTOM)continue;
                for(int h:new int[]{-1,0,61,100}){
                    byte[] packet=new byte[21];
                    in.readFully(packet);
                    String[] a=BleState.decode(packet);
                    assert a[1].equals(Catalog.codes[i]);
                    assert Integer.parseInt(a[2])==h;
                    assert a[6].equals("15");
                    assert a[7].equals(h<0?"ADC fuori range":"Monitoraggio");
                    assert a[8].equals(h>0?"1":"0");
                    assert Integer.parseInt(a[16])==Catalog.category[i] && a[17].equals("-1");
                    for(int j=0;j<6;j++)assert Integer.parseInt(a[10+j])==Catalog.values[i][j];
                }
            }
            assert in.read()==-1;
        }
        System.out.println("OK: 324 BLE frames, DM3 fallback, truncated packet");
    }
}
