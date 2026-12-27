package it.diego.demetra;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;

// Coordinate locali 120 x 120. Stessa illustrazione per miniature e scena animata.
final class Sprout extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final boolean live;
    private final int ink=0xff173e37, jade=0xff248970, mint=0xff7dcc83,
        lemon=0xffd5ec76, peach=0xffff997d, white=0xfffffcdf;
    private Canvas c;
    private int id;
    private float dryness, target;
    private long joy;
    private String phase="";
    private boolean stale=true;
    Sprout(Context ctx,int plant,boolean animate){
        super(ctx);
        id=plant;
        live=animate;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    void update(int plant,int h,int low,int high,String state){
        if(!stale && id==plant && phase.equals("Assorbimento") &&
           state.equals("Monitoraggio") && h>=high) joy=SystemClock.uptimeMillis()+2200;
        stale=false;
        phase=state;
        id=plant;
        target=h<0?0:Math.min(1,Math.max(0,(high-h)/(float)Math.max(1,high-low)));
        invalidate();
    }
    void offline(){stale=true;phase="";joy=0;target=0;invalidate();}
    private void oval(float x,float y,float a,float b,int color){
        p.setColor(color);c.drawOval(x-a,y-b,x+a,y+b,p);
    }
    private void bar(float x,float y,float u,float v,float width,int color){
        p.setColor(color);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);
        c.drawLine(x,y,u,v,p);
    }
    private void leaf(float x,float y,float angle,float length,float w,int color){
        c.save();c.translate(x,y);c.rotate(angle);
        path.reset();path.moveTo(0,0);
        path.cubicTo(-w,-length*.2f,-w,-length*.8f,0,-length);
        path.cubicTo(w,-length*.8f,w,-length*.2f,0,0);
        p.setColor(color);c.drawPath(path,p);
        bar(0,-1,0,-length*.64f,1.3f,0x55204639);
        c.restore();
    }
    private void bloom(float x,float y,int color,int petals,float r){
        c.save();c.translate(x,y);
        for(int i=0;i<petals;i++){c.rotate(360f/petals);oval(0,-r,r*.75f,r,color);}
        oval(0,0,r*.78f,r*.78f,0xffffcf55);c.restore();
    }
    private static final int[] petals={0xfff880bf,0xfffff8dd,0xffff8551,0xffb697ed,0xfff9efce,0xff88aaff,0xffff6d55};
    private static final int[] fruit={0xffffdf54,0xffff9932,0xffffba51,0xff6970bf,0xffff5654,0xffda427c};
    private void garden(){
        int g=Catalog.category[id];
        int k=id>=Catalog.BASE?0:id;
        int green=k%3==0?0xff29886d:k%3==1?0xff50ab70:0xff7cba57;
        if(g==1){
            int color=k==33?0xffed7151:k==36?0xff91b57d:green;
            bar(60,70,51,48,8,0xffa36446);bar(51,48,68,28,6,0xffa36446);
            for(int j=0;j<3;j++){
                int x=j==0?61:j==1?34:82,y=j==0?22:j==1?40:46;
                bar(56,47,x,y,4,0xffa36446);
                for(int a=-1;a<=1;a++){
                    if(k==34)leaf(x+a*8,y+9,a*22,26,10,color);
                    else oval(x+a*10,y+Math.abs(a)*4,11+k%4,9+k%5,a==0?color:jade);
                }
                if(k==35||k==37)bloom(x,y,k==35?white:peach,5,4);
                if(k==32||k==38)oval(x-3,y-5,8,4,k==32?mint:lemon);
            }
        }else if(g==4){
            int color=petals[Math.max(0,k-52)];
            for(int j=-1;j<=1;j++){
                int x=60+j*24,y=26+Math.abs(j)*14;
                bar(60,70,x,y,3,jade);leaf(60,68,j*65,29,11,green);
                if(k==57)for(int a=-1;a<=1;a++)bloom(x+a*8,y+(a==0?-6:2),color,5,5);
                else bloom(x,y,color,k==56||k==58?11:4+k%3,k==55?9:7);
            }
        }else if(g==6 || g==5 && (k==59||k==60||k>=63&&k<=66)){
            int color=g==6?fruit[Math.max(0,k-69)]:k==65?0xff82469e:k==64||k==63?jade:0xffff574b;
            for(int j=-1;j<=1;j++){
                int x=60+j*25,y=26+Math.abs(j)*15;
                bar(60,69,x,y,3,jade);
                leaf(x,y-2,j==1?-50:38,21,10,mint);
                if(k==72||k==74){
                    for(int i=0;i<6;i++)oval(x+(i%3-1)*7,y+6+i/3*8,6,6,color);
                }else{
                    c.save();c.rotate(j*17,x,y);
                    int r=k==60?5:k==64?7:k==71?14:11;
                    oval(x,y+9,r,k==60||k==63||k==64||k==65?16:k==69?14:11,color);
                    oval(x-3,y+5,2,3,0x88ffffff);
                    if(k==73)for(int i=0;i<4;i++)oval(x-6+i*4,y+10+i%2*4,1,1,white);
                    if(k==66)oval(x,y+16,7,5,white);
                    c.restore();
                }
            }
        }else if(g==2){
            if(k==41||k==45){
                for(int j=-1;j<=1;j++){
                    oval(60+20*j,49+5*Math.abs(j),13,k==45?23:14,green);
                    if(k==41)bar(60+j*20,38,60+j*20,50,2,jade);
                }
                if(k==45)bloom(80,29,peach,5,4);
            }else{
                for(int i=-3;i<=3;i++)
                    leaf(60+i*3,70,i*(k==42?30:21),55-Math.abs(i)*6,k==43?5:12,
                         i%2==0?green:k==39?0xff9ed5ce:mint);
                if(k==44)bloom(60,19,peach,7,7);
                if(k==40)for(int i=0;i<5;i++)bar(56,26+6*i,64,26+6*i,2,white);
            }
        }else{
            int branches=(k==26||k==29)?2:3;
            for(int j=-branches;j<=branches;j++){
                int angle=j*(k==48?10:16+k%8),len=54-Math.abs(j)*(k%5+1);
                int color=j%2==0?green:k==31?0xffae80bb:k==80?0xffd77f9b:mint;
                if(k==26||k==29||k==46||k==49){
                    c.save();c.rotate(j*(k==46?32:k==49?26:39),60,68);bar(60,68,60,68-len,2,jade);
                    oval(60,68-len,k==26?12:9,10,color);
                    if(g==3)oval(68,73-len,6,5,lemon);
                    c.restore();
                }else{
                    leaf(60,70,angle,len,k==23||k==48?3:k==27?6:k==77?16:9+k%6,color);
                    if(k==67||k==78||k==80){
                        c.save();c.rotate(angle,60,70);bar(60,65,60,30,2,k==67?peach:lemon);c.restore();
                    }
                }
            }
            if(k==61||k==68||k==76||k==30||k==77||k==25){
                for(int j=-1;j<=1;j++){
                    int angle=j*(k==77?42:k==30?65:32);
                    int col=k==61?lemon:k==76?0xff126451:k==30?mint:jade;
                    leaf(60,70,angle,k==61?32:k==68?39:55,k==30?5:k==76?21:15,col);
                }
            }
            if(k==75)for(int i=0;i<3;i++)leaf(60,34,25+i*24,24,5,0xffffa74c);
            if(k==79)bloom(60,28,0xffec6278,3,10);
        }
    }

    private void foliage(){
        if(id>=23){garden();return;}
        bar(60,73,60,37,4,jade);
        switch(id){
            case 0:
                bar(60,69,55,50,8,0xffac7153);bar(55,50,67,34,6,0xffac7153);
                bar(55,54,34,40,4,0xffac7153);bar(61,49,82,43,4,0xffac7153);
                oval(34,39,19,11,jade);oval(31,35,13,9,mint);
                oval(81,43,18,11,mint);oval(87,39,10,7,lemon);
                oval(62,25,26,14,jade);oval(56,21,17,11,mint);oval(69,18,11,7,lemon);break;
            case 10:
                for(int s=-1;s<=1;s+=2){
                    bar(60,40,60+s*22,24,3,jade);
                    bar(60+s*22,24,60+s*37,62,2,jade);
                    for(int i=0;i<3;i++){
                        int x=60+s*(22+7*i),y=23+16*i;
                        for(int k=-1;k<=1;k++)leaf(x,y,180+k*64,14,6,i==1?mint:jade);
                    }
                }
                leaf(60,42,0,29,12,mint);break;
            case 1:
                for(int s:new int[]{-1,1}){
                    bar(60,43,60+s*30,37,3,jade);bar(60+s*30,37,60+s*36,66,2,jade);
                    for(int i=0;i<3;i++)leaf(60+s*(16+i*9),36+i*9,s*(90+i*35),21,id==1?13:7,i==1?lemon:mint);
                }
                leaf(60,44,-18,32,14,jade);leaf(60,48,38,28,12,mint);break;
            case 2: case 5: case 13: case 16:
                for(int k=-2;k<=2;k++){
                    float a=k*(id==5?9:id==2?32:19);
                    float l=57-Math.abs(k)*7;
                    leaf(60+k*5,72,a,l,id==13||id==16?4:9,k%2==0?jade:mint);
                    if(id==5)leaf(60+k*5,72,a,l-4,2,lemon);
                    if(id==16||id==13){
                        c.save();c.translate(60+k*5,72);c.rotate(a);
                        for(int i=0;i<5;i++){
                            if(id==16)oval(i%2*4-2,-l+i*4,4,4,i%2==0?0xffa78cf5:0xff785bb4);
                            else leaf(0,-i*7-9,i%2==0?37:-37,18,3,mint);
                        }c.restore();
                    }
                }break;
            case 4:
                for(int s=-1;s<=1;s++){
                    c.save();c.translate(60,68);c.rotate(s*48);
                    leaf(0,0,0,55,21,s==0?mint:jade);
                    for(int j=0;j<3;j++)bar(4,-17-j*8,12,-21-j*8,2,ink);
                    c.restore();
                }break;
            case 8: case 9:
                for(int k=-1;k<=1;k++){
                    c.save();c.translate(60,71);c.rotate(39*k);bar(0,0,0,-51,2,jade);
                    for(int j=0;j<5;j++)for(int s=-1;s<=1;s+=2)
                        leaf(0,-8-j*9,s*56,19-j*2,id==9?3:7,j%2==0?mint:jade);
                    c.restore();
                }break;
            case 21:
                bar(60,68,60,22,22,jade);bar(60,50,36,50,12,jade);bar(36,50,36,34,12,jade);
                bar(60,57,84,57,13,mint);bar(84,57,84,27,13,mint);
                for(int i=0;i<6;i++)oval(56+i%2*7,23+i*7,1.7f,2,lemon);
                bloom(83,20,peach,5,4);break;
            case 6: case 7: case 17: case 18: case 19: case 20:
                int color=id==6?white:id==7?0xffdf9bec:id==17?0xffff594c:id==18?0xfffc79ac:id==19?0xffa488ff:0xffed4761;
                for(int k=-1;k<=1;k++){
                    int x=60+k*23,y=23+Math.abs(k)*14;
                    bar(60,70,x,y,3,jade);
                    leaf(60,70,k*58,33,12,k==0?jade:mint);
                    if(id==6||id==18){
                        if(id==6)leaf(x,y+16,k*22,33,13,0xff86bc94);
                        leaf(x,y+15,k*22,29,10,color);bar(x,y+8,x,y-2,3,0xffffc044);
                    }else{
                        bloom(x,y,color,id==17?8:5,id==20?9:7);
                        if(id==20)bloom(x,y,peach,4,4);
                    }
                }break;
            case 3:
                leaf(60,51,-54,42,16,mint);leaf(60,51,48,45,17,lemon);
                bar(60,15,60,28,4,peach);bar(54,21,66,21,4,peach);break;
            default:
                int count=id==15?5:3;
                for(int i=0;i<count;i++)for(int s=-1;s<=1;s+=2){
                    int y=66-i*(count==5?9:14);
                    int col=id==14?0xff82b5a2:id==12?0xff36bc95:id==22?0xff679d66:mint;
                    if(id==22)oval(60+s*(25-i*4),y-13,12,10,i%2==0?jade:col);
                    else leaf(60,y,s*(id==12?43:68),id==15?18:32-i*2,id==14?7:id==15?6:13,i%2==0?col:jade);
                }
                leaf(60,37,5,25,10,lemon);
        }
    }
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);
        c=canvas;
        float scale=Math.min(getWidth(),getHeight())/120f;
        c.save();c.translate(getWidth()/2f-60*scale,getHeight()/2f-60*scale);c.scale(scale,scale);
        long now=SystemClock.uptimeMillis();
        float t=live?(now%60000)/1000f:0;
        float wave=(float)Math.sin(t*2.5);
        boolean water=phase.equals("Irrigazione"), rest=phase.equals("Assorbimento");
        boolean happy=live && !stale && dryness<.12f && phase.equals("Monitoraggio");
        boolean jump=now<joy;
        dryness+=(target-dryness)*.12f;
        oval(60,110,31,4,0x29183232);
        c.save();c.translate(0,jump?-Math.abs((float)Math.sin(t*7))*7:wave);
        c.save();c.rotate(wave*3,60,70);c.translate(0,30*dryness);c.scale(1,1-.42f*dryness);
        foliage();c.restore();
        int pot=id%3==0?0xffffae80:id%3==1?0xffffcd73:0xff93dadd;
        p.setColor(pot);c.drawRoundRect(34,71,86,108,11,11,p);
        p.setColor(0x25000000);c.drawRoundRect(34,73,86,81,4,4,p);
        p.setColor(pot);c.drawRoundRect(29,66,91,78,5,5,p);
        bar(36,70,53,70,2,0x77ffffff);
        for(int s=-1;s<=1;s+=2){
            int x=60+s*13;
            if(water||jump){bar(x-4,91,x,87,3,ink);bar(x,87,x+4,91,3,ink);}
            else if(rest || live && t%4.3<.17)bar(x-3,90,x+3,90,3,ink);
            else {oval(x,89,3.8f,5-2*dryness,ink);oval(x-1,87,1,1,white);}
            oval(x+s*4,96,4,2,0xaaff7068);
        }
        if(water)oval(60,97,3,4,ink);
        else {int sign=dryness>.87f?-1:1;bar(56,96,60,96+sign*3,2,ink);bar(60,96+sign*3,64,96,2,ink);}
        c.restore();
        if(water){
            c.save();c.rotate(-24,100,24);
            p.setColor(0xff8adcef);c.drawRoundRect(89,12,111,31,4,4,p);
            bar(90,27,77,14,5,0xff8adcef);bar(74,17,80,11,4,white);
            c.restore();
            for(int i=0;i<5;i++){float q=(t*1.6f+i*.21f)%1;oval(80-q*18+i*2,30+q*33,2,3,0xff82e2ff);}
        }else if(happy){
            float y=40+wave*5;
            oval(97,y,4,4,peach);oval(103,y,4,4,peach);
            bar(96,y+1,100,y+6,5,peach);bar(104,y+1,100,y+6,5,peach);
            bar(15,24,15,34,2,lemon);bar(10,29,20,29,2,lemon);
        }else if(dryness>.87f || rest) oval(21,46+t%2*18,3,5,0xff86d8ff);
        c.restore();
        if(live && isShown())postInvalidateDelayed(45);
    }
}
