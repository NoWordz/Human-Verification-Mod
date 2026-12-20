package com.niuqu.humanverification;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;

final class SceneDeck {
    record Scene(String file,String site,int[] tags){ boolean has(int value){for(int t:tags)if(t==value)return true;return false;} }
    record Split(int id,int target,int mask,int optional) {}
    private static final String ROOT="/assets/humanverification/photos/";
    // Pets and birds are scenery, never classification prompts.
    private static final int[] REAL={40,41,42,43,44,45,46,47,48};
    private static final int[] MC={3,11,12,13,14,15,16,17,19,24,25,26,27,28,29};
    private static final int[] DYNAMIC={3,11,12,15,24,25,26,27,28,29};
    static final List<Scene> catalog=read(false);
    static final List<Scene> field=read(true);
    private static final int FIRST_REAL=10+catalog.size();
    private static final int END=FIRST_REAL+field.size();
    private static final Map<Integer,Set<String>> sites=new HashMap<>();
    private static final Map<Integer,Integer> capacity=new HashMap<>();
    private static final List<Split> splits;
    static {
        var ids=new HashMap<String,Integer>();
        for(int id=10;id<END;id++){
            Scene s=scene(id);
            if(ids.put(s.file(),id)!=null)throw new IllegalStateException(s.file());
            for(int tag:s.tags())sites.computeIfAbsent(tag,k->new HashSet<>()).add(s.site());
        }
        for(int tag:sites.keySet()){
            Map<String,Integer> sizes=new HashMap<>();
            for(int id=10;id<END;id++)if(matches(id,tag))sizes.merge(scene(id).site(),1,Integer::sum);
            // Two visible positives can block the two largest sites.
            capacity.put(tag,sizes.values().stream().sorted(Comparator.reverseOrder()).skip(2).mapToInt(Integer::intValue).sum());
        }
        var puzzles=new ArrayList<Split>();
        for(String[] row:rows("splits.tsv",4)){
            int id=Objects.requireNonNull(ids.get(row[0]),row[0]);
            int tag=Integer.parseInt(row[1]), mask=Integer.parseInt(row[2],16);
            if(!matches(id,tag)||mask<=0||mask>=65535)throw new IllegalArgumentException(Arrays.toString(row));
            int optional=Integer.parseInt(row[3],16);
            if(optional<0||optional>65535||(optional&mask)!=0)throw new IllegalArgumentException(Arrays.toString(row));
            puzzles.add(new Split(id,tag,mask,optional));
        }
        splits=List.copyOf(puzzles);
    }
    private static List<String[]> rows(String name,int width){
        try(var in=new BufferedReader(new InputStreamReader(Objects.requireNonNull(SceneDeck.class.getResourceAsStream(ROOT+name),name),StandardCharsets.UTF_8))){
            in.readLine();
            var rows=new ArrayList<String[]>();
            for(String line;(line=in.readLine())!=null;){
                String[] row=line.split("\t");
                if(row.length!=width)throw new IOException(name+": "+line);
                rows.add(row);
            }
            return rows;
        }catch(IOException ex){throw new UncheckedIOException(ex);}
    }
    private static List<Scene> read(boolean real){
        var list=new ArrayList<Scene>();
        for(String[] row:rows(real?"field.tsv":"scenes.tsv",real?7:5)){
            if(real? !(row[0].equals("field/"+row[1]+".jpg")&&row[1].matches("pd[0-9]+")&&row[2].matches("4[0-9]")&&row[5].equals("PD")
                    ||row[0].matches("field/[0-9]+[.]jpg")&&row[1].matches("[0-9]+")&&row[2].matches("30|36")&&row[5].equals("CC0"))
                    : !row[0].matches("wild[0-9]+_[0-9]+[.]jpg")||!row[2].matches("(3|1[1-9]|2[0-9])(,(3|1[1-9]|2[0-9]))*"))
                throw new IllegalArgumentException(Arrays.toString(row));
            list.add(new Scene(row[0],row[1],Arrays.stream(row[2].split(",")).mapToInt(Integer::parseInt).toArray()));
        }
        return List.copyOf(list);
    }
    private final long[] seen=new long[END], splitSeen=new long[END], sliderSeen=new long[END];
    private long turn;
    private final int[] previous={-1,-1};
    int maxMatches(int target){return Math.min(2,sites.get(target).size());}
    int nextTarget(Random rng){return nextTarget(rng,true,4);}
    int nextTarget(Random rng,boolean dynamic){return nextTarget(rng,dynamic,4);}
    int nextTarget(Random rng,boolean dynamic,int replacements){return nextTarget(rng,dynamic,replacements,false);}
    int nextTarget(Random rng,boolean dynamic,int replacements,boolean real){
        int best=-1,ties=0,score=-1,group=real?1:0;
        for(int t:real?REAL:dynamic?DYNAMIC:MC){
            int rank=(dynamic?Math.min(capacity.get(t),replacements):0)*2+(t==previous[group]?0:1);
            if(rank>score){best=t;score=rank;ties=1;}
            else if(rank==score&&rng.nextInt(++ties)==0)best=t;
        }
        return previous[group]=best;
    }
    static Scene scene(int id){return id<FIRST_REAL?catalog.get(id-10):field.get(id-FIRST_REAL);}
    static int capture(String file){
        for(int i=0;i<catalog.size();i++)if(catalog.get(i).file().equals(file))return i+10;
        throw new IllegalArgumentException("Missing capture: "+file);
    }
    static boolean matches(int id,int target){return scene(id).has(target);}
    int single(Random rng){return single(rng,false);}
    int single(Random rng,boolean real){return single(rng,real,false);}
    int signalDistractor(Random rng){return single(rng,true,true);}
    private int single(Random rng,boolean real,boolean objectsOnly){
        int best=-1,ties=0;
        for(int id=real?FIRST_REAL:10;id<(real?END:FIRST_REAL);id++){
            if(objectsOnly&&!isObject(scene(id)))continue;
            if(best<0||sliderSeen[id]<sliderSeen[best]){best=id;ties=1;}
            else if(sliderSeen[id]==sliderSeen[best]&&rng.nextInt(++ties)==0)best=id;
        }
        sliderSeen[best]=++turn;
        return best;
    }
    private static boolean isObject(Scene s){return s.tags()[0]>=40&&s.tags()[0]<=48;}
    Split split(Random rng,boolean real){
        Split best=null;int ties=0;
        for(Split s:splits){
            if((s.id()>=FIRST_REAL)!=real)continue;
            if(best==null||splitSeen[s.id()]<splitSeen[best.id()]){best=s;ties=1;}
            else if(splitSeen[s.id()]==splitSeen[best.id()]&&rng.nextInt(++ties)==0)best=s;
        }
        if(best==null)throw new IllegalStateException("No splits for real="+real);
        splitSeen[best.id()]=++turn;
        return best;
    }
    // Exclude wooded villages, cherry groves and swamps from woodland negatives.
    private static boolean openTerrain(Scene s){
        return s.has(14)||s.has(16)||s.has(17)||s.has(19)||s.has(20)||s.has(21)||s.has(23)||s.file().equals("wild7_79.jpg");
    }
    int draw(Random rng,int target,boolean match,int[] visible){return draw(rng,target,match,visible,Set.of());}
    int draw(Random rng,int target,boolean match,int[] visible,Set<Integer> history){
        int best=-1,ties=0;
        boolean real=target>=30;
        outer: for(int id=real?FIRST_REAL:10;id<(real?END:FIRST_REAL);id++){

            if(history.contains(id)||(scene(id).has(target))!=match)continue;
            if(!match&&target==12&&!openTerrain(scene(id)))continue;
            if(!match&&target==11&&(scene(id).has(3)||scene(id).has(14)||scene(id).has(18)))continue;
            if(!match&&target==3&&scene(id).has(11))continue;
            if(!match&&target==14&&(scene(id).has(3)||scene(id).has(11)||scene(id).has(21)||scene(id).has(27)))continue;
            // Avoid ambiguous desert borders, jungle foliage and distant ice formations.
            if(!match&&target==27&&(scene(id).has(14)||scene(id).has(21)))continue;
            if(!match&&target==26&&scene(id).has(12))continue;
            if(!match&&(target==24||target==29)&&(scene(id).has(24)||scene(id).has(29)||scene(id).has(18)))continue;
            if(!match&&target>=0&&sites.get(target).contains(scene(id).site()))continue;
            for(int cell:visible){
                if(cell==id)continue outer;
                if(cell>=10&&scene(cell).site().equals(scene(id).site()))continue outer;
            }
            if(best<0||seen[id]<seen[best]){best=id;ties=1;}
            else if(seen[id]==seen[best]&&rng.nextInt(++ties)==0)best=id;
        }
        if(best<0&&!history.isEmpty())return draw(rng,target,match,visible,Set.of());
        if(best<0)throw new IllegalStateException("No eligible scene for "+target);
        seen[best]=++turn;
        return best;
    }
}
