#pragma once
#include <Adafruit_SSD1306.h>
#include "Config.h"

namespace Garden {
using Screen = Adafruit_SSD1306;
enum Mood { CALM, HAPPY, THIRSTY, DRINK, REST, PUZZLED, PAUSE, CHEER };

inline void drop(Screen& d,int x,int y) {
  d.fillTriangle(x,y-4,x-2,y,x+2,y,1);
  d.fillCircle(x,y,2,1);
  d.drawPixel(x-1,y,0);
}

inline void sparkle(Screen& d,int x,int y,int r) {
  d.drawFastHLine(x-r,y,2*r+1,1);
  d.drawFastVLine(x,y-r,2*r+1,1);
  if(r>=3) d.fillRect(x-1,y-1,3,3,1);
}

inline void heart(Screen& d,int x,int y) {
  static const uint8_t rows[]={0x66,0xff,0xff,0xff,0x7e,0x3c,0x18};
  d.drawBitmap(x,y,rows,8,7,1);
}

// Il bordo fra le due fasce fisiche e' fra le righe 15 e 16.
// Disegno per colonne: la nervatura segue la curvatura della foglia.
inline void leaf(Screen& d,int x,int side,int vigor,int growth,int sway) {
  int reach=(16+vigor/18+sway)*growth/100;
  if(reach<1) return;
  int lift=(vigor*12/100+sway+1)*growth/100;
  for(int i=0;i<=reach;i++) {
    int t=i*100/reach;
    int arch=4*t*(100-t)/100;
    int mid=15-(lift*t+arch*(7-vigor/25)*growth/100)/100;
    int r=(arch*(3+vigor/50)*growth+5000)/10000;
    int top=constrain(mid-r,0,15), bottom=constrain(mid+r,0,15);
    int col=x+side*i;
    d.drawFastVLine(col,top,bottom-top+1,1);
    if(t>12 && t<76 && r>=2 && mid<14) d.drawPixel(col,mid+1,0);
  }
}

// Silhouette nella fascia gialla, da y=0 a y=15. Le estremità
// scendono quando manca acqua, senza invadere il vaso.
inline void crown(Screen& d,int x,int vigor,int spread,int sway) {
  int group=ACTIVE_PROFILE.category;
  if(group==0 || spread<85) {
    leaf(d,x,-1,vigor,spread,sway);
    leaf(d,x,1,vigor,spread,-sway);
    return;
  }
  int dropBy=(100-vigor)/25;
  int cx=x+sway, y=4+dropBy;
  d.drawLine(x,15,cx,y,1);
  switch(group) {
    case 1: // bonsai a palchi
      d.drawLine(x-1,15,cx-3,10,1);
      d.drawLine(cx-3,10,cx,y,1);
      for(int side : {-1,1}) {
        int a=cx+side*12,b=9+dropBy/2+side;
        d.drawLine(cx,13,a,b,1);
        d.fillRoundRect(a-7,b-2,15,5,2,1);
        d.fillCircle(a, b-2, 2,1);
      }
      d.fillRoundRect(cx-9,y-3,19,5,2,1);
      d.drawFastHLine(cx-4,y-2,5,0);
      break;
    case 2: // agave
      for(int i=-2;i<=2;i++)
        d.fillTriangle(x+i*3-2,15,x+i*3+2,15,cx+i*8,1+abs(i)*4+dropBy,1);
      break;
    case 3: // spiga aromatica
      for(int j=0;j<3;j++)for(int s : {-1,1}){
        int a=cx+s*(5+j*3), b=j*4+dropBy;
        d.fillTriangle(cx,5+j*5,a,b,a-s*2,b+3,1);
        d.drawLine(cx,5+j*5,a,b+1,1);
      }
      d.fillCircle(cx,y-1,2,1);
      break;
    case 4: // fiore
      for(int s : {-1,1}){
        d.fillCircle(cx+s*4,y+1,3,1);
        d.fillTriangle(x,15,x+s*11,10+dropBy,x+s*8,15,1);
      }
      d.fillCircle(cx,y-1,3,1); d.fillCircle(cx,y+4,3,1);
      d.fillCircle(cx,y+1,2,0);
      break;
    case 5: // orto
      for(int s : {-1,1}){
        d.drawLine(cx,3,cx+s*9,y,1);
        d.fillCircle(cx+s*9,y+3,4,1);
        d.drawPixel(cx+s*9-1,y+2,0);
      }
      d.fillTriangle(cx,6,cx-6,0,cx+6,0,1);
      break;
    case 6: // frutto
      d.fillCircle(cx,y+2,5,1);
      d.drawFastVLine(cx-3,y+1,3,0);
      d.fillTriangle(cx,y,cx+7,0,cx+13,1,1);
      d.fillTriangle(cx,y,cx-8,0,cx-13,2,1);
      break;
    case 7: // palma
      for(int s : {-1,1}){
        int base=5+dropBy;
        d.fillTriangle(cx,base,cx+s*8,0+dropBy,cx+s*4,base,1);
        d.fillTriangle(cx,base,cx+s*14,base-3,cx+s*19,base+2,1);
        d.fillTriangle(cx,base,cx+s*11,base+2,cx+s*14,base+6,1);
        d.drawLine(cx,base,cx+s*7,base+6,1);
      }
      break;
  }
}

inline void plant(Screen& d,int x,int y,int vigor,Mood mood,
                  unsigned long f,int growth=100,bool look=false) {
  int wave=(f%32<16 ? int(f%16) : 15-int(f%16))/6;
  if(growth>0) {
    int stem=(y-16)*constrain(growth,0,30)/30;
    if(stem) d.fillRect(x-1,y-stem,3,stem,1);
    if(growth>30) {
      int spread=(growth-30)*100/70;
      crown(d,x,vigor,spread,wave-1);
    }
  } else d.fillCircle(x,y-2,3,1);

  // Vaso chiaro, bordo arrotondato e fondo rastremato.
  d.fillRoundRect(x-18,y,37,5,2,1);
  d.drawFastHLine(x-15,y+3,31,0);
  for(int i=0;i<16;i++) {
    int r=15-i/5;
    d.drawFastHLine(x-r,y+5+i,2*r+1,1);
  }
  if(growth<65) return;
  bool blink=f%57<2 || f%113==6 || f%113==9;
  for(int side=-1;side<=1;side+=2) {
    int a=x+side*7,b=y+11;
    if(mood==CHEER || mood==DRINK || (mood==HAPPY && f%91<9)) {
      d.drawLine(a-3,b+1,a,b-2,0);
      d.drawLine(a,b-2,a+3,b+1,0);
      d.drawFastHLine(a-1,b-1,3,0);
    } else if(blink || mood==REST || mood==PAUSE || (mood==CALM && f%159<9)) {
      d.drawFastHLine(a-2,b,5,0);
      d.drawFastHLine(a-1,b+1,3,0);
    } else {
      a+=look ? 2 : (f%81<9 ? -1 : 0);
      int h=mood==THIRSTY ? 3 : (mood==PUZZLED && side<0 ? 4 : 6);
      d.fillRoundRect(a-2,b-h/2,5,h,2,0);
      d.drawPixel(a-1,b-h/2+1,1);
      if(mood==THIRSTY) d.drawLine(a-side*3,b-4,a+side*2,b-2,0);
    }
    d.drawFastHLine(x+side*9-1,y+15,3,0);
  }
  int m=y+15;
  if((mood==DRINK && f%5<3) || mood==PUZZLED || (mood==CALM && f%159<9))
    d.fillCircle(x,m,2,0);
  else if(mood==THIRSTY || vigor<30) {
    d.drawFastHLine(x-2,m,5,0);
    d.drawPixel(x-3,m+1,0); d.drawPixel(x+3,m+1,0);
  } else if(mood==CHEER || mood==HAPPY || mood==DRINK) {
    d.fillCircle(x,m,3,0);
    d.fillRect(x-3,m-3,7,3,1);
    d.drawFastHLine(x-1,m+2,3,1);
  } else {
    d.drawFastHLine(x-2,m+1,5,0);
    d.drawPixel(x-3,m,0); d.drawPixel(x+3,m,0);
  }
}

inline void wateringCan(Screen& d,int progress,unsigned long f) {
  int edge=progress<50 ? progress : 100-progress;
  int x=52+(edge<12 ? (12-edge)/3 : 0);
  int y=20+(edge<18 ? 2 : 0);
  d.drawCircle(x+13,y+5,5,1);
  d.fillRoundRect(x,y,14,12,2,1);
  d.drawRoundRect(x+3,y-4,9,7,2,1);
  d.drawFastHLine(x+2,y+2,10,0);
  int lip=y+2-(edge<18 ? (18-edge)/5 : 0);
  d.fillTriangle(x,y+11,x+1,y+6,x-10,lip,1);
  d.drawLine(x-8,lip-2,x-12,lip+3,1);
  if(edge<8) return;
  for(int i=0;i<3;i++) {
    int t=(f+i*2)%6;
    int a=x-14-t+i*2;
    d.drawLine(a,24+t,a-1,26+t,1);
    if(t>3) sparkle(d,39+i*2,28-i,1);
  }
}
}
