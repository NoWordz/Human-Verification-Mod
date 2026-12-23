package com.niuqu.humanverification;

import java.util.*;

/** Mutable board and move history live in Puzzle so reset restores the generated layout. */
final class Workshop {
    final int kind,variant;
    final List<Integer> start=new ArrayList<>();
    static final int[] COST={12,4,2,3}; // Thorns III, Feather Falling IV, Mending, Unbreaking III
    Workshop(int k,Random r){
        kind=k;variant=r.nextInt(4);
        switch(k){
            case 66 -> {
                start.addAll(List.of(0,1,2,3));start.remove(1+r.nextInt(3));Collections.shuffle(start,r);
            }
            case 67 -> {
                int shelves=4+r.nextInt(6);
                for(int i=0;i<23;i++)start.add(i<shelves?1:0);
                Collections.shuffle(start,r);
                int torch=side(7);
                start.add(torch<12?torch:torch-1,3);
                start.add(12,2);
            }
            case 68 -> {
                for(int i=0;i<25;i++)start.add(0);
                start.set(side(2),1);start.set(side(22),2);start.set(12,3);
                for(int i:new int[]{5,9,10,14,15,19})start.set(side(i),4);
                start.set(side(r.nextBoolean()?11:13),4);
            }
            case 69 -> {
                // Cross section: a drain one block below the water channel.
                start.addAll(List.of(0,0,0,0,5,5,5,5,1,2));
                start.set(5+variant%2,0);
            }
            case 70 -> {
                for(int i=0;i<4;i++){
                    int n=1+r.nextInt(14),limit=limit(i);
                    start.add(i*100+n);start.add(i*100+limit-n+(i==variant?1:0));
                }
                start.add(401);Collections.shuffle(start,r);
            }
            default -> throw new IllegalArgumentException("Unknown workshop "+k);
        }
    }
    int side(int i){for(int j=0;j<variant;j++)i=i%5*5+4-i/5;return i;}
    static boolean ring(int i){return i<5||i>=20||i%5==0||i%5==4;}
    static int limit(int type){return type<2?64:16;}
    static int levels(List<Integer> c){
        int shelves=0;
        for(int i=0;i<25;i++)if(ring(i)&&c.get(i)==1&&c.get((2+(i/5-2)/2)*5+2+(i%5-2)/2)==0)shelves++;
        return Math.min(30,2*shelves);
    }
    static int cost(List<Integer> c,int slot,int step){return (8<<step)-1+COST[c.get(slot)];}
    void click(List<Integer> c,List<Integer> moves,int i){
        switch(kind){
            case 66 -> {if(!moves.contains(i))moves.add(i);}
            case 67 -> {
                if(i!=12)c.set(i,c.get(i)==0?1:0);
            }
            case 68 -> {
                int from=moves.isEmpty()?c.indexOf(1):moves.getLast();
                if(c.get(i)!=4&&!moves.contains(i)&&Math.abs(i/5-from/5)+Math.abs(i%5-from%5)==1)moves.add(i);
            }
            case 69,70 -> {
                if(moves.isEmpty()){if(kind==69?i>=8:c.get(i)>0)moves.add(i);return;}
                int from=moves.removeFirst(),a=c.get(from),b=c.get(i);
                if(kind==69){
                    if(i>=8){if(i!=from)moves.add(i);return;}
                    if(i<4){for(int j=0;j<4;j++)if(c.get(j)==a)c.set(j,0);c.set(i,a);}
                }else if(i!=from&&b>0&&a/100==b/100){
                    int transfer=Math.min(a%100,limit(b/100)-b%100);
                    c.set(i,b+transfer);c.set(from,transfer==a%100?0:a-transfer);
                }
            }
        }
    }
    boolean correct(List<Integer> c,List<Integer> moves){
        return switch(kind){
            case 66 -> moves.size()==3&&cost(c,moves.getLast(),2)<40;
            case 67 -> levels(c)==30;
            case 68 -> !moves.isEmpty()&&c.get(moves.getLast())==2&&!moves.contains(12);
            case 69 -> c.get(variant%2==0?0:3)==1&&c.get(variant%2==0?3:0)==2;
            case 70 -> Collections.frequency(c,0)>=3;
            default -> false;
        };
    }
}
