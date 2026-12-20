package com.niuqu.humanverification;
import java.util.*;

/** Stable IDs 15..31 correspond to roadmap rows 9..25. */
final class Puzzle {
    final int k, a,b,goal;
    final List<Integer> initial;
    final Set<Integer> open=new HashSet<>();
    final List<Integer> cells=new ArrayList<>(), picks=new ArrayList<>(), path=new ArrayList<>();
    final Set<Integer> matched=new HashSet<>();
    int first=-1,second=-1,position,held=-1,notes;
    long until,next,started,missedAt=-1000;
    boolean rang;
    int lane(long time){return (a+(int)(Math.max(0,time-started)/2200))%3;}
    int crossingRow(){return 2-picks.size();}
    boolean red(int i,long time){return i%3==(lane(time)+i/3)%3;}
    boolean occupied(int i){return i%3==(b+2*(i/3))%3;}
    int bell(){return path.get(2);}
    boolean hint,added;
    Puzzle(int k,Random r,long now){
        this.k=k;a=r.nextInt(6)+1;b=r.nextInt(6)+1;
        // The answer is generated per puzzle; the joke is a skin, not a fixed answer.
        goal=switch(k){case 17->3;case 26->a+b;case 29->a;case 19->8;case 31->24;case 20->1+r.nextInt(3);default->r.nextInt(9);};
        for(int i=0;i<(k==31?25:9);i++)cells.add(i);
        Collections.shuffle(cells,r);
        switch(k){
            case 15,30 -> {for(int i=0;i<9;i++)cells.set(i,cells.get(i)+1);}
            case 16,25 -> path.addAll(cells.subList(0,3));
            case 26,29 -> {cells.clear();for(int i=Math.max(1,goal-4);cells.size()<9;i++)cells.add(i);Collections.shuffle(cells,r);}
            case 22,19 -> {
                path.add(0);int n=0;
                while(n!=8){n+=n%3==2?3:n>=6?1:r.nextBoolean()?1:3;path.add(n);}
            }
            case 20,23,27 -> {cells.clear();cells.addAll(List.of(0,1,2,3));do{Collections.shuffle(cells,r);}while(cells.equals(List.of(0,1,2,3)));}
            case 21 -> {cells.set(8,cells.get(0));Collections.shuffle(cells,r);}
            case 24,28 -> {cells.clear();cells.addAll(List.of(0,1,2,0,1,2));Collections.shuffle(cells.subList(3,6),r);if(k==24)Collections.shuffle(cells,r);}
        }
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
        cells.clear();cells.addAll(initial);picks.clear();matched.clear();first=second=held=-1;position=0;notes=0;hint=added=false;
        started=now;missedAt=-1000;rang=false;
        until=k==18?now+4000:k==25?now+2300:0;
        if(k==19||k==31)picks.add(0);
    }
    void advance(long now){if(second>=0&&now>=until)first=second=-1;}
    boolean correct(){
        return switch(k){
            case 15,30 -> (k!=30||added)&&picks.size()==(k==15?4:3)&&picks.stream().allMatch(i->cells.get(i)%(k==15?2:3)==0);
            case 16,22,25 -> picks.equals(path);
            case 17 -> picks.size()==goal;
            case 18 -> picks.size()==1&&picks.getFirst()==goal;
            case 19 -> rang&&picks.getLast()==goal;
            case 31 -> picks.getLast()==goal;
            case 20 -> position==goal;
            case 21 -> picks.size()==2&&cells.get(picks.get(0)).equals(cells.get(picks.get(1)));
            case 23 -> cells.equals(List.of(0,1,2,3));
            case 24,28 -> matched.size()==6;
            case 27 -> picks.stream().map(cells::get).toList().equals(List.of(0,1,2,3));
            default -> picks.size()==1&&cells.get(picks.getFirst())==goal;
        };
    }
    void select(int i,long now){
        advance(now);
        if(i<0||i>=cells.size()||now<until)return;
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
            case 15,21,30 -> {if(k==30&&cells.get(i)%3==0)added=true;if(!picks.remove((Integer)i))picks.add(i);}
            case 16,22,25,27 -> {if(!picks.contains(i))picks.add(i);}
            default -> {picks.clear();picks.add(i);}
        }
    }
}
