#pragma once
struct FakeStorage {
  uint8_t bytes[64]={};
  int writes=0;
  template<class T> void get(int address,T& data){memcpy(&data,bytes+address,sizeof data);}
  template<class T> void put(int address,const T& data){memcpy(bytes+address,&data,sizeof data);writes++;}
};
static FakeStorage EEPROM;
