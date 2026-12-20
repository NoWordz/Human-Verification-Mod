package com.niuqu.humanverification;
import java.util.*;
import java.util.random.RandomGenerator;

final class Policy {
    int[] chance={100,100,100,100,2,2,10,5,10,30};
    int[][] weights={{100,0,0,0,0,0,0},{80,0,0,0,0,0,20},{20,0,0,0,0,0,80},{0,20,60,20,0,0,0},{0,50,20,15,10,5,0},{0,15,10,10,15,50,0},{0,15,10,10,50,15,0},{0,20,10,50,10,10,0},{0,15,10,10,50,15,0},{60,10,0,0,10,0,20}};
    int[] enabled={1,1,1,1,1,1,1}, extra={50,30,20}, settings={30,0,30,70,10,120,100,2,28,1};
    int[] low={1,2,1,1,1,1}, high={3,4,2,3,1,3};
    // Keep the legacy ten settings intact when loading older configs and presets.
    int realPercent=50;
    boolean systemFont, performanceGuard=true;
    transient long cooldown, protection;
    transient int pending;
    transient long[] last=new long[10], gap=new long[10];
    transient int[] streak=new int[10];
    int pick(int[] w,int offset,RandomGenerator rng){
        int total=0;
        for(int i=0;i<w.length;i++)total+=w[i]*enabled[i+offset];
        if(total==0)return -1;
        int draw=rng.nextInt(total);
        for(int i=0;i<w.length;i++)if((draw-=w[i]*enabled[i+offset])<0)return i+offset;
        throw new AssertionError();
    }
    int request(int a,long now,RandomGenerator rng){
        if(a>=4 && (now<cooldown||now<protection))return -1;
        long dt=now-last[a];
        streak[a]=dt>0&&dt<1200&&Math.abs(dt-gap[a])<150?Math.min(12,streak[a]+1):0;
        gap[a]=dt;last[a]=now;
        double boost=streak[a]>=9?3:streak[a]>=6?2:streak[a]>=3?1.5:1;
        if(chance[a]==0||((pending&(1<<a))==0&&rng.nextDouble(100)>=chance[a]*boost))return -1;
        return pick(weights[a],0,rng);
    }
    void success(long now){pending=0;cooldown=now+settings[1]*60000L;Arrays.fill(streak,0);Arrays.fill(last,0);}
    int rounds(int kind,RandomGenerator rng){return rng.nextInt(low[kind],high[kind]+1);}
    static final int[] limit={100,1440,3600,100,100,3600,200,10,100,2};
    static void check(int[] v,int n,int max){
        if(v==null||v.length!=n||Arrays.stream(v).anyMatch(x->x<0||x>max))throw new IllegalArgumentException("Invalid policy array");
    }
    void validate(){
        if(realPercent<0||realPercent>100)throw new IllegalArgumentException("realPercent must be in [0, 100]");
        check(chance,10,100);check(enabled,7,1);check(extra,3,100);
        if(weights.length!=10)throw new IllegalArgumentException("Actions");
        for(var row:weights)check(row,7,100);
        check(settings,10,3600);check(low,6,100);check(high,6,100);
        for(int i=0;i<10;i++)if(settings[i]>limit[i]||settings[6]<50)throw new IllegalArgumentException("Settings");
        for(int i=0;i<6;i++)if(low[i]>high[i]||(i!=1&&low[i]<1))throw new IllegalArgumentException("Rounds");
    }
    void apply(Policy other){
        other.validate();
        realPercent=other.realPercent;
        systemFont=other.systemFont;performanceGuard=other.performanceGuard;
        if(other.settings[1]==0)cooldown=0;
        if(other.settings[2]==0)protection=0;
        chance=other.chance;enabled=other.enabled;extra=other.extra;weights=other.weights;
        settings=other.settings;low=other.low;high=other.high;
    }
}
