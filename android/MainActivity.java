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
        Button custom=filterButton("＋ Personalizza");
        custom.setTextSize(14);
        custom.setBackground(box(lime));
        custom.setOnClickListener(v->details(Catalog.CUSTOM));
        head.addView(new View(this),dp(12),1);
        head.addView(custom);
        prefs=getSharedPreferences("garden",MODE_PRIVATE);
        targetAddress=prefs.getString("ble.address",null);
        loadPersonal();
        root.addView(new View(this),-1,dp(18));
        search=new EditText(this);
        search.setHint("Cerca nome, specie, categoria…");
        search.setTextColor(ink);
        search.setHintTextColor(0xff56746a);
        search.setTextSize(15);
        search.setBackground(box(0xffe6ede3));
        search.setSingleLine();
        search.setPadding(dp(15),0,dp(15),0);
        search.setMinHeight(dp(50));
        root.addView(search,-1,-2);
        root.addView(new View(this),-1,dp(16));
        FilterGrid shortcuts=new FilterGrid(4);
        root.addView(shortcuts,-1,-2);
        categoryPanel=new FilterGrid(4);
        categoryPanel.setVisibility(View.GONE);
        String[] icons={"🌿","🌳","🌵","🌱","🌸","🍅","🍋","🌴"};
        for(int i=-4;i<8;i++){
            int key=i;
            String name=i==-4?"Tutte":i==-3?"★ Preferite":i==-2?"Recenti":i==-1?"Le mie":icons[i]+"  "+Catalog.categories[i];
            Button chip=sections[i+4]=filterButton(name);
            chip.setOnClickListener(v->{
                section=section==key && key>=0?-4:key;
                categoryPanel.setVisibility(View.GONE);
                filter();
            });
            (key<0?shortcuts:categoryPanel).addView(chip);
        }
        root.addView(new View(this),-1,dp(14));
        FilterGrid tools=new FilterGrid(2);
        categories=filterButton("Categorie");
        categories.setOnClickListener(v->{
            categoryPanel.setVisibility(categoryPanel.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE);
            updateTools();
        });
        tools.addView(categories);
        filters=filterButton("Filtri");
        filters.setOnClickListener(v->filtersDialog());
        tools.addView(filters);
        root.addView(tools,-1,-2);
        LinearLayout.LayoutParams panelParams=new LinearLayout.LayoutParams(-1,-2);
        panelParams.topMargin=dp(12);
        root.addView(categoryPanel,panelParams);
        LinearLayout actions=row(root);
        actions.setPadding(0,dp(8),0,dp(8));
        count=line(actions,"",14,ink);
        count.setLayoutParams(weight());
        reset=filterButton("Azzera");
        reset.setBackgroundColor(Color.TRANSPARENT);
        reset.setOnClickListener(v->{
            categoryPanel.setVisibility(View.GONE);
            section=-4;water=env=-1;search.setText("");filter();
        });
        actions.addView(reset);
        list=column(root);
        empty=line(root,"Nessun risultato. Prova ad azzerare i filtri.",16,ink);
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(android.text.Editable s){}
            public void onTextChanged(CharSequence s,int a,int b,int n){filter();}
        });
        filter();
        line(root,"Profili simulati. Le temperature indicative si riferiscono alla crescita, non alla resistenza al gelo.",13,ink);
    }

    private SharedPreferences prefs;
    private Button filters;
    private final Button[] sections=new Button[12];
    private EditText search;
    private TextView count;
    private int section=-4,water=-1,env=-1;
    private int[] actual;
    private int actualGroup;
    private String[] recent(){return prefs.getString("recent","").split(",");}
    private void remember(String code){
        java.util.List<String> a=new java.util.ArrayList<>();
        a.add(code);
        for(String item:recent())if(!item.isEmpty()&&!item.equals(code)&&a.size()<8)a.add(item);
        prefs.edit().putString("recent",String.join(",",a)).apply();
    }
    private Spinner selector(LinearLayout parent,String label,String[] options,int selected){
        line(parent,label,15,ink);
        Spinner spinner=new Spinner(this);
        spinner.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,options));
        spinner.setSelection(selected);
        parent.addView(spinner,-1,dp(50));
        return spinner;
    }
    private Button categories,reset;
    private FilterGrid categoryPanel;

    // Misura anche emoji, scala dei caratteri e larghezza effettiva in multi-window.
    private final class FilterGrid extends ViewGroup {
        private final int maxColumns;
        private final int gap=dp(12);
        private int cols,cellWidth,cellHeight;
        FilterGrid(int max){
            super(MainActivity.this);
            maxColumns=max;
        }
        @Override protected void onMeasure(int ws,int hs){
            int width=MeasureSpec.getSize(ws), desired=dp(72);
            int any=MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED);
            for(int i=0;i<getChildCount();i++){
                View child=getChildAt(i);
                child.measure(any,any);
                desired=Math.max(desired,child.getMeasuredWidth());
            }
            if(MeasureSpec.getMode(ws)==MeasureSpec.UNSPECIFIED)width=maxColumns*(desired+gap)-gap;
            cols=maxColumns;
            while(cols>1 && cols*(desired+gap)-gap>width)cols/=2;
            cellWidth=Math.max(1,(width-(cols-1)*gap)/cols);
            int exact=MeasureSpec.makeMeasureSpec(cellWidth,MeasureSpec.EXACTLY);
            cellHeight=dp(48);
            for(int i=0;i<getChildCount();i++){
                View child=getChildAt(i);
                child.measure(exact,any);
                cellHeight=Math.max(cellHeight,child.getMeasuredHeight());
            }
            int exactHeight=MeasureSpec.makeMeasureSpec(cellHeight,MeasureSpec.EXACTLY);
            for(int i=0;i<getChildCount();i++)getChildAt(i).measure(exact,exactHeight);
            int rows=(getChildCount()+cols-1)/cols;
            setMeasuredDimension(width,resolveSize(rows*(cellHeight+gap)-gap,hs));
        }
        @Override protected void onLayout(boolean changed,int left,int top,int right,int bottom){
            for(int i=0;i<getChildCount();i++){
                int x=(i%cols)*(cellWidth+gap), y=(i/cols)*(cellHeight+gap);
                getChildAt(i).layout(x,y,x+cellWidth,y+cellHeight);
            }
        }
    }

    private Button filterButton(String text){
        Button b=button(text);
        b.setStateListAnimator(null);
        b.setElevation(0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(dp(48));
        b.setSingleLine(false);
        b.setEllipsize(null);
        b.setTextSize(14);
        b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        b.setPadding(dp(12),dp(11),dp(12),dp(11));
        styleFilter(b,false);
        return b;
    }
    private void styleFilter(Button b,boolean selected){
        b.setSelected(selected);
        b.setTextColor(selected?Color.WHITE:ink);
        GradientDrawable shape=box(selected?ink:Color.WHITE);
        shape.setCornerRadius(dp(16));
        if(!selected)shape.setStroke(Math.max(1,dp(1)),0xffcbdcd1);
        b.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x3461b68c),shape,null));
    }
    private void updateTools(){
        boolean open=categoryPanel.getVisibility()==View.VISIBLE;
        categories.setText((section>=0?Catalog.categories[section]:"Categorie")+(open?"  ▴":"  ▾"));
        styleFilter(categories,open||section>=0);
        int n=(water>=0?1:0)+(env>=0?1:0);
        filters.setText(n==0?"Filtri  ▾":"Filtri  ·  "+n);
        styleFilter(filters,n>0);
        reset.setVisibility(section==-4 && n==0 && search.length()==0?View.INVISIBLE:View.VISIBLE);
    }
    private void options(LinearLayout body,String heading,String[] labels,int[] selection,int slot){
        line(body,heading,16,ink).setTypeface(Typeface.DEFAULT_BOLD);
        FilterGrid grid=new FilterGrid(2);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(0,dp(8),0,dp(18));
        body.addView(grid,lp);
        for(int j=0;j<labels.length;j++){
            final int key=j-1;
            Button b=filterButton(labels[j]);
            styleFilter(b,selection[slot]==key);
            grid.addView(b);
            b.setOnClickListener(v->{
                selection[slot]=key;
                for(int k=0;k<grid.getChildCount();k++)styleFilter((Button)grid.getChildAt(k),k==key+1);
            });
        }
    }
    private void filtersDialog(){
        LinearLayout body=column(null);
        body.setPadding(dp(20),dp(16),dp(20),dp(4));
        int[] selection={water,env};
        options(body,"Fabbisogno idrico",new String[]{"Tutti","Basso","Medio","Alto"},selection,0);
        options(body,"Ambiente",new String[]{"Tutti","Interno","Esterno"},selection,1);
        ScrollView scroll=new ScrollView(this);
        scroll.addView(body);
        new android.app.AlertDialog.Builder(this).setTitle("Filtra il catalogo").setView(scroll)
            .setNegativeButton("Annulla",null).setPositiveButton("Applica",(d,i)->{
                water=selection[0];env=selection[1];filter();
            }).show();
    }
    private boolean favorite(int i){return prefs.getBoolean("star."+Catalog.codes[i],false);}
    private void filter(){
        for(int j=0;j<sections.length;j++)styleFilter(sections[j],j==section+4);
        updateTools();
        list.removeAllViews();
        String query=search.getText().toString();
        java.util.List<Integer> matches=new java.util.ArrayList<>();
        java.util.List<String> history=java.util.Arrays.asList(recent());
        for(int i=0;i<plants.length;i++){
            if(i==3 || plants[i]==null || !Catalog.matches(i,query,water,env))continue;
            if(section==-3&&!favorite(i) || section==-2&&!history.contains(Catalog.codes[i])
                || section==-1&&i<Catalog.BASE || section>=0&&section!=Catalog.category[i])continue;
            matches.add(i);
        }
        if(section==-2)matches.sort((a,b)->Integer.compare(history.indexOf(Catalog.codes[a]),history.indexOf(Catalog.codes[b])));
        for(int i:matches){
            if(cards[i]==null)addPlant(i);
            else list.addView(cards[i]);
        }
        count.setText(matches.size()+(matches.size()==1?" pianta":" piante"));
        empty.setVisibility(matches.isEmpty()?View.VISIBLE:View.GONE);
        enable(canChoose);
    }
    private void loadPersonal(){
        for(int i=Catalog.BASE;i<plants.length;i++){
            String saved=prefs.getString("plant."+i,null);
            if(saved==null)continue;
            try{
                org.json.JSONArray a=new org.json.JSONArray(saved);
                int[] v=new int[6];
                for(int j=0;j<6;j++)v[j]=a.getInt(j+3);
                if(Catalog.valid(v))Catalog.personal(i,a.getString(0),a.getString(1),a.getInt(2),v);
            }catch(org.json.JSONException ignored){}
        }
    }
    private int savePersonal(String code,String name,int group,int[] values){
        int i=Catalog.index(code);
        if(i<0){i=Catalog.BASE;while(i<plants.length&&plants[i]!=null)i++;}
        if(i<Catalog.BASE || i>=plants.length)return -1;
        org.json.JSONArray a=new org.json.JSONArray().put(code).put(name).put(group);
        for(int v:values)a.put(v);
        prefs.edit().putString("plant."+i,a.toString()).apply();
        Catalog.personal(i,code,name,group,values.clone());
        cards[i]=null;
        filter();
        return i;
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
                dialog.dismiss();useBle=bluetooth;denied=false;manualStop=false;
                if(bluetooth)targetAddress=null; // La ricerca manuale lascia scegliere un altro vaso.
                startLink();
            });
            panel.addView(action);
            Button settings=button(bluetooth?"Impostazioni Bluetooth":"Impostazioni Wi-Fi");
            settings.setBackgroundColor(Color.TRANSPARENT);
            settings.setTextSize(14);
            settings.setOnClickListener(v->{
                dialog.dismiss();stopLink();useBle=bluetooth;denied=false;manualStop=false;
                startActivity(new Intent(bluetooth?Settings.ACTION_BLUETOOTH_SETTINGS:Settings.ACTION_WIFI_SETTINGS));
            });
            panel.addView(settings);
            body.addView(new View(this),-1,dp(9));
        }
        if(connected || (useBle && ble!=null)){
            Button disconnect=button(connected?"Disconnetti":"Interrompi ricerca");
            disconnect.setTextColor(0xff9a392a);
            disconnect.setOnClickListener(v->{
                dialog.dismiss();manualStop=true;stopLink();
                if(useBle){targetAddress=null;prefs.edit().remove("ble.address").apply();}
                status.setText("Disconnessa");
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
        Button star=button(favorite(i)?"★":"☆");
        star.setTextSize(23);
        star.setPadding(0,0,0,0);
        star.setBackgroundColor(Color.TRANSPARENT);
        star.setContentDescription("Preferita: "+plants[i]);
        entry.addView(star,dp(46),dp(48));
        star.setOnClickListener(v->{
            prefs.edit().putBoolean("star."+Catalog.codes[i],!favorite(i)).apply();
            star.setText(favorite(i)?"★":"☆");
            if(section==-3)filter();
        });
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
            if(cards[i]==null || cards[i].getParent()==null)continue;
            boolean selected=connected && active==i && actualGroup==Catalog.category[i] &&
                java.util.Arrays.equals(actual,values(i));
            if(!Boolean.valueOf(selected).equals(cards[i].getTag())){
                cards[i].setTag(selected);
                choices[i].setText(selected?"✓ Attiva":"Scegli");
                cards[i].setBackground(box(selected?0xffe1f1cc:Color.WHITE));
            }
            choices[i].setEnabled(on && !selected);
            choices[i].setAlpha(on||selected?1f:.52f);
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
    byte[] command(int id){return Catalog.command(id,outgoing);}
    private void details(int id){
        boolean edit=id==Catalog.CUSTOM || id>=Catalog.BASE;
        ScrollView scroll=new ScrollView(this);
        LinearLayout body=column(null);
        body.setPadding(dp(20),dp(12),dp(20),dp(12));
        scroll.addView(body);
        body.addView(new Sprout(this,id,false),-1,dp(100));
        line(body,plants[id],24,ink).setTypeface(Typeface.DEFAULT_BOLD);
        line(body,Catalog.groups[id]+"  ·  Profilo simulato",14,ink);
        EditText nickname=new EditText(this);
        nickname.setHint("Nome della tua pianta");
        nickname.setSingleLine();
        nickname.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(32)});
        if(edit){
            if(id!=3)nickname.setText(plants[id]);
            body.addView(nickname);
        }
        Spinner shape=edit?selector(body,"Sagoma OLED",Catalog.categories,Catalog.category[id]):null;
        if(!edit){
            line(body,Catalog.scientific[id],17,ink).setTypeface(Typeface.DEFAULT,Typeface.ITALIC);
            line(body,Catalog.habitats[Catalog.habitat[id]]+"  ·  "+Catalog.light[id],15,ink);
            line(body,"Crescita indicativa  "+Catalog.temp[id]+" °C",15,ink);
            line(body,"Fabbisogno idrico  ·  "+Catalog.waters[Catalog.water(values(id))],16,ink)
                .setTypeface(Typeface.DEFAULT_BOLD);
            line(body,Catalog.watering(id)+" "+Catalog.tips[id],15,ink);
        }
        line(body,"Sul display  ·  "+(id==3?"codice generato dal nome":Catalog.codes[id]),13,ink);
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
        if(edit)dialog.setButton(-3,"Salva",(DialogInterface.OnClickListener)null);
        dialog.show();
        if(id>=Catalog.BASE && id!=active && id!=pending){
            Button remove=button("Elimina dal telefono");
            remove.setTextColor(0xff9a392a);
            body.addView(remove);
            remove.setOnClickListener(v->new android.app.AlertDialog.Builder(this)
                .setMessage("Eliminare "+plants[id]+" dal telefono? La scheda non verrà modificata.")
                .setNegativeButton("Annulla",null).setPositiveButton("Elimina",(d,w)->{
                    if(id==active || id==pending)return;
                    String key=Catalog.codes[id];
                    java.util.List<String> keep=new java.util.ArrayList<>(java.util.Arrays.asList(recent()));
                    keep.remove(key);
                    prefs.edit().remove("plant."+id).remove("star."+key)
                        .putString("recent",String.join(",",keep)).apply();
                    plants[id]=null;Catalog.codes[id]=null;cards[id]=null;
                    dialog.dismiss();filter();
                }).show());
        }
        View.OnClickListener submit=v->{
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
            int selected=id;
            if(edit){
                String name=nickname.getText().toString().trim();
                if(name.isEmpty()){nickname.setError("Inserisci un nome");nickname.requestFocus();return;}
                String code=Catalog.codes[id];
                if(id==3){
                    String stem=java.text.Normalizer.normalize(name,java.text.Normalizer.Form.NFD)
                        .toUpperCase(java.util.Locale.ROOT).replaceAll("[^A-Z0-9]","");
                    if(stem.isEmpty())stem="VASO";
                    code=stem.substring(0,Math.min(6,stem.length()));
                    stem=stem.substring(0,Math.min(3,stem.length()));
                    while(Catalog.index(code)>=0 || code.equals("IMPORT") || code.startsWith("OLD")){
                        if(stem.equals("OLD"))stem="VAS";
                        code=stem+java.util.UUID.randomUUID().toString().substring(0,3).toUpperCase(java.util.Locale.ROOT);
                    }
                }
                selected=savePersonal(code,name,shape.getSelectedItemPosition(),data);
                if(selected<0){Toast.makeText(this,"Archivio personale pieno",Toast.LENGTH_LONG).show();return;}
                section=-1;water=env=-1;search.setText("");filter();
                Toast.makeText(this,"Salvata in Le mie · "+code,Toast.LENGTH_SHORT).show();
            }
            if(v==dialog.getButton(-3) || choose(selected,data))dialog.dismiss();
        };
        dialog.getButton(-1).setOnClickListener(submit);
        if(edit){
            dialog.getButton(-3).setOnClickListener(submit);
            dialog.getButton(-1).setEnabled(connected && canChoose);
        }
    }
    LinearLayout devices;
    private BleLink ble;
    private String targetAddress;
    private boolean manualStop;
    private final Handler reconnect=new Handler(Looper.getMainLooper());
    private int retries;
    private static final int[] RETRY_SECONDS={2,4,8,15,30,30};

    void selectDevice(String address){
        targetAddress=address;
        retries=0;
    }
    void bleReady(String address){
        retries=0;
        targetAddress=address;
        if(!address.equals(prefs.getString("ble.address",null)))
            prefs.edit().putString("ble.address",address).apply();
    }
    private void openBle(){
        ble=new BleLink(this,targetAddress);
        try{
            ble.start(retries==1);
        }catch(SecurityException ex){
            bleError("Permesso Bluetooth mancante");
        }catch(IllegalStateException ex){
            ble.close();
            retryBle(ble,"Bluetooth non disponibile");
        }
    }
    void retryBle(BleLink failed,String reason){
        if(failed!=ble || manualStop || !useBle)return;
        // Non ripetere una scrittura che potrebbe essere già arrivata al vaso.
        boolean uncertain=pending>=0;
        pending=-1;
        connected=false;
        enable(false);
        devices.removeAllViews();
        humidity.setText("— %");
        info.setText("Dati non aggiornati");
        android.util.Log.w("DemetraBLE",reason);
        if(retries>=RETRY_SECONDS.length){
            bleError(reason);
            return;
        }
        int delay=RETRY_SECONDS[retries++];
        status.setText(reason+" · Riprovo tra "+delay+" s");
        message.setText(uncertain?"Scelta non confermata. Controlla il profilo al rientro.":
            "Tentativo "+retries+" di "+RETRY_SECONDS.length+" · Tieni la scheda vicina.");
        reconnect.postDelayed(()->{
            if(ble==failed && useBle && !manualStop)openBle();
        },delay*1000L);
    }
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
        reconnect.removeCallbacksAndMessages(null);
        if(ble!=null){ble.close();ble=null;}
        status.setText(reason);
        message.setText("Verifica Bluetooth e autorizzazioni."+
            (Build.VERSION.SDK_INT<31?" Attiva anche la posizione.":""));
        pending=-1;
        connected=false;
        enable(false);
        devices.removeAllViews();
        if(useBle){
            Button retry=button("Riprova ora");
            retry.setOnClickListener(v->{denied=false;manualStop=false;startLink();});
            devices.addView(retry);
        }
    }
    private void stopLink(){
        reconnect.removeCallbacksAndMessages(null);
        retries=0;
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
            openBle();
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
        if(!manualStop && ble==null && worker==null && !requesting && (!useBle || !denied))
            startLink();
    }
    @Override protected void onPause(){
        resumed=false;
        super.onPause();
    }
    @Override protected void onStop(){
        stopLink();
        super.onStop();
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
                    data[0]='D';data[1]='M';data[2]='3';
                    System.arraycopy(cmd,0,data,3,cmd.length);
                    socket.send(new DatagramPacket(data,data.length));
                    DatagramPacket packet=new DatagramPacket(new byte[180],180);
                    socket.receive(packet);
                    String[] fields=new String(packet.getData(),0,packet.getLength(),StandardCharsets.US_ASCII).split("\\|");
                    if(fields.length==18 && fields[0].equals("DM3"))return fields;
                }
            }
        }
        throw new java.io.IOException();
    }
    void showState(String[] a,int id){
        int index=Catalog.index(a[1]);
        int[] saved=new int[6];
        int h,low,high,group,old;
        try{
            for(int j=0;j<6;j++)saved[j]=Integer.parseInt(a[10+j]);
            group=Integer.parseInt(a[16]);old=Integer.parseInt(a[17]);
            h=Integer.parseInt(a[2]); low=Integer.parseInt(a[3]); high=Integer.parseInt(a[4]);
            if(old< -1 || old>22 || group<0 || group>7 || !a[1].matches("[A-Z0-9]{1,6}") ||
               !Catalog.valid(saved) || h< -1 || h>100 || low<0 || high>100 || low>=high)
                throw new NumberFormatException();
        }catch(NumberFormatException e){bleError("Dati non validi");return;}
        boolean first=!connected;
        boolean migrate=old>0 && old!=3;
        if(old>=0){
            String key="OLD"+Integer.toHexString(java.util.Arrays.hashCode(saved)&4095).toUpperCase(java.util.Locale.ROOT);
            int local=Catalog.index(key);
            if(local<0 && (first || old==3))local=savePersonal(key,"Personalizzata 0.3",0,saved);
            index=old==3?local:old;
        }else if(index<0){
            index=savePersonal(a[1],"Vaso "+a[1],group,saved);
        }
        if(index<0){bleError("Archivio personale pieno");return;}
        connected=true;
        active=index;
        actual=migrate?null:old==0?Catalog.values[0]:saved;
        actualGroup=group;
        status.setText((useBle?"Bluetooth LE":"Wi-Fi")+"   ·   "+a[7]);
        title.setText(plants[index]);
        humidity.setText((h<0?"—":a[2])+"%");
        info.setText(migrate?"Profilo 0.3 · irrigazione in pausa":
            "Minimo "+low+"%   ·   Obiettivo "+high+"%\nDose "+a[5]+" ml   ·   Usati "+a[6]+"/"+a[9]+" ml");
        hero.update(index,h,low,high,a[7]);
        if(id>=0){
            pending=-1;
            boolean ok=old<0 && a[8].equals("1") && index==id && java.util.Arrays.equals(outgoing,saved);
            String note=ok?plants[id]+" salvata sulla scheda.":"Cambio non confermato. Verifica lo stato.";
            if(ok){remember(a[1]);if(section==-2)filter();}
            message.setText(note);
            Toast.makeText(this,note,Toast.LENGTH_SHORT).show();
        }else if(migrate){
            message.setText("Tocca il vaso e premi Scegli per importare "+plants[index]+".");
        }else if(first && pending<0)message.setText("Simulazione attiva  ·  Tocca il vaso per i dettagli");
        enable(pending<0 && (a[7].equals("Monitoraggio") || a[7].equals("Importa da app")));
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
