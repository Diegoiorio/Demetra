#pragma once
#include "ProfileStore.h"

// D4: una lettura ATT anche con MTU 23. Non usare strlen sui dati binari.
struct BleState {
  uint8_t bytes[21]={};
};
static_assert(sizeof(BleState)<22,"Lo stato BLE deve stare in una risposta ATT corta");

inline BleState encodeBleState(int humidity,int used,const char* status,bool accepted) {
  // Indici condivisi con android/BleState.java. Aggiungere solo in coda.
  static const char* const labels[]={
    "Monitoraggio",
    "Irrigazione",
    "Assorbimento",
    "Attesa limite",
    "Errore",
    "Importa da app",
    "Stop manuale",
    "Diagnostica",
    "Calibrazione ADC",
    "Calibrazione pompa",
    "Avvio sicuro",
    "Attesa ARM",
    "Limite dosi raggiunto",
    "Pompa non calibrata",
    "Durata dose non valida",
    "Avvio pompa rifiutato",
    "Errore registrazione dose",
    "Umidita non aumenta",
    "ADC non calibrato",
    "ADC fuori range",
    "Guasto simulato",
    "Errore sensore",
    "Umidita non valida",
    "Sconosciuto"
  };
  uint8_t index=0;
  while(index+1<int(sizeof(labels)/sizeof(labels[0])) && strcmp(labels[index],status)) ++index;
  BleState result;
  auto b=result.bytes;
  b[0]=0xD4;
  memcpy(b+1,ACTIVE_PROFILE.name,strlen(ACTIVE_PROFILE.name));
  memcpy(b+7,ProfileStore::legacy>=0 ? ProfileStore::legacyCustom : ProfileStore::current.fields,6);
  b[13]=ACTIVE_PROFILE.category | ((ProfileStore::legacy+1)<<3);
  b[14]=humidity<0 ? 255 : humidity;
  b[15]=used;
  b[16]=used>>8;
  b[17]=index | (accepted ? 128 : 0);
  b[18]=doseMl();
  b[19]=waterLimitMl();
  b[20]=waterLimitMl()>>8;
  return result;
}
