package it.diego.demetra;

import android.bluetooth.*;
import android.bluetooth.le.*;
import android.os.*;
import java.util.UUID;
import java.util.Collections;
import java.util.HashSet;
import java.nio.charset.StandardCharsets;

// Tutto lo stato GATT viene gestito sul thread principale, una richiesta per volta.
final class BleLink extends BluetoothGattCallback {
    private static UUID uuid(int n){
        return UUID.fromString("da37200"+n+"-85f9-41e6-b064-a38741fe14dc");
    }
    private final MainActivity ui;
    private final Handler h=new Handler(Looper.getMainLooper());
    private final HashSet<String> found=new HashSet<>();
    private BluetoothLeScanner scanner;
    private BluetoothGatt gatt;
    private BluetoothGattCharacteristic state,select;
    private boolean closed;
    private int sent=-1;
    private final Runnable timeout=()->fail("Tempo scaduto. Avvia una nuova ricerca.");
    private final Runnable finishScan=this::finishSearch;
    private void finishSearch(){
        stopScan();
        ui.status.setText(found.isEmpty()?"Nessuna Demetra trovata":"Scegli una scheda");
    }
    BleLink(MainActivity activity){ ui=activity; }

    private final ScanCallback scan=new ScanCallback(){
        @Override public void onScanResult(int type,ScanResult result){
            if(closed || scanner==null)return;
            BluetoothDevice device=result.getDevice();
            String address=device.getAddress();
            if(found.add(address)) ui.addDevice(address,()->connect(device));
        }
        @Override public void onScanFailed(int code){
            if(!closed)fail("Ricerca non riuscita ("+code+"). Riprova tra poco.");
        }
    };
    void start(){
        BluetoothAdapter adapter=ui.getSystemService(BluetoothManager.class).getAdapter();
        if(adapter==null || !adapter.isEnabled() || (scanner=adapter.getBluetoothLeScanner())==null){
            fail("Attiva il Bluetooth e riprova.");
            return;
        }
        ui.status.setText("Cerco Demetra via Bluetooth…");
        ScanFilter filter=new ScanFilter.Builder().setServiceUuid(new ParcelUuid(uuid(1))).build();
        scanner.startScan(Collections.singletonList(filter),
            new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),scan);
        h.postDelayed(finishScan,10000);
    }
    private void stopScan(){
        h.removeCallbacks(finishScan);
        if(scanner!=null){
            try{ scanner.stopScan(scan); }catch(SecurityException ignored){}
            scanner=null;
        }
    }
    void close(){
        closed=true;
        stopScan();
        h.removeCallbacksAndMessages(null);
        if(gatt!=null){
            try{ gatt.disconnect(); gatt.close(); }catch(SecurityException ignored){}
            gatt=null;
        }
    }
    private void fail(String reason){
        close();
        ui.bleError(reason);
    }
    private void connect(BluetoothDevice device){
        if(closed || gatt!=null)return;
        stopScan();
        ui.devices.removeAllViews();
        ui.status.setText("Connessione a Demetra…");
        gatt=device.connectGatt(ui,false,this,BluetoothDevice.TRANSPORT_LE,
            BluetoothDevice.PHY_LE_1M_MASK,h);
        h.postDelayed(timeout,12000);
    }
    @Override public void onConnectionStateChange(BluetoothGatt g,int code,int next){
        if(closed)return;
        if(code!=0 || next==BluetoothProfile.STATE_DISCONNECTED) fail("Bluetooth disconnesso. Cerca di nuovo.");
        else if(next==BluetoothProfile.STATE_CONNECTED && !g.discoverServices()) fail("Servizi non disponibili");
    }
    @Override public void onServicesDiscovered(BluetoothGatt g,int code){
        if(closed)return;
        BluetoothGattService service=g.getService(uuid(1));
        if(code!=0 || service==null || (state=service.getCharacteristic(uuid(2)))==null
            || (select=service.getCharacteristic(uuid(3)))==null){
            fail("Servizio Demetra assente");
            return;
        }
        h.removeCallbacks(timeout);
        nextRequest();
    }
    private void nextRequest(){
        if(closed)return;
        sent=ui.pending;
        if(sent<0){ read(); return; }
        select.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
        select.setValue(ui.command(sent));
        h.postDelayed(timeout,6000);
        if(!gatt.writeCharacteristic(select))fail("Invio non riuscito");
    }
    @Override public void onCharacteristicWrite(BluetoothGatt g,BluetoothGattCharacteristic c,int code){
        if(closed)return;
        h.removeCallbacks(timeout);
        if(code!=0)fail("Scrittura rifiutata");
        else h.postDelayed(this::read,450);
    }
    private void read(){
        if(closed)return;
        h.postDelayed(timeout,6000);
        if(!gatt.readCharacteristic(state))fail("Lettura non riuscita");
    }
    @Override public void onCharacteristicRead(BluetoothGatt g,BluetoothGattCharacteristic c,int code){
        if(closed)return;
        h.removeCallbacks(timeout);
        if(code!=0 || c.getValue()==null){ fail("Lettura Bluetooth fallita"); return; }
        String[] data=new String(c.getValue(),StandardCharsets.US_ASCII).split("\\|");
        if(data.length!=18 || !"DM3".equals(data[0])){fail("Verifica il firmware Demetra 0.4");return;}
        ui.showState(data,sent);
        h.postDelayed(this::nextRequest,1000);
    }
}
