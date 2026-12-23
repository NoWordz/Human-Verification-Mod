package com.niuqu.humanverification;

import java.util.*;
import java.io.*;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WorkshopTest {
    @Test void randomShelvesAndFreePlacement(){
        Random r=new Random(67);
        Set<Integer> counts=new HashSet<>(),positions=new HashSet<>();
        for(int seed=0;seed<128;seed++){
            Puzzle q=new Puzzle(67,r,0);var c=q.cells;
            int count=Collections.frequency(c,1);
            assertTrue(count>=4&&count<=9,"initial shelves: "+count);
            counts.add(count);
            for(int i=0;i<25;i++){
                if(c.get(i)==1)positions.add(i);
                if(c.get(i)!=0)q.select(i,0);
                if(i==12){assertEquals(2,c.get(i));continue;}
                assertEquals(0,c.get(i));
                q.select(i,0);assertEquals(1,c.get(i));
            }
            assertEquals(24,Collections.frequency(c,1));
            assertEquals(0,Workshop.levels(c));
            for(int i:new int[]{6,8,11,13,16,17,18})q.select(i,0);
            assertEquals(26,Workshop.levels(c)); // cell 7 blocks three shelves
            q.select(7,0);assertEquals(30,Workshop.levels(c));
            q.select(0,0);assertTrue(q.correct());
            q.select(1,0);assertEquals(28,Workshop.levels(c));assertFalse(q.correct());
        }
        assertEquals(6,counts.size());assertEquals(24,positions.size());
    }
    @Test void solveAndReset(){
        Random r=new Random(47);
        for(int seed=0;seed<128;seed++)for(int k=66;k<=70;k++){
            Puzzle q=new Puzzle(k,r,0);var c=q.cells;Workshop w=q.workshop;
            assertFalse(q.correct());
            switch(k){
                case 66 -> {
                    int thorn=c.indexOf(0);
                    for(int i=1;i<=3;i++)q.select((thorn+i)%3,0);
                    assertFalse(q.correct());q.reset(0);
                    for(int i=0;i<3;i++)q.select((thorn+i)%3,0);
                }
                case 67 -> {
                    for(int i=0;i<25;i++)if(i!=12){
                        if(c.get(i)==3)q.select(i,0);
                        if(c.get(i)!=(Workshop.ring(i)?1:0))q.select(i,0);
                    }
                }
                case 68 -> {
                    for(int i:new int[]{7,12,17,22})q.select(w.side(i),0);
                    assertFalse(q.correct());q.reset(0);
                    int d=c.get(w.side(11))==4?1:-1;
                    for(int i:new int[]{7,7+d,12+d,17+d,17,22})q.select(w.side(i),0);
                }
                case 69 -> {
                    int water=c.get(5)==0?0:3;
                    for(int i:new int[]{9,water,8,3-water})q.select(i,0);
                    assertFalse(q.correct());q.reset(0);
                    for(int i:new int[]{8,water,9,3-water})q.select(i,0);
                }
                case 70 -> {
                    for(int type=0;type<4;type++)for(int i=0;i<9;i++)if(c.get(i)>0&&c.get(i)/100==type)q.select(i,0);
                    assertEquals(3,Collections.frequency(c,0));
                    for(int v:c)assertTrue(v%100<=(v<200?64:16));
                }
            }
            assertTrue(q.correct(),"kind "+k);q.reset(0);assertFalse(q.correct());assertEquals(w.start,c);
        }
    }
    @Test void previousGallery(@org.junit.jupiter.api.io.TempDir Path dir)throws IOException{
        for(int version=7;version<=8;version++){
            var file=dir.resolve("book");
            try(var out=new DataOutputStream(Files.newOutputStream(file))){
                out.writeInt(version);for(int i=0;i<7;i++)out.writeLong(0);
                for(int period=0;period<2;period++){
                    if(period==1)out.writeLong(java.time.LocalDate.now().toEpochDay());
                    for(int k=0;k<66;k++)for(long n:new long[]{1,1,1,0,0,k})out.writeLong(n);
                    if(period==0){out.writeInt(1<<11);out.writeByte(0);}
                    for(int i=0;i<78;i++)out.writeLong(0);
                }
                out.writeShort(0);out.writeLong(-1);for(int i=0;i<3;i++)out.writeByte(-1);
                if(version==8)out.writeByte(TrustBook.Event.GALLERY.bit());
            }
            var book=TrustBook.load(file,new long[7]);book.save(file);book=TrustBook.load(file,new long[7]);
            assertEquals(65,book.get(65).millis());assertEquals(65,book.period(1).rows[65].millis());
            assertEquals(66,book.discovered());assertFalse(book.known(66));assertTrue(book.earned(11));
            assertEquals(version==8?TrustBook.Event.GALLERY.bit():0,book.pendingEvents());
        }
    }
}
