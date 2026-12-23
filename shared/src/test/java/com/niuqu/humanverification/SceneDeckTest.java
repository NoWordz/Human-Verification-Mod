package com.niuqu.humanverification;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SceneDeckTest {
    final SceneDeck deck=new SceneDeck();
    final Random rng=new Random(723);

    @Test void naturalTargetsSupportBothModesAndFourReplacements(){
        for(boolean dynamic:new boolean[]{false,true}){
            var targets=new HashSet<Integer>();
            for(int n=0;n<300;n++)targets.add(deck.nextTarget(rng,dynamic,4,false));
            assertTrue(targets.containsAll(Set.of(24,25,26,27,28,29)),targets::toString);
        }
        for(int t=24;t<=29;t++){
            int[] cells=new int[9];
            var history=new HashSet<Integer>();
            for(int i=0;i<13;i++){
                boolean hit=i<2||i>=9;
                int id=deck.draw(rng,t,hit,cells,history);
                assertTrue(history.add(id));
                assertEquals(hit,SceneDeck.matches(id,t));
                var s=SceneDeck.scene(id);
                for(int cell:cells)if(cell>=10)assertNotEquals(s.site(),SceneDeck.scene(cell).site());
                if(!hit&&(t==24||t==29))assertFalse(s.has(24)||s.has(29));
                cells[i<9?i:i%2]=id;
            }
        }
    }
    @Test void alternateSourcesDuringReplacement(){
        for(int n=0;n<300;n++){
            boolean real=n%2==0;
            int count=n<200?4:100;
            int t=deck.nextTarget(rng,true,count,real);
            int[] cells=new int[9];
            var history=new HashSet<Integer>();
            for(int i=0;i<9+count+2;i++){
                boolean hit=i<2||i>=9&&i<9+count;
                deck.nextTarget(rng,false,0,!real);
                int id=deck.draw(rng,t,hit,cells,history);
                assertEquals(real,SceneDeck.scene(id).file().startsWith("field/"));
                assertEquals(hit,SceneDeck.matches(id,t));
                for(int cell:cells)if(cell>=10)assertNotEquals(SceneDeck.scene(cell).site(),SceneDeck.scene(id).site());
                if(count==4)assertTrue(history.add(id));else history.add(id);
                cells[i<9?i:i%2]=id;
            }
        }
    }
    @Test void emptyGridsHaveNineDistinctNegativeSites(){
        for(boolean real:new boolean[]{false,true}){
            Set<Integer> targets=new HashSet<>();
            for(int n=0;n<250;n++){
                int t=deck.nextTarget(rng,false,0,real);
                if(real)assertTrue(Set.of(40,41,42,43,44,45,46,47,48).contains(t));targets.add(t);
                int[] cells=new int[9];
                var sites=new HashSet<String>();
                for(int i=0;i<cells.length;i++){
                    int id=deck.draw(rng,t,false,cells);
                    assertFalse(SceneDeck.matches(id,t));
                    assertEquals(real,SceneDeck.scene(id).file().startsWith("field/"));
                    assertTrue(sites.add(SceneDeck.scene(id).site()));
                    cells[i]=id;
                }
            }
            assertTrue(targets.containsAll(real?Set.of(40,41,42,43,44,45,46,47,48):Set.of(3,11,12,13,14,15,16,17,19)));
        }
    }
    @Test void signalDistractorsExcludeAnimals(){
        for(int round=0;round<100;round++){
            var ids=new HashSet<Integer>();
            for(int i=0;i<6;i++){
                int id=deck.signalDistractor(rng);
                assertTrue(ids.add(id));
                int tag=SceneDeck.scene(id).tags()[0];
                assertTrue(tag>=40&&tag<=48);
            }
        }
    }
    @Test void visibleFragmentsAreOptionalButCannotReplaceTheSubject(){
        var checked=new HashSet<String>();
        for(int i=0;i<34;i++){
            var split=deck.split(rng,true);
            String file=SceneDeck.scene(split.id()).file();
            var answer=new GridAnswer(split.mask(),split.optional());
            switch(file){
                case "field/pd3475.jpg" -> {
                    assertTrue(answer.accepts(0x1110)); // pole
                    assertTrue(answer.accepts(0x1113)); // both halves of the lamp
                    assertFalse(answer.accepts(0x1117)); // adjacent sky
                }
                case "field/pd837.jpg" -> {
                    assertTrue(answer.accepts(0x6666)); // central lettering
                    assertTrue(answer.accepts(0xff66)); // lower panel edges
                    assertFalse(answer.accepts(0x9999)); // edges alone
                }
                default -> {continue;}
            }
            checked.add(file);
        }
        assertEquals(2,checked.size());
    }
    @Test void bothSourcesCycleSeparately(){
        for(boolean real:new boolean[]{true,false}){
            var ids=new HashSet<Integer>();
            for(var unused:real?SceneDeck.field:SceneDeck.catalog){
                int id=deck.single(rng,real);
                assertTrue(ids.add(id));
                String file=SceneDeck.scene(id).file();
                assertEquals(real,file.startsWith("field/"));
                assertNotNull(getClass().getResource("/assets/humanverification/photos/"+file));
            }
            var used=new HashSet<Integer>();
            for(int i=0;i<(real?34:6);i++){
                var s=deck.split(rng,real);
                assertTrue(ids.contains(s.id())&&used.add(s.id()));
                assertTrue(SceneDeck.matches(s.id(),s.target()));
                assertTrue(s.mask()>0&&s.mask()<65535);
                if(real)assertTrue(s.target()>=40&&s.target()<=48);
                var answer=new GridAnswer(s.mask(),s.optional());
                assertTrue(answer.accepts(s.mask()|s.optional()));
                assertFalse(answer.accepts(s.mask()&(s.mask()-1)));
            }
        }
    }
}
