#pragma once
#include "PlantCharacter.h"
#include "Irrigation.h"

class AnimatedDisplay {
  using Screen = Garden::Screen;
  unsigned long boot=0, last=0, reward=0, glance=0;
  bool intro=false, celebrating=false, looking=false;
  int previous=-1;
  IrrigationState prior=IrrigationState::MONITORING;

  static void label(Screen& d,int x,int y,const char* s) {
    d.setCursor(x,y);
    d.print(s);
  }

  static void caption(Screen& d,const char* s) {
    d.drawFastHLine(0,53,128,1);
    label(d,(128-int(strlen(s))*6)/2,56,s);
  }

  static void duration(Screen& d,unsigned long ms,bool up) {
    unsigned long n=ms/1000+(up && ms%1000 ? 1 : 0);
    if(n>=3600) { d.print(n/3600); d.print("h"); }
    else if(n>=60) { d.print(n/60); d.print("m"); }
    else { d.print(n); d.print("s"); }
  }

  static void startup(Screen& d,int p,unsigned long f) {
    using namespace Garden;
    int g=constrain((p-10)*2,0,100);
    plant(d,63,29-(p>84 && p<92 ? 2 : 0),85,p>80?CHEER:CALM,f,g,p>62&&p<74);
    if(p>75) sparkle(d,91,22,1+f%3);
    d.drawRoundRect(4,17,7,32,2,1);
    int h=28*p/100;
    if(h) d.fillRect(6,47-h,3,h,1);
    label(d,94,32,"AVVIO");
    d.setCursor(94,42); d.print(p); d.print("%");
    caption(d,p<17?"Ciao, sono Demetra!":p<51?"Ci stiamo conoscendo":
              p<91?"Leggo l'umidita...":"Eccomi!");
  }

  static void panel(Screen& d,int hum,const Irrigation& ir,bool water,
                    unsigned long timer) {
    using namespace Garden;
    d.drawFastVLine(75,17,35,1);
    label(d,84,4,ACTIVE_PROFILE.name);
    d.setTextSize(2);
    d.setCursor(78,17);
    if(hum<0) d.print("--"); else d.print(hum);
    d.setTextSize(1);
    d.print("%");
    d.drawRect(121,17,7,34,1);
    if(hum>0) {
      int h=(hum*30+99)/100;
      d.fillRect(123,49-h,3,h,1);
    }
    for(int v : {ACTIVE_PROFILE.minHumidity,ACTIVE_PROFILE.targetHumidity})
      d.drawFastHLine(118,48-v*29/100,3,1);
    d.drawCircle(83,36,4,1);
    d.drawFastVLine(83,33,4,1);
    d.drawFastHLine(83,36,3,1);
    d.setCursor(90,33);
    if(timer) duration(d,timer,true);
    else if(ir.hasLastWatering()) duration(d,ir.getLastWateringAgeMs(),false);
    else d.print("--");
    if(water) {
      label(d,79,42,"D");
      d.print(ir.getDoseCount()); d.print("/"); d.print(MAX_DOSES_PER_CYCLE);
    } else {
      drop(d,83,47);
      d.setCursor(89,43); d.print(ir.getWaterUsedMl()); d.print("ml");
    }
  }

public:
  void begin(unsigned long now) {
    boot=now;
    intro=SHOW_STARTUP_ANIMATION && SIMULATION_MODE && ADC_CALIBRATION_CONFIRMED
          && ACTIVE_PUMP_CALIBRATION.confirmed;
  }

  void render(Screen& d,int hum,const Irrigation& ir,const char* status,const char* message) {
    using namespace Garden;
    unsigned long now=millis();
    if(now-last<ANIMATION_FRAME_MS) return;
    last=now;
    unsigned long f=(now-boot)/ANIMATION_FRAME_MS;
    auto state=ir.getState();
    bool error=ir.getError()[0]!=0;
    bool stop=status && !strcmp(status,"Stop manuale");
    if(error || stop || state!=IrrigationState::MONITORING ||
       now-boot>=STARTUP_ANIMATION_MS) intro=false;
    d.clearDisplay();
    d.setTextSize(1);
    if(intro) {
      startup(d,(now-boot)*100/STARTUP_ANIMATION_MS,f);
      d.display();
      return;
    }
    if(prior==IrrigationState::ABSORBING && state==IrrigationState::MONITORING
       && hum>=ACTIVE_PROFILE.targetHumidity) { reward=now; celebrating=true; }
    prior=state;
    if(now-reward>=2000 || status || error || hum<ACTIVE_PROFILE.targetHumidity) celebrating=false;
    if(previous>=0 && abs(hum-previous)>=4) { glance=now; looking=true; }
    previous=hum;
    if(now-glance>1000) looking=false;

    int vigor=hum<0?50:constrain(map(hum,ACTIVE_PROFILE.minHumidity,ACTIVE_PROFILE.targetHumidity,28,100),0,100);
    Mood mood=CALM;
    const char* text="Tutto bene!";
    unsigned long timer=0;
    bool water=false;
    int x=36,y=31;
    if(error) {
      mood=PUZZLED; text=ir.getError();
      if(!strcmp(text,"Durata dose non valida")) text="Durata non valida";
      if(!strcmp(text,"Errore registrazione dose")) text="Dose non registrata";
      d.drawTriangle(1,34,9,18,17,34,1);
      label(d,7,25,"!");
      label(d,63,19+f%3,"?");
      label(d,0,41,"!!");
    } else if(status) {
      mood=stop?PAUSE:PUZZLED;
      text=stop || !message || f%50<28 ? status : message;
      if(stop) { d.fillRect(5,19,4,12,1); d.fillRect(12,19,4,12,1); }
      else {
        d.drawCircle(10,23+f%3,6,1);
        d.drawLine(14,27+f%3,18,31+f%3,1);
      }
    } else if(ProfileStore::needsImport()) {
      mood=PAUSE; text="Importa da app";
    } else if(state==IrrigationState::WATERING && ir.isDelivering()) {
      water=true; x=23; mood=DRINK;
      timer=ir.getTimerRemainingMs();
      unsigned long total=ir.getDoseDurationMs();
      int p=total ? 100-timer*100/total : 100;
      wateringCan(d,p,f);
      d.drawRect(48,41,24,6,1);
      if(p>=5) d.fillRect(50,43,p/5,2,1);
      text="Glu glu glu!";
    } else if(state==IrrigationState::WAITING_LIMIT ||
              (state==IrrigationState::MONITORING && hum<ACTIVE_PROFILE.minHumidity && ir.getIntervalLeft())) {
      mood=THIRSTY;
      bool limit=state==IrrigationState::WAITING_LIMIT;
      timer=limit?ir.getTimerRemainingMs():ir.getIntervalLeft();
      text=limit?"Limite acqua":"Pausa acqua";
      d.drawRoundRect(6,18,8,11,3,1);
      d.fillRect(4,23,12,9,1);
      d.drawFastVLine(10,26,4,0);
    } else if(state==IrrigationState::ABSORBING || state==IrrigationState::WATERING) {
      mood=REST; timer=ir.getTimerRemainingMs();
      text=ir.getIntervalLeft() && ir.getTimerLabel() && !strcmp(ir.getTimerLabel(),"Intervallo")
           ?"Aspetto ancora...":"Sto bevendo...";
      drop(d,9,20+f%10);
      for(int i=-1;i<=1;i++) d.drawLine(9,30,9+i*6,34+int(f%6),1);
    } else if(celebrating || hum>=ACTIVE_PROFILE.targetHumidity) {
      mood=celebrating?CHEER:HAPPY;
      text=celebrating?"Grazie!":(f%140<70?"Sono sazia!":"Sto benissimo!");
      int t=celebrating?int((now-reward)/80):int(f%183);
      if(t<8) y-=t<4?t:7-t;
      sparkle(d,9,23,1+f%3);
      if(celebrating || f%93<24) heart(d,62,40-int(f%24));
      else sparkle(d,65,21,3-f%3);
    } else if(hum<ACTIVE_PROFILE.minHumidity) {
      mood=THIRSTY; text="Ho sete!";
      d.drawRoundRect(55,17,18,15,6,1);
      drop(d,64,25); d.fillCircle(56,34,1,1);
      d.drawPixel(53,37,1);
      drop(d,12,28+f%19);
    } else if(vigor<48) text="Un po' di sete...";
    else if(f%160>95) text="Cresco piano piano";
    if(timer && !water) {
      d.drawTriangle(60,31,70,31,65,38,1);
      d.drawTriangle(60,45,70,45,65,38,1);
      d.drawFastHLine(62,43,7,1);
      d.drawPixel(65,39+f%4,1);
    }
    plant(d,x,y,vigor,mood,f,100,looking || f%127<12);
    panel(d,hum,ir,water,timer);
    caption(d,text);
    d.display();
  }
};
