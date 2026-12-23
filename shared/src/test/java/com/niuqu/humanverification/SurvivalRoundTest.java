package com.niuqu.humanverification;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SurvivalRoundTest {
    @Test void everyVillagerCanClaimTheLecternInAnySlot(){
        var random=new Random(53);
        var positions=new HashSet<List<Integer>>();
        for(int round=0;round<256;round++){
            Puzzle q=new Puzzle(53,random,0);
            assertEquals(4,q.cells.size());
            assertEquals(Set.of(0,1,2,3),new HashSet<>(q.cells));
            for(int i=0;i<4;i++){
                q.select(i,1);
                assertEquals(q.cells.get(i)==q.survival.variant,q.correct());
                if(q.correct())positions.add(List.of(q.cells.get(i),i));
            }
        }
        assertEquals(16,positions.size());
    }

    @Test void generatedBoardsAcceptOnlyTheIntendedInputs(){
        var random=new Random(713);
        for(int k=50;k<66;k++)for(int attempt=0;attempt<128;attempt++){
            Puzzle q=new Puzzle(k,random,0);
            var s=q.survival;
            assertFalse(q.correct());
            assertTrue(s.solution.size()<q.cells.size());
            assertEquals(s.solution.size(),new HashSet<>(s.solution).size());
            for(int i:s.solution)q.select(i,1);
            assertTrue(q.correct(),"kind "+k);
            Collections.reverse(q.picks);
            assertEquals(!s.ordered(),q.correct());
            q.reset(2);assertFalse(q.correct());
            for(int i=0;i<q.cells.size();i++)if(!s.solution.contains(i)){
                q.select(i,3);assertFalse(q.correct());q.reset(4);
            }
        }
    }
    @Test void twoStepsOfWaterCannotGoThroughStone(){
        var random=new Random(64);
        for(int n=0;n<500;n++){
            var s=new SurvivalRound(64,random);
            Set<Integer> wet=new HashSet<>(Set.of(s.variant));
            for(int step=0;step<2;step++)for(int v:List.copyOf(wet))for(int i=0;i<9;i++){
                if(i!=s.wall()&&Math.abs(i/3-v/3)+Math.abs(i%3-v%3)==1)wet.add(i);
            }
            wet.remove(s.variant);assertEquals(wet,new HashSet<>(s.solution));
        }
    }
    @Test void oldFiftyRowBooksRetainBothPeriodsAndAcceptNewRows(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir)throws Exception{
        var file=dir.resolve("v5");
        try(var out=new java.io.DataOutputStream(java.nio.file.Files.newOutputStream(file))){
            out.writeInt(5);for(long value:new long[]{6,3,700,9,2,1,1})out.writeLong(value);
            for(int period=0;period<2;period++){
                if(period==1)out.writeLong(java.time.LocalDate.now().toEpochDay());
                for(int i=0;i<50;i++)for(long value:new long[]{i+1,1,0,0,0,120})out.writeLong(value);
                if(period==0){out.writeInt(4);out.writeByte(0);}
                for(int i=0;i<50;i++)out.writeLong(i==49?1:0);
                for(int i=0;i<10;i++)out.writeLong(i);
                out.writeLong(0);out.writeLong(0);
            }
            out.writeBoolean(false);for(int i=0;i<3;i++)out.writeByte(-1);
        }
        var b=TrustBook.load(file,new long[7]);assertTrue(b.earned(2));
        for(int period=1;period<=2;period++){
            var p=b.period(period);assertEquals(50,p.rows[49].seen());assertEquals(1,p.misses[49]);
            assertEquals(9,p.actions[9]);assertEquals(TrustBook.EMPTY,p.rows[50]);
        }
        for(int i=50;i<66;i++)b.record(i,1,false,10,false);
        b.save(file);var saved=TrustBook.load(file,new long[7]);
        assertEquals(66,saved.discovered());assertEquals(1,saved.period(1).rows[65].passed());
        assertEquals(50,saved.get(49).seen());assertEquals(700,saved.legacy(2));
    }
}
