package com.niuqu.humanverification;

import java.util.*;

/** A generated situation is immutable across resets. Selections are visible slot indices. */
final class SurvivalRound {
    final int kind, variant, offset;
    final List<Integer> slots=new ArrayList<>();
    final List<Integer> solution=new ArrayList<>();
    static final int[] PORTAL_DELTAS={-5,-2,0,1,3,8};
    static final int[] LIGHT={0,1,2,3,0,0,1,0,0};
    SurvivalRound(int k,Random r){
        kind=k;
        variant=r.nextInt(switch(k){case 50,64->9;case 52,53,55,58,61,65->3;case 56->12;case 60->5;default->4;});
        offset=r.nextInt(6);
        int n=switch(k){case 50,51,54,64->9;case 52,55,58,61->3;case 56,59,62,65->6;case 60->5;default->4;};
        for(int i=0;i<n;i++)slots.add(i);
        if(k!=54&&k!=64&&k!=65)Collections.shuffle(slots,r);
        switch(k){
            case 50 -> choose(variant);
            case 51 -> {for(int v:slots)if(light(v)==0)choose(v);}
            case 52 -> choose(variant);
            case 53 -> choose(variant);
            case 54 -> {for(int pos:new int[]{6,3,4,1,2})choose(rotate(pos));}
            case 55 -> choose(variant);
            case 56 -> {for(int v:slots)if(linked(v))choose(v);}
            case 57 -> {for(int v:new int[]{0,1,2})choose(v);}
            case 58 -> choose(variant);
            case 59 -> {for(int v:slots)if(v==0||v==2||v==4)choose(v);}
            case 60 -> choose(variant);
            case 61 -> choose(variant);
            case 62 -> {for(int v:slots)if(hostile(v))choose(v);}
            case 63 -> choose(variant%2);
            case 64 -> {for(int pos:slots)if(flooded(pos))choose(pos);}
            case 65 -> {for(int v:slots)if(mends(v))choose(v);}
            default -> throw new IllegalArgumentException("Unknown scenario "+k);
        }
    }
    private void choose(int v){solution.add(slots.indexOf(v));}
    int light(int v){return LIGHT[(v+variant)%9];}
    int rotate(int pos){
        for(int i=0;i<variant;i++)pos=pos%3*3+2-pos/3;
        return pos;
    }
    int origin(){return (variant+4)*8*(offset%2==0?1:-1);}
    int portal(int v){return origin()/8+PORTAL_DELTAS[v];}
    int rival(){return origin()+(offset<3?24:-24);}
    boolean linked(int v){
        int back=portal(v)*8;
        return Math.abs(portal(v)-origin()/8)<4 && Math.abs(back-origin())<Math.abs(back-rival());
    }
    boolean hostile(int v){return v==0||v==1||v==2||v==3&&variant%2==1;}
    int wall(){return (variant+1+offset)%9;}
    int waterDistance(int pos){
        if(pos==wall())return -1;
        int d=Math.abs(pos/3-variant/3)+Math.abs(pos%3-variant%3);
        if((pos/3==variant/3||pos%3==variant%3)&&wall()*2==pos+variant)d+=2;
        return d;
    }
    boolean flooded(int pos){int d=waterDistance(pos);return d>0&&d<=2;}
    boolean mends(int v){return v==variant||v==3;}
    boolean ordered(){return kind==54||kind==57;}
    boolean multiple(){return switch(kind){case 51,56,59,62,64,65->true;default->ordered();};}
    void select(List<Integer> picks,int i){
        if(i<0||i>=slots.size())return;
        if(picks.remove(Integer.valueOf(i)))return;
        if(!multiple())picks.clear();
        picks.add(i);
    }
    boolean correct(List<Integer> picks){
        return ordered()?picks.equals(solution):picks.size()==solution.size()&&picks.containsAll(solution);
    }
}
