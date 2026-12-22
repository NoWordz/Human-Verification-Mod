package com.niuqu.humanverification;
import java.util.*;

/** Stable IDs 15..31 correspond to roadmap rows 9..25. */
final class Puzzle {
    enum Theme { CLASSIC, CAVE, COPPER, WATERLOGGED, VERTICAL }
    record Rock(boolean diamond,boolean deep,int turns){
        String base(){return deep?(diamond?"deepslate_diamond_ore":"deepslate"):(diamond?"diamond_ore":"stone");}
    }
    final Theme theme;
    final PuzzleExpansion expansion;
    final SurvivalRound survival;
    final Workshop workshop;
    final MemeRound gesture;
    static final String[] CUT={"exposed_cut_copper","weathered_cut_copper","oxidized_cut_copper"};
    static final String[] SHAPE={"","_slab","_stairs"};
    // Six waterlogged stair/slab combinations, plus three dry lookalikes including the target.
    int copperPiece(int v){
        if(theme!=Theme.WATERLOGGED)return v;
        int wet=v<6?v:(goal+v-6)%6;
        return wet/2*3+1+wet%2;
    }
    String copperKey(){int piece=copperPiece(goal);return "block.minecraft.waxed_"+CUT[piece/3]+SHAPE[piece%3];}
    final List<Rock> rocks;
    static final List<String> WALL=List.of("oak_planks","bricks","cobblestone","bookshelf","furnace_front","oak_log",
        "stone_bricks","crafting_table_front","mossy_cobblestone","hay_block_side","obsidian","diamond_block",
        "melon_side","netherrack","tnt_side","note_block","birch_log","jack_o_lantern","sponge","lapis_block");
    final List<Integer> wall;
    private static List<Rock> cave(Random r){
        int ores=2+r.nextInt(4);
        var wall=new ArrayList<Rock>();
        for(int i=0;i<9;i++)wall.add(new Rock(i<ores,r.nextBoolean(),r.nextInt(4)));
        return List.copyOf(wall);
    }
    static final List<String> MATERIALS=List.of("coal","charcoal","stick","blaze_rod","iron_ingot","brick","bone","flint","redstone");
    static final Set<String> FUEL=Set.of("coal","charcoal","stick","blaze_rod");
    boolean target(int i){
        int v=cells.get(i);
        return theme==Theme.CAVE?rocks.get(v).diamond():FUEL.contains(MATERIALS.get(v));
    }
    final int k, a,b,goal;
    final List<Integer> initial;
    final Set<Integer> open=new HashSet<>();
    final List<Integer> cells=new ArrayList<>(), picks=new ArrayList<>(), path=new ArrayList<>();
    final Set<Integer> matched=new HashSet<>();
    int first=-1,second=-1,position,held=-1;
    long until,started,missedAt=-1000;
    boolean rang;
    int lane(long time){return (a+(int)(Math.max(0,time-started)/2200))%3;}
    int crossingRow(){return 2-picks.size();}
    boolean red(int i,long time){return i%3==(lane(time)+i/3)%3;}
    boolean occupied(int i){return i%3==(b+2*(i/3))%3;}
    int bell(){return path.get(2);}
    boolean hint;
    Puzzle(int k,Random r,long now){
        this(k,r,now,null);
    }
    Puzzle(int k,Random r,long now,Practice practice){
        this.k=k;a=r.nextInt(6)+1;b=r.nextInt(6)+1;
        workshop=k>=66?new Workshop(k,r):null;
        survival=k>=50&&k<66?new SurvivalRound(k,r):null;
        expansion=k>=38&&k<=49?new PuzzleExpansion(k,r):null;
        gesture=k==32||k==33?new MemeRound(r):null;
        theme=practice!=null?practice.theme():switch(k){
            case 15 -> r.nextBoolean()?Theme.CAVE:Theme.CLASSIC;
            case 27 -> r.nextBoolean()?Theme.COPPER:Theme.CLASSIC;
            case 35 -> switch(r.nextInt(3)){case 1->Theme.WATERLOGGED;case 2->Theme.VERTICAL;default->Theme.CLASSIC;};
            default -> Theme.CLASSIC;
        };
        rocks=theme==Theme.CAVE?cave(r):List.of();
        // The answer is generated per puzzle; the joke is a skin, not a fixed answer.
        goal=switch(k){case 34->1;case 17->3;case 26->Math.ceilDiv(a*8+b,8);case 35->r.nextInt(theme==Theme.WATERLOGGED?6:9);case 19->8;case 31->24;case 20->1+r.nextInt(3);default->r.nextInt(9);};
        if(workshop!=null)cells.addAll(workshop.start);
        else if(survival!=null)cells.addAll(survival.slots);
        else if(expansion!=null)cells.addAll(expansion.slots);
        else {
            for(int i=0;i<(k==31?25:9);i++)cells.add(i);
            Collections.shuffle(cells,r);
        }
        switch(k){
            case 16,25,30 -> {path.addAll(cells.subList(0,3));Collections.shuffle(cells,r);}
            case 26 -> {for(int i=0;i<9;i++)cells.set(i,cells.get(i)+1);}
            case 22,19 -> {
                path.add(0);int n=0;
                while(n!=8){n+=n%3==2?3:n>=6?1:r.nextBoolean()?1:3;path.add(n);}
            }
            case 20,23,27 -> {cells.clear();cells.addAll(List.of(0,1,2,3));do{Collections.shuffle(cells,r);}while(cells.equals(List.of(0,1,2,3)));}
            case 21 -> {for(int i=0;i<9;i++)cells.set(i,i/2);Collections.shuffle(cells,r);}
            case 24,28 -> {cells.clear();cells.addAll(List.of(0,1,2,0,1,2));Collections.shuffle(cells.subList(3,6),r);if(k==24)Collections.shuffle(cells,r);}
        }
        if(k==25){
            var materials=new ArrayList<Integer>();
            for(int i=0;i<WALL.size();i++)materials.add(i);
            Collections.shuffle(materials,r);
            wall=List.copyOf(materials.subList(0,9));
            // Only the three lost blocks appear in both the wall and the answer tray.
            for(int i=0,d=9;i<9;i++)cells.set(i,path.contains(i)?wall.get(i):materials.get(d++));
            Collections.shuffle(cells,r);
        }else wall=List.of();
        initial=List.copyOf(cells);
        open.addAll(path);
        if(k==31)maze(r);
        reset(now);
    }
    // Enumerate monotone routes once. A spur is an isolated leaf off an interior junction.
    record Layout(List<Integer> route,int leaf){}
    static final List<Layout> MAZES=layouts();
    private static List<Layout> layouts(){
        List<Layout> all=new ArrayList<>();
        for(int mask=0;mask<256;mask++){
            if(Integer.bitCount(mask)!=4)continue;
            List<Integer> route=new ArrayList<>(List.of(0));
            for(int i=0;i<8;i++)route.add(route.getLast()+((mask&(1<<i))==0?1:5));
            for(int cell=1;cell<24;cell++)if(!route.contains(cell)){
                int count=0,parent=-1;
                for(int n:route)if(adjacent(n,cell,5)){count++;parent=n;}
                if(count==1&&parent!=0&&parent!=24)all.add(new Layout(List.copyOf(route),cell));
            }
        }
        return List.copyOf(all);
    }
    private static boolean adjacent(int i,int n,int w){return Math.abs(i%w-n%w)+Math.abs(i/w-n/w)==1;}
    private void maze(Random r){
        Layout layout=MAZES.get(r.nextInt(MAZES.size()));
        path.addAll(layout.route());open.addAll(path);open.add(layout.leaf());
    }
    void reset(long now){
        cells.clear();cells.addAll(initial);picks.clear();matched.clear();first=second=held=-1;position=0;hint=false;
        started=now;missedAt=-1000;rang=false;
        if(gesture!=null)gesture.reset();
        until=k==18?now+4000:k==25?now+3500:0;
        if(k==49)until=now+4*PuzzleExpansion.SAVE_STEP;
        if(k==19||k==31)picks.add(0);
    }
    long idleSince(long last){
        if(k==33&&gesture.fallingAt>=0&&!gesture.done)
            return Math.max(last,gesture.fallingAt+gesture.duration);
        return Math.max(last,until);
    }
    void advance(long now){if(gesture!=null)gesture.advance(now);if(second>=0&&now>=until)first=second=-1;}
    int stack(int i){
        int type=cells.get(i);
        return cells.indexOf(type)==i?20+a+type:(type==b%4?44-a-type:45+type);
    }
    boolean mergeable(int i,int j){return i!=j&&cells.get(i).equals(cells.get(j))&&stack(i)+stack(j)<=64;}
    boolean correct(){
        if(workshop!=null)return workshop.correct(cells,picks);
        if(survival!=null)return survival.correct(picks);
        if(expansion!=null)return expansion.correct(picks);
        return switch(k){
            case 15 -> {
                for(int i=0;i<cells.size();i++)if(picks.contains(i)!=target(i))yield false;
                yield true;
            }
            case 25 -> picks.size()==path.size()&&picks.stream().allMatch(i->path.contains(wall.indexOf(cells.get(i))));
            case 16,22,30 -> picks.equals(path);
            case 17 -> picks.size()==goal;
            case 18 -> picks.size()==1&&picks.getFirst()==goal;
            case 19 -> rang&&picks.getLast()==goal;
            case 31 -> picks.getLast()==goal;
            case 32,33 -> gesture.done;
            case 20 -> position==goal;
            case 21 -> picks.size()==2&&mergeable(picks.getFirst(),picks.getLast());
            case 23 -> cells.equals(List.of(0,1,2,3));
            case 24,28 -> matched.size()==6;
            case 27 -> picks.stream().map(cells::get).toList().equals(List.of(0,1,2,3));
            default -> picks.size()==1&&cells.get(picks.getFirst())==goal;
        };
    }
    void select(int i,long now){
        advance(now);
        if(i<0||i>=cells.size()||now<until)return;
        if(workshop!=null){workshop.click(cells,picks,i);return;}
        if(survival!=null){survival.select(picks,i);return;}
        if(expansion!=null){expansion.select(picks,i);return;}
        switch(k){
            case 17 -> {
                if(i/3!=crossingRow())return;
                if(red(i,now)||occupied(i)){missedAt=now;if(!picks.isEmpty())picks.removeLast();}
                else{picks.add(i);missedAt=-1000;}
            }
            case 19,31 -> {
                int n=picks.getLast();
                if(adjacent(i,n,k==31?5:3)&&open.contains(i)&&(k!=19||i!=goal||rang)){
                    picks.clear();picks.add(i);
                    if(k==19&&i==bell())rang=true;
                }
            }
            case 20 -> {if(i<2)position=Math.floorMod(position+(i==0?-1:1),4);}
            case 23 -> {if(first<0)first=i;else{Collections.swap(cells,first,i);first=-1;}}
            case 24,28 -> {
                if(i==first||matched.contains(i))return;
                if(first<0||k==28&&first/3==i/3)first=i;
                else if(cells.get(first).equals(cells.get(i))){matched.add(first);matched.add(i);first=-1;}
                else{second=i;until=now+550;}
            }
            case 15,21,25 -> {if(!picks.remove((Integer)i))picks.add(i);}
            case 30 -> {
                if(picks.size()==path.size())return;
                if(path.get(picks.size())==i){picks.add(i);missedAt=-1000;}
                else missedAt=now;
            }
            case 22 -> {if(open.contains(i)&&(picks.isEmpty()?i==0:adjacent(i,picks.getLast(),3))&&!picks.contains(i))picks.add(i);}
            case 16,27 -> {if(!picks.contains(i))picks.add(i);}
            default -> {picks.clear();picks.add(i);}
        }
    }
}
