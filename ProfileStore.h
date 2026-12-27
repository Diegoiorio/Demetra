#pragma once
#include "Config.h"
#if defined(ARDUINO_ARCH_ESP32)
#include <Preferences.h>
#else
#include <EEPROM.h>
#endif

namespace ProfileStore {
  struct Command {
    char code[7];
    uint8_t category;
    uint8_t fields[6];
  };
  struct Record {
    uint8_t version;
    Command data;
    uint8_t check;
  };
  static_assert(sizeof(Command)==14,"DM3 frame");
  static Command current={"FICUS",1,{35,60,15,20,2,100}};
  static int legacy=-1;
  static uint8_t legacyCustom[6];

  inline PlantProfile profile(const Command& c) {
    auto v=c.fields;
    return {c.code,v[0],v[1],v[2],v[3],v[4],v[5],c.category};
  }
  inline bool valid(const Command& c) {
    if(!c.code[0] || c.code[6] || c.category>7) return false;
    bool end=false;
    for(char ch:c.code) {
      if(!ch) end=true;
      else if(end || !((ch>='A' && ch<='Z') || (ch>='0' && ch<='9'))) return false;
    }
    auto v=c.fields;
    return v[0]>=1 && v[0]<v[1] && v[1]<=100 &&
      v[2]>=5 && v[2]<=25 && v[3]>=1 && v[3]<=120 && v[4]>=1 &&
      v[4]<=48 && v[5]>=v[2] && v[5]<=120;
  }
  inline uint8_t checksum(const Command& c) {
    uint8_t sum=0x5B ^ c.category;
    for(char ch:c.code) sum=uint8_t(sum*31+ch);
    for(auto b:c.fields) sum=uint8_t(sum*31+b);
    return sum;
  }
  inline bool loadBytes(void* data,size_t n) {
#if defined(ARDUINO_ARCH_ESP32)
    Preferences prefs;
    if(!prefs.begin("demetra",true)) return false;
    bool ok=prefs.getBytesLength("plant")==n && prefs.getBytes("plant",data,n)==n;
    prefs.end();
    if(!ok) return false;
#else
    for(size_t i=0;i<n;i++) EEPROM.get(i,static_cast<uint8_t*>(data)[i]);
#endif
    return true;
  }
  inline bool read(Record& r) {
    return loadBytes(&r,sizeof r) && r.version==2 && r.check==checksum(r.data) && valid(r.data);
  }
  inline bool save(const Command& c) {
    if(!valid(c)) return false;
    if(legacy<0 && !memcmp(&c,&current,sizeof c)) return true;
    Record r={2,c,checksum(c)};
#if defined(ARDUINO_ARCH_ESP32)
    Preferences prefs;
    if(!prefs.begin("demetra",false)) return false;
    bool ok=prefs.putBytes("plant",&r,sizeof r)==sizeof r;
    prefs.end();
    if(!ok) return false;
#else
    EEPROM.put(0,r);
#endif
    Record verify{};
    if(!read(verify) || memcmp(&verify.data,&c,sizeof c)) return false;
    current=c;
    legacy=-1;
    return true;
  }
  inline void restore() {
    Record r{};
    if(!SIMULATION_MODE) return;
    if(read(r)) {
      current=r.data;
    } else {
      // v0.3 stored only an index and the last custom settings.
      uint8_t old[9]={};
      if(!loadBytes(old,9) || old[0]!=1 || old[1]>=23) return;
      uint8_t sum=0x5B ^ old[1];
      for(int i=2;i<8;i++) sum=uint8_t(sum*31+old[i]);
      if(old[8]!=sum) return;
      Command previous={"CUSTOM",0,{}};
      memcpy(previous.fields,old+2,6);
      if(!valid(previous)) return;
      legacy=old[1];
      memcpy(legacyCustom,old+2,6);
      if(legacy==3) current=previous;
      else if(legacy!=0) {
        current=previous;
        strcpy(current.code,"IMPORT");
      }
    }
    ACTIVE_PROFILE=profile(current);
  }
  inline bool needsImport(){ return legacy>0 && legacy!=3; }
}
