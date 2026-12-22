package com.niuqu.humanverification;

import java.util.*;
import java.util.random.RandomGenerator;

/** Variants are not new indices into the seven legacy configuration arrays. */
final class Challenge {
    static final int LIGHTS=7, WORDS=8, NUMBERS=9, COOKIE=10, COPPER=11, CAT=12, TROLL=13, MAIL=14;
    static final int COUNT=71;
    // Physical interaction determines the provider, independently of the underlying round timer.
    static int provider(int k){
        if(k<0||k>=COUNT)throw new IllegalArgumentException("Unknown challenge "+k);
        return switch(k){
            case 0,1,2,3,7,13,15,25,29,34,36,43,44,45,46,50,51,59,62,64 -> 0;
            case 4,16,18,20,21,24,26,35,37,38,39,40,41,52,55,56,61,63,67 -> 1;
            case 6,14,49,53,58 -> 3;
            default -> 2;
        };
    }
    static int service(int kind){
        if(kind<7)return kind;
        if(kind==TROLL||kind==MAIL)return 0;
        return switch(provider(kind)){case 0->1;case 1->4;case 2->5;default->6;};
    }
    static boolean mixed(int k){return k>=1&&k<=5||k==7||k==23;}
    static final class Draws {
        private final List<Integer> recent=new ArrayList<>();
        private static final int[][] POOLS=new int[4][];
        static {
            for(int b=0;b<4;b++){
                int brand=b;
                POOLS[b]=java.util.stream.IntStream.range(0,COUNT).filter(k->provider(k)==brand&&k!=TROLL&&k!=MAIL).toArray();
            }
        }
        int draw(int brand,int action,RandomGenerator rng){
            if(action<4)return brand==0?0:rng.nextInt(5)==0?MAIL:6;
            int special=brand==0?TROLL:brand==3?MAIL:-1;
            int[] pool=Arrays.stream(POOLS[brand]).filter(k->!recent.contains(k)).toArray();
            if(special>=0&&!recent.contains(special)&&(pool.length==0||rng.nextInt(10)==0))return remember(special);
            if(pool.length==0){
                int oldest=recent.stream().filter(k->provider(k)==brand).min(Comparator.comparingInt(recent::lastIndexOf)).orElseThrow();
                return remember(oldest);
            }
            boolean classic=rng.nextBoolean();
            int[] subset=Arrays.stream(pool).filter(k->(mixed(k)||k==0||k==6||k==8||k==9||k==15||k==20||k==21||k==22||k==27||k==28||k==43||k==44||k==45||k==46)==classic).toArray();
            if(subset.length>0)pool=subset;
            return remember(pool[rng.nextInt(pool.length)]);
        }
        private int remember(int kind){
            recent.add(kind);
            if(recent.size()>5)recent.removeFirst();
            return kind;
        }
    }
    final int kind;
    final String[] labels=new String[6];
    final List<Integer> order=new ArrayList<>(3), tiles=new ArrayList<>();
    int placed=-1, attempts;
    boolean counter;
    Challenge(int kind, RandomGenerator rng) {
        this.kind=kind;
        if(kind==WORDS){
            var bag=new ArrayList<String>();
            for(int i=0;i<6;i++)bag.add("word"+i);
            Collections.shuffle(bag,rng);
            for(int i=0;i<6;i++)labels[i]=bag.get(i);
        }else if(kind==NUMBERS){
            var small=new ArrayList<>(List.of("ender_pearl","snowball","egg","bucket"));
            var normal=new ArrayList<>(List.of("diamond","emerald","apple","iron_ingot","stick","carrot"));
            Collections.shuffle(small,rng);Collections.shuffle(normal,rng);
            boolean ascending=rng.nextBoolean();
            labels[ascending?0:1]=small.getFirst();labels[ascending?1:0]=normal.getFirst();
            labels[2]="water_bucket";labels[3]="iron_pickaxe";labels[4]="bow";labels[5]="shears";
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
