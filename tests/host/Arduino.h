#pragma once
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <math.h>
#include <initializer_list>
#define PROGMEM
#define HIGH 1
#define LOW 0
#define OUTPUT 1
#define A0 0
#define A4 4
#define A5 5
#define constrain(v,l,h) ((v)<(l)?(l):(v)>(h)?(h):(v))
inline long map(long v,long l,long h,long a,long b){return a+(v-l)*(b-a)/(h-l);}
struct W{void begin(){}}; static W Wire;
static unsigned long clockMs;
inline unsigned long millis(){return clockMs;}
inline void digitalWrite(int,int){}
inline void pinMode(int,int){}
inline void analogReadResolution(int){}
inline int analogRead(int){return 0;}
