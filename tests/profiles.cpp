#define ARDUINO_UNOR4_WIFI 1
#define CONNECTION_MODE 0
#include "PlantLink.h"
#include <cassert>
int main(){
  Pump p;
  Irrigation ir(p);
  auto select=[&](uint8_t id){return ir.selectProfile({id,{}},false);};
  ProfileStore::restore();
  assert(!strcmp(ACTIVE_PROFILE.name,"FICUS"));
  assert(!select(PROFILE_COUNT));
  for(int id=0;id<PROFILE_COUNT;id++){
    assert(select(id));
    assert(!strcmp(ACTIVE_PROFILE.name,PLANT_PROFILES[id].name));
    assert(strlen(ACTIVE_PROFILE.name)<=6);
    assert(p.calculateDurationMs(doseMl())>0);
  }
  assert(!ir.selectProfile({3,{60,40,15,20,2,100}},true));
  assert(!ir.selectProfile({3,{35,60,26,20,2,100}},true));
  assert(!ir.selectProfile({3,{35,60,15,20,2,10}},true));
  assert(ir.selectProfile({3,{42,71,16,25,5,85}},true));
  int before=EEPROM.writes;
  assert(select(3) && EEPROM.writes==before);
  auto reset=[](){
    ACTIVE_PROFILE=DEFAULT_ACTIVE_PROFILE;
    ProfileStore::current={0,{30,50,15,20,2,80}};
    ProfileStore::restore();
  };
  reset();
  assert(ACTIVE_PROFILE.minHumidity==42 && doseMl()==16);
  assert(select(0));
  reset();
  assert(select(3) && waterLimitMl()==85);
  EEPROM.bytes[2]^=1;
  reset();
  assert(!strcmp(ACTIVE_PROFILE.name,"FICUS"));
  WaterBudget b;
  for(int i=0;i<4;i++){clockMs=i*1000;assert(b.recordDose());}
  assert(b.getUsedMl()==60);
  assert(select(2));
  assert(!b.canWater() && b.getRemainingMl()==0 && b.getWaitMs()==119000);
  clockMs=122000;b.update();assert(b.getUsedMl()==15 && b.canWater());
  assert(b.recordDose() && b.getUsedMl()==25);
  assert(select(1));assert(b.recordDose() && b.getUsedMl()==45);
  for(int i=0;i<3;i++)ir.update(0);
  assert(p.isActive() && !select(0));
  clockMs+=4000;p.update();ir.update(75);assert(!select(0));
  clockMs+=10000;ir.update(75);assert(select(0));
  assert(ir.getWaterUsedMl()==20);
  char reply[160];StartupSafety safe;MoistureSensor sensor;
  formatState(reply,ir,safe,sensor,true);
  int pipes=0;
  for(char* q=reply;*q;q++)pipes+=*q=='|';
  assert(pipes==15 && !strncmp(reply,"DM2|FICUS|",10));
  puts("OK: catalog, settings, restore, budget, state machine, DM2");
}
