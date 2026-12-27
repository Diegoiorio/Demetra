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
    private int sent=-1, readFailures;
    private String address;
    private final String target;
    private final Runnable timeout=()->fail("Tempo BLE scaduto");
    private final Runnable finishScan=this::finishSearch;
    private void finishSearch(){
        stopScan();
        if(target!=null || found.isEmpty()){
            fail(target==null?"Nessuna Demetra trovata":"Scheda non raggiungibile");
            return;
        }
        ui.status.setText("Scegli una scheda");
    }
    BleLink(MainActivity activity,String preferred){ ui=activity;target=preferred; }

    private final ScanCallback scan=new ScanCallback(){
        @Override public void onScanResult(int type,ScanResult result){
            if(closed || scanner==null)return;
            BluetoothDevice device=result.getDevice();
            String address=device.getAddress();
            if(address.equals(target)){connect(device);return;}
            if(found.add(address)) ui.addDevice(address,()->{ui.selectDevice(address);connect(device);});
        }
        @Override public void onScanFailed(int code){
            if(!closed && scanner!=null)fail("Ricerca BLE fallita ("+code+")");
        }
    };
    void start(boolean direct){
        BluetoothManager manager=ui.getSystemService(BluetoothManager.class);
        BluetoothAdapter adapter=manager==null?null:manager.getAdapter();
        if(adapter==null || !adapter.isEnabled() || (scanner=adapter.getBluetoothLeScanner())==null){
            fail("Attiva il Bluetooth e riprova.");
            return;
        }
        if(direct && target!=null && BluetoothAdapter.checkBluetoothAddress(target)){
            scanner=null;
            connect(adapter.getRemoteDevice(target));
            return;
        }
        ui.status.setText(target==null?"Cerco Demetra via Bluetooth…":"Cerco la tua Demetra…");
        ScanFilter filter=new ScanFilter.Builder().setServiceUuid(new ParcelUuid(uuid(1))).build();
        scanner.startScan(Collections.singletonList(filter),
            new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(),scan);
        h.postDelayed(finishScan,10000);
    }
    private void stopScan(){
        h.removeCallbacks(finishScan);
        if(scanner!=null){
            try{ scanner.stopScan(scan); }catch(SecurityException|IllegalStateException ignored){}
            scanner=null;
        }
    }
    void close(){
        if(closed)return;
        closed=true;
        stopScan();
        h.removeCallbacksAndMessages(null);
        if(gatt!=null){
            try{gatt.disconnect();}catch(SecurityException ignored){}
            try{gatt.close();}catch(SecurityException ignored){}
            gatt=null;
        }
    }
    private void fail(String reason){
        if(closed)return;
        close();
        ui.retryBle(this,reason);
    }
    private void connect(BluetoothDevice device){
        if(closed || gatt!=null)return;
        stopScan();
        address=device.getAddress();
        ui.devices.removeAllViews();
        ui.status.setText("Connessione a Demetra…");
        try{
            gatt=device.connectGatt(ui,false,this,BluetoothDevice.TRANSPORT_LE,
                BluetoothDevice.PHY_LE_1M_MASK,h);
        }catch(SecurityException|IllegalStateException ex){fail("Bluetooth non disponibile");return;}
        if(gatt==null){fail("Apertura BLE fallita");return;}
        h.postDelayed(timeout,12000);
    }
    @Override public void onConnectionStateChange(BluetoothGatt g,int code,int next){
        if(closed)return;
        if(code!=0 || next==BluetoothProfile.STATE_DISCONNECTED){
            fail("Bluetooth disconnesso (GATT "+code+")");
        }else if(next==BluetoothProfile.STATE_CONNECTED){
            h.removeCallbacks(timeout);
            h.postDelayed(timeout,10000);
            try{if(!g.discoverServices())fail("Servizi non disponibili");}
            catch(SecurityException ex){fail("Autorizzazione Bluetooth mancante");}
        }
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
        try{if(!gatt.writeCharacteristic(select))fail("Invio non riuscito");}
        catch(SecurityException ex){fail("Autorizzazione Bluetooth mancante");}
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
        try{if(!gatt.readCharacteristic(state))retryRead("Lettura non avviata");}
        catch(SecurityException ex){fail("Autorizzazione Bluetooth mancante");}
    }
    private void retryRead(String reason){
        h.removeCallbacks(timeout);
        if(++readFailures<=2)h.postDelayed(this::read,350L*readFailures);
        else fail(reason);
    }
    @Override public void onCharacteristicRead(BluetoothGatt g,BluetoothGattCharacteristic c,int code){
        if(closed)return;
        h.removeCallbacks(timeout);
        if(code!=0 || c.getValue()==null){ retryRead("Lettura BLE fallita (GATT "+code+")"); return; }
        String[] data=new String(c.getValue(),StandardCharsets.US_ASCII).split("\\|");
        if(data.length!=18 || !"DM3".equals(data[0])){
            if(data.length>0 && ("DM2".equals(data[0]) || "DM1".equals(data[0]))){
                close();ui.bleError("Aggiorna il firmware Demetra alla versione 0.4");
            }else retryRead("Risposta BLE incompleta");
            return;
        }
        ui.showState(data,sent);
        if(closed)return;
        readFailures=0;
        ui.bleReady(address);
        h.postDelayed(this::nextRequest,1000);
    }
}
