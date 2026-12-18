package com.niuqu.humanverification;
import java.io.*;
import java.util.*;
import java.nio.charset.StandardCharsets;

final class SceneDeck {
    record Scene(String file,String site,int[] tags){ boolean has(int value){for(int t:tags)if(t==value)return true;return false;} }
    static final List<Scene> catalog=read();
    static List<Scene> read(){
        var list=new ArrayList<Scene>();
        try(var in=new BufferedReader(new InputStreamReader(Objects.requireNonNull(SceneDeck.class.getResourceAsStream("/assets/humanverification/photos/scenes.tsv")),StandardCharsets.UTF_8))){
            in.readLine();
            for(String line;(line=in.readLine())!=null;){
                String[] row=line.split("\t");
                if(row.length!=5||!row[0].matches("wild[0-9]+_[0-9]+[.]png"))throw new IOException(line);
                int[] tags=Arrays.stream(row[2].split(",")).mapToInt(Integer::parseInt).toArray();
                list.add(new Scene(row[0],row[1],tags));
            }
        }catch(IOException ex){throw new UncheckedIOException(ex);}
        return List.copyOf(list);
    }
    private final long[] seen=new long[10+catalog.size()];
    private long turn;
    private int previous=-1;
    // Only use unambiguous targets with enough replacements. Village scenes
    // containing cattle and desert villages are excluded from village negatives.
    private static final int[] targets={3,11,15};
    // A replacement needs a third site even when two matches are visible.
    private static final Map<Integer,Set<String>> sites=new HashMap<>();
    static {for(Scene s:catalog)for(int tag:s.tags())sites.computeIfAbsent(tag,k->new HashSet<>()).add(s.site());}
    private static final int[] staticTargets={3,11,13,14,15,16,17,19};
    int maxMatches(int target){return Math.min(2,sites.get(target).size());}
    int nextTarget(Random rng){return nextTarget(rng,true,4);}
    int nextTarget(Random rng,boolean dynamic){
        return nextTarget(rng,dynamic,4);
    }
    // Two visible positives may block the two largest groups throughout a round.
    private int capacity(int target){
        Map<String,Integer> sizes=new HashMap<>();
        for(Scene s:catalog)if(s.has(target))sizes.merge(s.site(),1,Integer::sum);
        return sizes.values().stream().sorted(Comparator.reverseOrder()).skip(2).mapToInt(Integer::intValue).sum();
    }
    int nextTarget(Random rng,boolean dynamic,int replacements){
        int best=-1,ties=0,score=-1;
        for(int t:dynamic?targets:staticTargets){
            int rank=(dynamic?Math.min(capacity(t),replacements):0)*2+(t==previous?0:1);
            if(rank>score){best=t;score=rank;ties=1;}
            else if(rank==score&&rng.nextInt(++ties)==0)best=t;
        }
        return previous=best;
    }
    static Scene scene(int id){return catalog.get(id-10);}
    static boolean matches(int id,int target){return scene(id).has(target);}
    int single(Random rng){return draw(rng,-1,false,new int[0]);}
    int draw(Random rng,int target,boolean match,int[] visible){return draw(rng,target,match,visible,Set.of());}
    int draw(Random rng,int target,boolean match,int[] visible,Set<Integer> history){
        int best=-1,ties=0;
        outer: for(int id=10;id<seen.length;id++){

            if(history.contains(id)||(scene(id).has(target))!=match)continue;
            if(!match&&target==11&&(scene(id).has(3)||scene(id).has(14)||scene(id).has(18)))continue;
            if(!match&&target==3&&scene(id).has(11))continue;
            if(!match&&target==14&&(scene(id).has(3)||scene(id).has(11)||scene(id).has(21)))continue;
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
