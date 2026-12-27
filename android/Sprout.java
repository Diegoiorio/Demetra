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
    private void foliage(){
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
