package com.niuqu.humanverification;

import java.util.*;

/** Slots hold shuffled material IDs. Picks and answers refer to visible slot indices. */
final class PuzzleExpansion {
    static final String[] TOOLS={"pickaxe","axe","shovel","hoe","sword"};
    static final String[] RECIPES={"###.|..|.","##.#|..|.",".#..|..|.","##..|..|.",".#..#..|."};
    static final String[] METALS={"iron","golden","diamond"};
    static final String[] INGREDIENTS={"iron_ingot","gold_ingot","diamond","stick","emerald","coal"};
    static final String[] STATIONS={"composter_side","lectern_front","fletching_table_front","smoker_front","cartography_table_side1"};
    static final String[] SURFACES={"water","slime_block","cobweb","hay_block_side","stone","oak_planks","dirt","sand","bricks"};
    static final String[] WOODS={"oak","birch","spruce","jungle"};
    static final int SAVE_STEP=650;
    final int kind,variant,material,missing;
    final List<Integer> slots=new ArrayList<>(),answer=new ArrayList<>();
    final int[] trace={10,35,60,85,100};

    PuzzleExpansion(int k,Random r){
        kind=k;
        variant=switch(k){
            case 39,47 -> r.nextInt(TOOLS.length);
            case 41 -> r.nextBoolean()?0:2;
            case 45 -> r.nextInt(3);
            case 49 -> r.nextBoolean()?0:1+r.nextInt(3);
            default -> r.nextInt(4);
        };
        material=k==47?r.nextInt(WOODS.length):r.nextInt(METALS.length);
        if(k==39){
            int cell;
            do{cell=r.nextInt(9);}while(ingredient(cell)<0);
            missing=cell;
        }else missing=-1;
        switch(k){
            case 38,40 -> {
                slots.add(0);
                while(slots.size()<4)slots.add(1+r.nextInt(3));
                Collections.shuffle(slots,r);
                answer.add(slots.indexOf(0));
            }
            case 39 -> {deal(r,6,6);answer.add(slots.indexOf(ingredient(missing)));}
            case 41 -> {slots.addAll(List.of(0,1,2));answer.add(2-variant);}
            case 42 -> {
                deal(r,STATIONS.length,3);
                var stations=new ArrayList<>(slots);
                Collections.shuffle(stations,r);
                slots.addAll(stations);
                for(int i=0;i<3;i++)answer.add(slots.indexOf(stations.get(i))*6+3+i);
            }
            case 43,44,45,46 -> {
                deal(r,9,9);
                for(int i=0;i<9;i++)if(target(slots.get(i)))answer.add(i);
            }
            case 47 -> {
                deal(r,4,4);
                if(slots.equals(List.of(0,1,2,3)))Collections.swap(slots,0,1);
                for(int i=0;i<4;i++)answer.add(slots.indexOf(i));
            }
            case 48 -> {
                slots.add(-1); // supply, then ten mandatory edges, excluding optional corners
                for(int i=0;i<20;i++)if(edge(i))slots.add(i);
                Collections.shuffle(slots.subList(1,slots.size()),r);
                answer.addAll(List.of(1,2));
            }
            case 49 -> {
                for(int i=0;i<4;i++)trace[i]+=r.nextInt(10);
                if(variant!=0)trace[variant]=trace[variant-1]-5-r.nextInt(5);
                slots.addAll(List.of(0,1));
                answer.add(variant==0?0:1);
            }
            default -> throw new IllegalArgumentException("Puzzle "+k);
        }
    }
    static boolean edge(int i){return (i%4==0||i%4==3)!=(i<4||i>=16);}
    int ingredient(int i){return switch(RECIPES[variant].charAt(i)){
        case '#' -> material; case '|' -> 3; default -> -1;
    };}
    private void deal(Random r,int pool,int count){
        for(int i=0;i<pool;i++)slots.add(i);
        Collections.shuffle(slots,r);
        slots.subList(count,pool).clear();
    }
    boolean target(int v){
        return switch(kind){
            case 43,44,46 -> v<3;
            case 45 -> v<5 && (v<2?0:v==2?1:2)>=variant;
            default -> false;
        };
    }
    boolean draggable(){return kind==42||kind==48;}
    boolean source(int i){return i>=0&&(kind==42?i<3:kind==48&&i==0);}
    void drop(List<Integer> picks,int from,int to){
        if(!source(from)||to<0||to>=slots.size())return;
        if(kind==48){if(answer.contains(to)&&!picks.contains(to))picks.add(to);return;}
        if(to<3)return;
        // Reassigning releases both ends of any conflicting pair.
        picks.removeIf(pair->pair/6==from||pair%6==to);
        picks.add(from*6+to);
    }
    void select(List<Integer> picks,int i){
        if(draggable()||kind==41&&i==variant)return;
        if(kind>=43&&kind<=47){
            if(!picks.remove(Integer.valueOf(i)))picks.add(i);
        }else {picks.clear();picks.add(i);}
    }
    boolean correct(List<Integer> picks){
        return picks.size()==answer.size()&&(kind==47?picks.equals(answer):picks.containsAll(answer));
    }
}
