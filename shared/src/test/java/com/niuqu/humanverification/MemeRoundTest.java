package com.niuqu.humanverification;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Random;
import org.junit.jupiter.api.Test;

class MemeRoundTest {
    @Test void copperVariantsKeepOneAnswerAndARealDryTwin(){
        var random=new Random(25);
        var themes=java.util.EnumSet.noneOf(Puzzle.Theme.class);
        var wet=new java.util.HashSet<String>();
        for(int n=0;n<240;n++){
            var q=new Puzzle(35,random,0);themes.add(q.theme);
            if(q.theme!=Puzzle.Theme.WATERLOGGED)continue;
            wet.add(q.copperKey());
            assertTrue(q.copperKey().endsWith("_stairs")||q.copperKey().endsWith("_slab"));
            assertEquals(q.copperPiece(q.goal),q.copperPiece(6));
            q.select(q.cells.indexOf(6),0);assertFalse(q.correct());
            q.select(q.cells.indexOf(q.goal),0);assertTrue(q.correct());
        }
        assertEquals(6,wet.size());
        assertEquals(java.util.EnumSet.of(Puzzle.Theme.CLASSIC,Puzzle.Theme.VERTICAL,Puzzle.Theme.WATERLOGGED),themes);
    }
    @Test void wallIsLockedUntilBlastAndMissingBlocksCanBePickedInAnyOrder(){
        var q=new Puzzle(25,new Random(2),0);
        assertEquals(9,q.wall.stream().distinct().count());
        q.select(q.path.getFirst(),q.until-1);assertTrue(q.picks.isEmpty());
        assertEquals(9,q.cells.stream().distinct().count());
        assertEquals(3,q.cells.stream().filter(q.wall::contains).count());
        for(int pos:q.path.reversed())q.select(q.cells.indexOf(q.wall.get(pos)),q.until);
        assertTrue(q.correct());q.select(q.picks.getFirst(),q.until);assertFalse(q.correct());
        q.reset(4000);assertTrue(q.picks.isEmpty());assertTrue(q.until>4000);
    }
    @Test void tradesRequireEachNewDemandAndGlyphOrderMatters(){
        var q=new Puzzle(30,new Random(5),0);
        q.select(q.path.getLast(),1);assertTrue(q.picks.isEmpty());
        for(int pos:q.path){assertFalse(q.correct());q.select(pos,10);assertTrue(10-q.missedAt>=700);}
        assertTrue(q.correct());q.reset(20);assertFalse(q.correct());
        var glyphs=new Puzzle(16,new Random(3),0);
        glyphs.path.reversed().forEach(i->glyphs.select(i,1));assertFalse(glyphs.correct());
        glyphs.reset(2);glyphs.path.forEach(i->glyphs.select(i,3));assertTrue(glyphs.correct());
    }
    @Test void fastDragCannotTunnelThroughTheEye(){
        var r=new Random(1);
        for(int i=0;i<80;i++){
            var q=new Puzzle(32,r,0);var m=q.gesture;
            m.start(49,280);m.move(311,280,true);
            assertTrue(m.miss);assertFalse(q.correct());
            m.start(49,280);m.move(49,188,false);m.move(311,188,false);m.move(311,280,true);
            assertTrue(q.correct());q.reset(1);assertFalse(q.correct());
        }
    }
    @Test void clutchRejectsEarlyAndGroundContactThenCanRetry(){
        var q=new Puzzle(33,new Random(2),0);var m=q.gesture;
        m.bucket(50);assertEquals(50+m.duration,q.idleSince(50));
        m.bucket(50+m.duration/2);assertFalse(q.correct());assertTrue(m.miss);
        m.bucket(5000);m.bucket(5000+m.duration);assertFalse(q.correct());
        m.bucket(10000);m.bucket(10000+m.duration*9/10);q.advance(15000);
        assertTrue(q.correct());q.reset(16000);assertFalse(q.correct());
    }
    @Test void singleChoiceHasExactlyOneAnswerAndCanBeReset(){
        var r=new Random(23);var names=new java.util.HashSet<String>();
        for(int k=34;k<=37;k++)for(int n=0;n<100;n++){
            var q=new Puzzle(k,r,0);int count=0;
            if(k==34)assertEquals(1,q.goal);
            if(k==35)names.add(q.copperKey());
            for(int j=0;j<9;j++){
                q.select(j,0);if(q.correct())count++;
                assertEquals(q.cells.get(j)==q.goal,q.correct());
            }
            assertEquals(1,count);q.reset(1);assertFalse(q.correct());
        }
        assertEquals(9,names.size());assertTrue(names.contains("block.minecraft.waxed_weathered_cut_copper_stairs"));
    }
}
