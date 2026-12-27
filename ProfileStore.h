#pragma once
#include "Config.h"
#if defined(ARDUINO_ARCH_ESP32)
#include <Preferences.h>
#else
#include <EEPROM.h>
#endif

namespace ProfileStore {
  struct Command {
    uint8_t id;
    uint8_t fields[6];
  };
  struct Record {
    uint8_t version;
    Command data;
    uint8_t check;
  };
  static Command current = {uint8_t(SELECTED_PLANT),{30,50,15,20,2,80}};

  inline PlantProfile custom(const Command& c) {
    auto v=c.fields;
    return {"CUSTOM",v[0],v[1],v[2],v[3],v[4],v[5]};
  }
  inline bool valid(const Command& c) {
    auto v=c.fields;
    return c.id<PROFILE_COUNT && v[0]>=1 && v[0]<v[1] && v[1]<=100 &&
      v[2]>=5 && v[2]<=25 && v[3]>=1 && v[3]<=120 && v[4]>=1 &&
      v[4]<=48 && v[5]>=v[2] && v[5]<=120;
  }
  inline uint8_t checksum(const Command& c) {
    uint8_t sum=0x5B ^ c.id;
    for(auto b:c.fields) sum=uint8_t(sum*31+b);
    return sum;
  }
  inline bool read(Record& r) {
#if defined(ARDUINO_ARCH_ESP32)
    Preferences prefs;
    if(!prefs.begin("demetra",true)) return false;
    bool ok=prefs.getBytes("plant",&r,sizeof r)==sizeof r;
    prefs.end();
    if(!ok) return false;
#else
    EEPROM.get(0,r);
#endif
    return r.version==1 && r.check==checksum(r.data) && valid(r.data);
  }
  inline bool save(const Command& c) {
    if(!valid(c)) return false;
    if(!memcmp(&c,&current,sizeof c)) return true;
    Record r={1,c,checksum(c)};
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
    return true;
  }
  inline void restore() {
    Record r{};
    if(!SIMULATION_MODE || !read(r)) return;
    current=r.data;
    ACTIVE_PROFILE=current.id==CUSTOM_ID ? custom(current) : PLANT_PROFILES[current.id];
  }
}
