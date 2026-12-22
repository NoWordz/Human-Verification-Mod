package com.niuqu.humanverification;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.niuqu.humanverification.ConsoleLayout.*;

class ConsoleLayoutTest {
    @Test void enteringRowsStillLeaveFooterClickable(){
        var last=row(true,12);
        float shift=listOffset(HvTokens.MOTION_LIFT+HvTokens.MOTION_OPTION_RISE);
        assertTrue(shift>0);
        for(Hit footer:new Hit[]{Hit.SAVE,Hit.RESTORE}){
            assertTrue(last.bottom()+shift+HvTokens.LAYOUT_CONTROL_GAP<=footer.y());
            assertFalse(last.has(footer.x(),footer.y()-Math.round(shift)));
        }
    }
    @Test void allPracticeEntriesClearFooterAndDoNotOverlap(){
        for(int brand=0;brand<4;brand++){
            int count=Practice.entries(brand).size();
            var seen=new java.util.HashSet<Integer>();
            for(int top=0;top<=Math.max(0,(count+1)/2-VISIBLE);top++){
                for(int i=top*2;i<Math.min(count,(top+VISIBLE)*2);i++){
                    Hit r=practice(i,count,top*PITCH);seen.add(i);
                    assertTrue(r.y()>=tab(true,0).bottom()+HvTokens.LAYOUT_GAP);
                    assertTrue(r.bottom()<=Hit.SAVE.y()-HvTokens.LAYOUT_GAP);
                    assertTrue(r.right()<=RIGHT-(count>VISIBLE*2?12:0));
                    assertTrue(r.h()>=35);
                    for(int j=top*2;j<i;j++){
                        Hit other=practice(j,count,top*PITCH);
                        assertTrue(other.bottom()<=r.y()||other.right()<=r.x());
                    }
                }
            }
            assertEquals(count,seen.size());
        }
    }
    @Test void practiceChoicesStayDistinctAcrossRetries(){
        var entries=java.util.stream.IntStream.range(0,4).boxed().flatMap(b->Practice.entries(b).stream()).toList();
        assertEquals(75,entries.size());
        assertEquals(75,entries.stream().map(Practice::label).distinct().count());
        assertEquals(Challenge.COUNT,entries.stream().map(Practice::kind).distinct().count());
        var random=new java.util.Random(73);
        for(int k:new int[]{15,27}){
            var options=entries.stream().filter(e->e.kind()==k).toList();
            assertEquals(2,options.size());
            var themes=java.util.EnumSet.noneOf(Puzzle.Theme.class);
            for(var entry:options)for(int retry=0;retry<10;retry++){
                var q=new Puzzle(k,random,0,entry);
                assertEquals(entry.theme(),q.theme);
                themes.add(q.theme);
            }
            assertEquals(java.util.EnumSet.of(Puzzle.Theme.CLASSIC,k==15?Puzzle.Theme.CAVE:Puzzle.Theme.COPPER),themes);
        }
    }
    @Test void gapsNeverSelectAnActionOrEditARow(){
        for(boolean practice:new boolean[]{true,false})for(int i=0;i<(practice?4:10);i++){
            Hit r=tab(practice,i);
            assertEquals(i,tabAt(practice,r.x(),r.y()));
            assertEquals(i,tabAt(practice,r.right()-1,r.bottom()-1));
            assertEquals(-1,tabAt(practice,r.right(),r.midY()));
            assertEquals(-1,tabAt(practice,r.x(),r.bottom()));
        }
        for(boolean weights:new boolean[]{true,false}){
            int start=weights?1:0,end=weights?12:13;
            assertEquals(-1,rowAt(weights,row(weights,start).y()-1));
            for(int i=start;i<=end;i++){
                Hit rect=row(weights,i);
                assertEquals(i,rowAt(weights,rect.midY()));
                assertEquals(i,rowAt(weights,rect.bottom()-1));
            }
            assertEquals(-1,rowAt(weights,row(weights,end).bottom()));
        }
    }
}
