package com.niuqu.humanverification;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class PuzzleExpansionTest {
    @Test void solveFromVisibleMaterials(){
        Random random=new Random(1049);
        for(int k=38;k<=49;k++)for(int n=0;n<128;n++){
            Puzzle q=new Puzzle(k,random,100);
            PuzzleExpansion e=q.expansion;
            List<Integer> cells=q.cells;
            assertFalse(q.correct());
            switch(k){
                case 38,40 -> {
                    q.select(0,100);q.select(cells.indexOf(0),100);
                    assertEquals(1,Collections.frequency(cells,0));
                }
                case 39 -> {
                    String pattern=List.of("###.|..|.","##.#|..|.",".#..|..|.","##..|..|.",".#..#..|.").get(e.variant);
                    char missing=pattern.charAt(e.missing);
                    assertNotEquals('.',missing);
                    q.select(cells.indexOf(missing=='|'?3:e.material),100);
                }
                case 41 -> {
                    q.select(e.variant,100);assertTrue(q.picks.isEmpty());
                    q.select(1,100);assertFalse(q.correct());q.select(e.variant==0?2:0,100);
                }
                case 42 -> {
                    e.drop(q.picks,0,-1);assertTrue(q.picks.isEmpty());
                    for(int i=0;i<3;i++)e.drop(q.picks,i,cells.lastIndexOf(cells.get(i)));
                    assertTrue(q.correct());
                    e.drop(q.picks,0,cells.lastIndexOf(cells.get(1)));assertFalse(q.correct());
                    for(int i=0;i<2;i++)e.drop(q.picks,i,cells.lastIndexOf(cells.get(i)));
                }
                case 43,44,46 -> {
                    for(int id:List.of(2,0,1))q.select(cells.indexOf(id),100);
                    assertTrue(q.correct());
                    q.select(cells.indexOf(6),100);assertFalse(q.correct());q.select(cells.indexOf(6),100);
                }
                case 45 -> {
                    int first=switch(e.variant){case 0->0;case 1->2;default->3;};
                    for(int id=first;id<=4;id++)q.select(cells.indexOf(id),100);
                }
                case 47 -> {
                    for(int id=3;id>=0;id--)q.select(cells.indexOf(id),100);
                    assertFalse(q.correct());q.reset(100);
                    for(int id=0;id<4;id++)q.select(cells.indexOf(id),100);
                }
                case 48 -> {
                    assertEquals(Set.of(-1,1,2,4,7,8,11,12,15,17,18),new HashSet<>(cells));
                    e.drop(q.picks,0,3);assertTrue(q.picks.isEmpty());
                    e.drop(q.picks,0,2);e.drop(q.picks,0,2);assertFalse(q.correct());
                    e.drop(q.picks,0,1);
                }
                case 49 -> {
                    boolean rollback=false;
                    for(int i=1;i<5;i++)rollback|=e.trace[i]<e.trace[i-1];
                    q.select(rollback?1:0,2699);assertTrue(q.picks.isEmpty());
                    q.select(rollback?1:0,2700);
                }
            }
            assertTrue(q.correct(),"kind="+k+", round="+n);
            q.reset(4000);assertFalse(q.correct());assertTrue(q.picks.isEmpty());
        }
    }
}
