package com.niuqu.humanverification;

import java.util.*;
import java.util.random.RandomGenerator;

/** Variants are not new indices into the seven legacy configuration arrays. */
final class Challenge {
    static final int LIGHTS=7, WORDS=8, NUMBERS=9, COOKIE=10, COPPER=11, CAT=12, TROLL=13, MAIL=14;
    static final int COUNT=38;
    static final int[][] NEW={{},{15,16,17,18,21,24,25,27,29,30,34,36,37},{},{},{19,20,26,35},{22,23,28,31,32,33},{}};
    static int service(int kind) {
        for(int i=1;i<=5;i++)for(int k:NEW[i])if(k==kind)return i;
        return switch(kind) {
            case LIGHTS, WORDS, NUMBERS -> 1;
            case COOKIE, COPPER, CAT -> 5;
            case TROLL, MAIL -> 0;
            default -> kind;
        };
    }
    /** Only official draws consume the shared cadence. Each service owns its unused IDs. */
    static final class Draws {
        private int eligible;
        private int[] used=new int[NEW.length];
        void validate(){
            if(eligible<0||eligible>=5||used==null||used.length!=NEW.length)throw new IllegalArgumentException("Draw state");
            for(int i=0;i<used.length;i++)if(used[i]<0||used[i]>=(1<<NEW[i].length))throw new IllegalArgumentException("Draw pool "+i);
        }
        int draw(int service,RandomGenerator rng){
            if(service==0)return switch(rng.nextInt(20)){case 0->TROLL;case 1->MAIL;default->0;};
            int[] pool=NEW[service];
            if(pool.length==0)return service;
            if(++eligible<5){
                // 4/5 * 1/8 = 10% for each existing variant.
                if(service==4)return service;
                int slot=rng.nextInt(8);
                return slot<3?(service==1?LIGHTS:COOKIE)+slot:service;
            }
            eligible=0;
            int available=((1<<pool.length)-1)&~used[service];
            if(available==0){used[service]=0;available=(1<<pool.length)-1;}
            for(int skip=rng.nextInt(Integer.bitCount(available));skip>0;skip--)available&=available-1;
            int index=Integer.numberOfTrailingZeros(available);
            used[service]|=1<<index;
            return pool[index];
        }
    }
    final int kind;
    final String[] labels=new String[6];
    final List<Integer> order=new ArrayList<>(3), tiles=new ArrayList<>();
    int placed=-1, attempts;
    boolean counter;
    Challenge(int kind, RandomGenerator rng) {
        this.kind=kind;
        if(kind==NUMBERS||kind==WORDS){
            var bag=new ArrayList<String>();
            for(int i=0;i<(kind==WORDS?6:10);i++)bag.add((kind==WORDS?"word":"")+i);
            Collections.shuffle(bag,rng);
            for(int i=0;i<6;i++)labels[i]=bag.get(i);
            if(kind==NUMBERS){labels[2]=labels[0]+labels[1];labels[3]=labels[1]+labels[0];}
        }
        int size=switch(kind){case WORDS,NUMBERS -> 6; case COPPER -> 3; default -> 0;};
        for(int i=0;i<size;i++)tiles.add(i);
        Collections.shuffle(tiles,rng);
    }
    boolean sequence(){return kind==WORDS || kind==NUMBERS;}
    int length(){return kind==WORDS?3:2;}
    void select(int id){if(order.size()<length()&&!order.contains(id))order.add(id);}
    void undo(){if(!order.isEmpty())order.removeLast();}
    void clear(){order.clear();placed=-1;}
    boolean correct(){
        return switch(kind){
            case WORDS -> order.equals(List.of(0,1,2));
            case NUMBERS -> order.equals(List.of(0,1));
            case COPPER -> placed==2;
            case COOKIE,CAT -> placed==0;
            case TROLL -> counter;
            default -> throw new IllegalStateException("Not a variant: "+kind);
        };
    }
}
