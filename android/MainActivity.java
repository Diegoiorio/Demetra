package it.diego.demetra;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    private static final String[] plants=Catalog.names;
    private final int ink=0xff143f34, cream=0xfff5f6ed, lime=0xffd5f09c;
    private LinearLayout root;
    TextView status, title, humidity, info, message;
    private final Button[] choices=new Button[plants.length];
    private final LinearLayout[] cards=new LinearLayout[plants.length];
    private final TextView[] subtitles=new TextView[plants.length];
    private LinearLayout list;
    private TextView empty;
    private Sprout hero;
    private boolean canChoose;
    private int active=-1;
    private int[] custom=Catalog.values[3].clone();
    private volatile int[] outgoing=custom;
    private ScheduledExecutorService worker;
    volatile int pending=-1;
    private int generation;
    private boolean connected;

    private int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    private GradientDrawable box(int color){
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(20));
        return bg;
    }
    private TextView line(LinearLayout parent,String text,int size,int color){
        TextView v=new TextView(this);
        v.setText(text);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setPadding(0,dp(4),0,dp(6));
        parent.addView(v);
        return v;
    }
    private Button button(String text){
        Button b=new Button(this);
        b.setAllCaps(false);
        b.setText(text);
        b.setTextColor(ink);
        b.setTextSize(16);
        b.setBackground(box(0xffffffff));
        return b;
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(cream);
        scroll.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),
                         i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());
            return i;
        });
        root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20),dp(16),dp(20),dp(24));
        scroll.addView(root);
        setContentView(scroll);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        LinearLayout header=row(root);
        TextView brand=line(header,"Demetra",30,ink);
        brand.setTypeface(Typeface.DEFAULT_BOLD);
        brand.setLayoutParams(weight());
        Button radio=button("Connessione");
        radio.setTextSize(13);
        radio.setPadding(dp(13),0,dp(13),0);
        radio.setOnClickListener(v->connections());
        header.addView(radio);
        status=line(root,"Cerco la scheda…",14,ink);
        devices=column(root);
        LinearLayout card=column(root);
        card.setBackground(box(ink));
        card.setPadding(dp(16),dp(10),dp(16),dp(14));
        LinearLayout face=row(card);
        LinearLayout stats=column(face);
        stats.setLayoutParams(weight());
        title=line(stats,"Il tuo vaso",20,lime);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        humidity=line(stats,"— %",42,Color.WHITE);
        humidity.setTypeface(Typeface.DEFAULT_BOLD);
        line(stats,"Umidità del terreno",13,0xffbcdbcc);
        hero=new Sprout(this,0,true);
        face.addView(hero,new LinearLayout.LayoutParams(0,dp(146),1));
        info=line(card,"In attesa di dati",14,Color.WHITE);
        card.setOnClickListener(v->{if(active>=0)details(active);});
        message=line(root,"",14,ink);
        LinearLayout head=row(root);
        TextView collection=line(head,"Le piante",23,ink);
        collection.setTypeface(Typeface.DEFAULT_BOLD);
        collection.setLayoutParams(weight());
        Button custom=button("＋ Personalizza");
        custom.setTextSize(14);
        custom.setBackground(box(lime));
        custom.setOnClickListener(v->details(Catalog.CUSTOM));
        head.addView(custom);
        EditText search=new EditText(this);
        search.setHint("Cerca per nome o gruppo");
        search.setTextColor(ink);
        search.setHintTextColor(0xff56746a);
        search.setTextSize(15);
        search.setBackground(box(0xffe6ede3));
        search.setSingleLine();
        search.setPadding(dp(15),0,dp(15),0);
        root.addView(search,-1,dp(48));
        line(root,"Tocca una pianta per la scheda. Scegli per attivarla.",13,ink);
        list=column(root);
        for(int i=0;i<plants.length;i++)addPlant(i);
        empty=line(root,"Nessuna pianta trovata",16,ink);
        empty.setVisibility(View.GONE);
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(android.text.Editable s){}
            public void onTextChanged(CharSequence s,int a,int b,int count){
                String q=s.toString().trim().toLowerCase(java.util.Locale.ITALIAN);
                int seen=0;
                for(int i=0;i<plants.length;i++){
                    boolean visible=(plants[i]+" "+Catalog.groups[i]).toLowerCase(java.util.Locale.ITALIAN).contains(q);
                    cards[i].setVisibility(visible?View.VISIBLE:View.GONE);
                    if(visible)seen++;
                }
                empty.setVisibility(seen==0?View.VISIBLE:View.GONE);
            }
        });
        line(root,"Profili di simulazione per piccoli vasi. Calibra sonda e dosi prima dell’uso reale.",13,ink);
    }

    private LinearLayout.LayoutParams weight(){return new LinearLayout.LayoutParams(0,-2,1);}
    private LinearLayout column(LinearLayout parent){
        LinearLayout v=new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        if(parent!=null)parent.addView(v);
        return v;
    }
    private LinearLayout row(LinearLayout parent){
        LinearLayout v=column(parent);
        v.setOrientation(LinearLayout.HORIZONTAL);
        v.setGravity(Gravity.CENTER_VERTICAL);
        return v;
    }
    private void connections(){
        LinearLayout body=column(null);
        body.setPadding(dp(20),dp(18),dp(20),dp(10));
        line(body,"Connessione",24,ink).setTypeface(Typeface.DEFAULT_BOLD);
        line(body,(useBle?"Bluetooth LE":"Wi-Fi")+"   ·   "+status.getText(),14,ink);
        ScrollView scroll=new ScrollView(this);
        scroll.addView(body);
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this)
            .setView(scroll).setNegativeButton("Chiudi",null).create();
        for(int i=0;i<2;i++){
            boolean bluetooth=i==0,selected=bluetooth==useBle;
            LinearLayout panel=column(body);
            panel.setBackground(box(selected?0xffe6f4d6:0xfff0f3ef));
            panel.setPadding(dp(14),dp(10),dp(14),dp(10));
            line(panel,(bluetooth?"Bluetooth LE":"Wi-Fi diretto")+(selected?"  ✓":""),18,ink)
                .setTypeface(Typeface.DEFAULT_BOLD);
            line(panel,bluetooth?"Cerca le schede vicine. Il telefono resta sulla rete di casa.":
                "Richiede la modalità Wi-Fi nel firmware. Collegati alla rete Demetra anche senza Internet.",14,ink);
            Button action=button(bluetooth?"Cerca schede vicine":"Usa rete Demetra");
            action.setBackground(box(selected?lime:Color.WHITE));
            action.setOnClickListener(v->{
                dialog.dismiss();useBle=bluetooth;denied=false;startLink();
            });
            panel.addView(action);
            Button settings=button(bluetooth?"Impostazioni Bluetooth":"Impostazioni Wi-Fi");
            settings.setBackgroundColor(Color.TRANSPARENT);
            settings.setTextSize(14);
            settings.setOnClickListener(v->{
                dialog.dismiss();useBle=bluetooth;denied=false;
                startActivity(new Intent(bluetooth?Settings.ACTION_BLUETOOTH_SETTINGS:Settings.ACTION_WIFI_SETTINGS));
            });
            panel.addView(settings);
            body.addView(new View(this),-1,dp(9));
        }
        if(connected){
            Button disconnect=button("Disconnetti");
            disconnect.setTextColor(0xff9a392a);
            disconnect.setOnClickListener(v->{
                dialog.dismiss();stopLink();status.setText("Disconnessa");
                message.setText("Apri Connessione per ricollegarti.");
            });
            body.addView(disconnect);
        }
        dialog.show();
    }
    private void addPlant(int i){
        LinearLayout entry=cards[i]=row(list);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.bottomMargin=dp(8);
        entry.setLayoutParams(lp);
        entry.setPadding(dp(6),dp(9),dp(9),dp(9));
        entry.setBackground(box(Color.WHITE));
        entry.addView(new Sprout(this,i,false),dp(58),dp(62));
        LinearLayout words=column(entry);
        words.setLayoutParams(weight());
        words.setPadding(dp(6),0,dp(4),0);
        line(words,plants[i],16,ink).setTypeface(Typeface.DEFAULT_BOLD);
        subtitles[i]=line(words,"",12,0xff416458);
        subtitle(i);
        Button b=choices[i]=button("Scegli");
        b.setTextSize(13);
        b.setContentDescription("Scegli "+plants[i]);
        b.setPadding(0,0,0,0);
        b.setBackground(box(0xffe3f2d5));
        entry.addView(b,dp(72),dp(48));
        b.setOnClickListener(v->choose(i,values(i)));
        entry.setOnClickListener(v->details(i));
    }
    private int[] values(int id){return id==3?custom:Catalog.values[id];}
    private void subtitle(int i){
        int[] v=values(i);
        subtitles[i].setText(Catalog.groups[i]+" · "+v[0]+"–"+v[1]+"%");
    }
    private void enable(boolean on){
        canChoose=on;
        if(!connected)hero.offline();
        for(int i=0;i<plants.length;i++){
            boolean selected=connected && active==i;
            choices[i].setText(selected?"✓ Attiva":"Scegli");
            choices[i].setEnabled(on && !selected);
            choices[i].setAlpha(on||selected?1f:.52f);
            cards[i].setBackground(box(selected?0xffe1f1cc:Color.WHITE));
        }
    }
    private boolean choose(int id,int[] values){
        if(!connected || !canChoose || pending>=0){
            Toast.makeText(this,"Collega la scheda e attendi Monitoraggio.",Toast.LENGTH_LONG).show();
            return false;
        }
        outgoing=values.clone();
        enable(false);
        message.setText("Invio "+plants[id]+"…");
        pending=id;
        return true;
    }
    byte[] command(int id){
        byte[] bytes=new byte[id==3?7:1];
        bytes[0]=(byte)id;
        if(id==3)for(int j=0;j<6;j++)bytes[j+1]=(byte)outgoing[j];
        return bytes;
    }
    private void details(int id){
        boolean edit=id==Catalog.CUSTOM;
        ScrollView scroll=new ScrollView(this);
        LinearLayout body=column(null);
        body.setPadding(dp(20),dp(12),dp(20),dp(12));
        scroll.addView(body);
        body.addView(new Sprout(this,id,false),-1,dp(100));
        line(body,plants[id],24,ink).setTypeface(Typeface.DEFAULT_BOLD);
        line(body,Catalog.groups[id]+"  ·  Profilo simulato",14,ink);
        String[] labels={"Soglia minima (%)","Obiettivo (%)","Dose (ml)","Assorbimento (min)","Intervallo (ore)","Limite (ml / 24 h)"};
        String[] ranges={"1–99","2–100","5–25","1–120","1–48","5–120"};
        EditText[] inputs=new EditText[6];
        int[] data=values(id).clone();
        for(int i=0;i<6;i++){
            LinearLayout r=row(body);
            TextView label=line(r,labels[i]+(edit?"\n"+ranges[i]:""),15,ink);
            label.setLayoutParams(weight());
            if(edit){
                EditText field=inputs[i]=new EditText(this);
                field.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
                field.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(3)});
                field.setContentDescription(labels[i]);
                field.setText(""+data[i]);
                field.setSelectAllOnFocus(true);
                r.addView(field,dp(78),-2);
            }else line(r,""+data[i],17,ink).setTypeface(Typeface.DEFAULT_BOLD);
        }
        line(body,"Sul banco: assorbimento 10 s, intervallo 15 s, limite su 120 s. I tempi del profilo sono salvati per l’uso futuro.",13,ink);
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(this)
            .setView(scroll).setNegativeButton("Chiudi",null)
            .setPositiveButton(edit?"Salva e scegli":"Scegli",null).create();
        dialog.show();
        dialog.getButton(-1).setOnClickListener(v->{
            if(edit){
                for(int i=0;i<6;i++){
                    try{data[i]=Integer.parseInt(inputs[i].getText().toString());}
                    catch(NumberFormatException e){inputs[i].setError("Inserisci un numero");inputs[i].requestFocus();return;}
                }
                if(!Catalog.valid(data)){
                    Toast.makeText(this,"Rispetta gli intervalli indicati. Minimo < obiettivo e dose ≤ limite.",Toast.LENGTH_LONG).show();
                    return;
                }
            }
            if(choose(id,data))dialog.dismiss();
        });
    }
    LinearLayout devices;
    private BleLink ble;
    private boolean useBle=true, requesting, resumed;
    private final String[] permissions=Build.VERSION.SDK_INT>=31 ?
        new String[]{"android.permission.BLUETOOTH_SCAN","android.permission.BLUETOOTH_CONNECT"}:
        new String[]{"android.permission.ACCESS_FINE_LOCATION"};

    void addDevice(String address,Runnable connect){
        status.setText("Scegli una scheda");
        Button device=button("Demetra  ·  "+address.substring(9));
        device.setOnClickListener(v->connect.run());
        devices.addView(device);
    }
    void bleError(String reason){
        status.setText(reason);
        message.setText("Verifica Bluetooth e autorizzazioni."+
            (Build.VERSION.SDK_INT<31?" Attiva anche la posizione.":""));
        pending=-1;
        connected=false;
        enable(false);
        devices.removeAllViews();
    }
    private void stopLink(){
        generation++;
        pending=-1;
        if(ble!=null){ble.close();ble=null;}
        if(worker!=null){worker.shutdownNow();worker=null;}
        connected=false;
        devices.removeAllViews();
        enable(false);
    }
    private void startLink(){
        stopLink();
        title.setText("UMIDITÀ DEL TERRENO");
        humidity.setText("— %");
        info.setText("In attesa di dati");
        if(useBle){
            message.setText("Accendi Demetra e seleziona la scheda trovata.");
            for(String permission:permissions){
                if(checkSelfPermission(permission)!=0){
                    if(!requesting){
                        requesting=true;
                        requestPermissions(permissions,42);
                    }
                    return;
                }
            }
            ble=new BleLink(this);
            try{ble.start();}catch(SecurityException ex){ble.close();bleError("Permesso Bluetooth mancante");}
        }else{
            status.setText("Cerco Demetra via Wi-Fi…");
            message.setText("Collegati alla rete Demetra senza Internet.");
            final int token=generation;
            worker=Executors.newSingleThreadScheduledExecutor();
            worker.scheduleWithFixedDelay(()->poll(token),0,1300,TimeUnit.MILLISECONDS);
        }
    }
    private boolean denied;
    @Override public void onRequestPermissionsResult(int code,String[] names,int[] results){
        super.onRequestPermissionsResult(code,names,results);
        if(code!=42)return;
        requesting=false;
        denied=results.length!=permissions.length;
        for(int result:results)if(result!=0)denied=true;
        if(denied)bleError("Autorizzazione necessaria per la ricerca");
        else if(resumed)startLink();
    }
    @Override protected void onResume(){
        super.onResume();
        resumed=true;
        if(!requesting && (!useBle || !denied))startLink();
    }
    @Override protected void onPause(){
        resumed=false;
        stopLink();
        super.onPause();
    }
    private String[] request(int id) throws Exception {
        ConnectivityManager cm=(ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);
        for(Network net:cm.getAllNetworks()){
            NetworkCapabilities caps=cm.getNetworkCapabilities(net);
            if(caps==null || !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI))continue;
            LinkProperties props=cm.getLinkProperties(net);
            if(props==null)continue;
            for(LinkAddress link:props.getLinkAddresses()){
                if(!link.getAddress().getHostAddress().startsWith("192.168.4."))continue;
                try(DatagramSocket socket=new DatagramSocket()){
                    net.bindSocket(socket);
                    socket.connect(InetAddress.getByName("192.168.4.1"),4210);
                    socket.setSoTimeout(1200);
                    byte[] cmd=id<0?new byte[]{63}:command(id);
                    byte[] data=new byte[3+cmd.length];
                    data[0]='D';data[1]='M';data[2]='2';
                    System.arraycopy(cmd,0,data,3,cmd.length);
                    socket.send(new DatagramPacket(data,data.length));
                    DatagramPacket packet=new DatagramPacket(new byte[180],180);
                    socket.receive(packet);
                    String[] fields=new String(packet.getData(),0,packet.getLength(),StandardCharsets.US_ASCII).split("\\|");
                    if(fields.length==16 && fields[0].equals("DM2"))return fields;
                }
            }
        }
        throw new java.io.IOException();
    }
    void showState(String[] a,int id){
        int index=Catalog.index(a[1]);
        int[] saved=new int[6];
        int h,low,high;
        try{
            for(int j=0;j<6;j++)saved[j]=Integer.parseInt(a[10+j]);
            h=Integer.parseInt(a[2]); low=Integer.parseInt(a[3]); high=Integer.parseInt(a[4]);
            if(index<0 || !Catalog.valid(saved) || h< -1 || h>100 || low<0 || high>100 || low>=high)
                throw new NumberFormatException();
        }catch(NumberFormatException e){bleError("Dati non validi");return;}
        boolean first=!connected;
        connected=true;
        active=index;
        custom=saved;
        subtitle(3);
        status.setText((useBle?"Bluetooth LE":"Wi-Fi")+"   ·   "+a[7]);
        title.setText(plants[index]);
        humidity.setText((h<0?"—":a[2])+"%");
        info.setText("Minimo "+low+"%   ·   Obiettivo "+high+"%\nDose "+a[5]+" ml   ·   Usati "+a[6]+"/"+a[9]+" ml");
        hero.update(index,h,low,high,a[7]);
        if(id>=0){
            pending=-1;
            boolean ok=a[8].equals("1") && index==id && (id!=3||java.util.Arrays.equals(outgoing,saved));
            String note=ok?plants[id]+" salvata sulla scheda.":"Cambio non confermato. Verifica lo stato.";
            message.setText(note);
            Toast.makeText(this,note,Toast.LENGTH_SHORT).show();
        }else if(first && pending<0)message.setText("Simulazione attiva  ·  Tocca il vaso per i dettagli");
        enable(pending<0 && a[7].equals("Monitoraggio"));
    }
    private void poll(int token){
        int id=pending;
        try {
            String[] a=request(id);
            runOnUiThread(()->{
                if(token!=generation)return;
                showState(a,id);
            });
        } catch(Exception e){
            runOnUiThread(()->{
                if(token!=generation)return;
                connected=false;
                enable(false);
                status.setText("In attesa della scheda…");
                if(id>=0)pending=-1;
                message.setText(id>=0?"Conferma non ricevuta. Verifica il profilo alla riconnessione.":
                    "Dati non aggiornati. Durante la dose il Wi-Fi è in pausa.");
            });
        }
    }
}


