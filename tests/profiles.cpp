#define ARDUINO_UNOR4_WIFI 1
#define CONNECTION_MODE 0
#include "PlantLink.h"
#include "BleState.h"
#include <cassert>
int main(int argc,char** argv){
  Pump p;
  Irrigation ir(p);
  using namespace ProfileStore;
  const Command ficus={"FICUS",1,{35,60,15,20,2,100}};
  const Command aloe={"ALOE",2,{15,30,10,30,24,30}};
  const Command pothos={"POTHOS",0,{30,55,20,20,2,120}};
  const Command my={"ORTO7",5,{42,71,16,25,5,85}};
  auto reset=[&](){
    ACTIVE_PROFILE=DEFAULT_ACTIVE_PROFILE;
    current=ficus;
    legacy=-1;
    restore();
  };
  reset();
  assert(!strcmp(ACTIVE_PROFILE.name,"FICUS"));
  assert(!ir.selectProfile({"BAD",8,{30,50,15,20,2,80}}));
  assert(!ir.selectProfile({"A|B",1,{30,50,15,20,2,80}}));
  assert(!ir.selectProfile({"ABC",1,{60,40,15,20,2,100}}));
  assert(!ir.selectProfile({"ABC",1,{35,60,26,20,2,100}}));
  assert(!ir.selectProfile({"ABC",1,{35,60,15,20,2,10}}));
  assert(ir.selectProfile(my));
  int before=EEPROM.writes;
  assert(ir.selectProfile(my) && EEPROM.writes==before);
  reset();
  assert(ACTIVE_PROFILE.minHumidity==42 && doseMl()==16 && waterLimitMl()==85);
  assert(!strcmp(ACTIVE_PROFILE.name,"ORTO7") && ACTIVE_PROFILE.category==5);
  EEPROM.bytes[2]^=1;
  reset();
  assert(!strcmp(ACTIVE_PROFILE.name,"FICUS"));
  for(int id=0;id<23;id++){
    uint8_t old[]={1,uint8_t(id),30,50,15,20,2,80,uint8_t(0x5B^id)};
    for(int j=2;j<8;j++)old[8]=uint8_t(old[8]*31+old[j]);
    EEPROM.put(0,old);
    reset();
    assert(legacy==id && needsImport()==(id!=0 && id!=3));
    if(needsImport()){ for(int i=0;i<5;i++)ir.update(0);assert(!p.isActive()); }
    assert(ir.selectProfile(ficus));
    reset();
    assert(legacy==-1 && !strcmp(ACTIVE_PROFILE.name,"FICUS"));
  }
  if(argc>1){
    FILE* frames=fopen(argv[1],"rb");
    FILE* replies=argc>2?fopen(argv[2],"wb"):nullptr;
    assert(argc<=2 || replies);
    assert(frames);
    Command received{};
    int count=0;
    while(fread(&received,1,sizeof received,frames)==sizeof received){
      assert(ir.selectProfile(received));
      reset();
      assert(!memcmp(&received,&current,sizeof current));
      assert(!strcmp(ACTIVE_PROFILE.name,received.code));
      assert(ACTIVE_PROFILE.category==received.category);
      if(replies){
        for(int humidity:{-1,0,61,100}){
          auto packet=encodeBleState(humidity,15,humidity<0?"ADC fuori range":"Monitoraggio",humidity>0);
          assert(fwrite(packet.bytes,1,sizeof packet.bytes,replies)==21);
        }
      }
      count++;
    }
    fclose(frames);
    if(replies)fclose(replies);
    assert(count==81 && ir.selectProfile(ficus));
  }
  WaterBudget b;
  for(int i=0;i<4;i++){clockMs=i*1000;assert(b.recordDose());}
  assert(b.getUsedMl()==60);
  assert(ir.selectProfile(aloe));
  assert(!b.canWater() && b.getRemainingMl()==0 && b.getWaitMs()==119000);
  clockMs=122000;b.update();assert(b.getUsedMl()==15 && b.canWater());
  assert(b.recordDose() && b.getUsedMl()==25);
  assert(ir.selectProfile(pothos));assert(b.recordDose() && b.getUsedMl()==45);
  for(int i=0;i<3;i++)ir.update(0);
  assert(p.isActive() && !ir.selectProfile(ficus));
  clockMs+=4000;p.update();ir.update(75);assert(!ir.selectProfile(ficus));
  clockMs+=10000;ir.update(75);assert(ir.selectProfile(ficus));
  assert(ir.getWaterUsedMl()==20);
  char reply[160];StartupSafety safe;MoistureSensor sensor;
  formatState(reply,ir,safe,sensor,true);
  int pipes=0;
  for(char* q=reply;*q;q++)pipes+=*q=='|';
  assert(pipes==17 && !strncmp(reply,"DM3|FICUS|",10));
  puts("OK: catalog, settings, restore, budget, state machine, DM3");
}
