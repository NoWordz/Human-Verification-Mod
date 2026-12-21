package com.niuqu.humanverification;

import java.nio.file.*;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class TrustBookTest {
    @Test void olderRowsStayAlignedWhenAddingMemeEntries()throws IOException {
        for(int version=1;version<=4;version++){
            Path file=dir.resolve("v"+version);
            int count=version==1?15:version==4?38:32;
            try(var out=new java.io.DataOutputStream(Files.newOutputStream(file))){
                out.writeInt(version);
                for(long n:old)out.writeLong(n);
                for(int i=0;i<count;i++)for(long n:new long[]{i+1,1,1,0,0,999})out.writeLong(n);
                if(version>=3)out.writeInt(4);
                out.writeByte(17);
            }
            var b=TrustBook.load(file,old);
            assertEquals(count,b.discovered());assertEquals(count,b.get(count-1).seen());
            assertEquals(TrustBook.EMPTY,b.get(count));assertTrue(b.reviewed(0)&&b.restored());
            assertEquals(version<3,b.claimAchievement(2));
            b.record(37,1,false,17,false);b.save(file);
            var saved=TrustBook.load(file,old);
            assertEquals(b.sum(-1),saved.sum(-1));assertEquals(version==4?2:1,saved.get(37).passed());
        }
    }
    @TempDir Path dir;
    final long[] old={6,3,700,9,2,1,1};
    @Test void snapshotIsSeparateAndClearSurvivesReload()throws IOException {
        var f=dir.resolve("book");
        var b=TrustBook.load(f,old);
        assertEquals(0,b.discovered());
        old[0]++;
        b.record(14,1,true,450,true);
        b.review(3);
        b.save(f);
        var loaded=TrustBook.load(f,old);
        assertEquals(6,loaded.legacy(0));
        assertEquals(1,loaded.mastered());
        assertTrue(loaded.restored() && loaded.reviewed(3));
        assertEquals(new TrustBook.Stats(1,1,0,0,0,450),loaded.sum(3));
        TrustBook.clear(f);
        var empty=TrustBook.load(f,old);
        assertEquals(0,empty.legacy(0));
        assertEquals(0,empty.discovered());
        assertFalse(empty.restored() || empty.reviewed(3));
        assertEquals(7,old[0]);
    }
    @Test void distinguishBranchesAndBrands(){
        var b=new TrustBook(old);
        assertThrows(IllegalArgumentException.class,()->b.review(2));
        b.record(14,5,false,15,true);
        b.record(14,1,false,16,false);
        b.record(13,6,false,17,false);
        assertFalse(b.restored() || b.countered());
        b.record(13,1,true,18,false);
        b.record(10,0,false,19,false);
        assertTrue(b.countered());
        assertEquals(new TrustBook.Stats(5,2,1,1,1,85),b.sum(-1));
        assertEquals(2,b.sum(0).seen());
        assertEquals(1,b.sum(2).seen());
        assertEquals(2,b.sum(3).seen());
        assertFalse(b.known(0));
        assertThrows(IllegalArgumentException.class,()->b.record(50,1,false,1,false));
        assertThrows(IllegalArgumentException.class,()->b.record(0,2,false,1,false));
    }
    @Test void preserveUnreadableAndFutureFiles()throws IOException {
        Path f=dir.resolve("trust");
        for(byte[] bytes:new byte[][]{{0,0,0,1},{0,0,0,2}}){
            Files.write(f,bytes);
            assertThrows(IOException.class,()->TrustBook.load(f,old));
            assertArrayEquals(bytes,Files.readAllBytes(f));
        }
        assertThrows(IOException.class,()->TrustBook.clear(dir.resolve("missing/file")));
    }
    @Test void achievementClaimsAreOnceOnlyAndPersistAcrossReload()throws IOException {
        var f=dir.resolve("achievement");var b=TrustBook.load(f,old);
        assertTrue(b.claimAchievement(2));assertFalse(b.claimAchievement(2));
        assertEquals(2,b.takeAchievement());assertEquals(-1,b.takeAchievement());
        b.save(f);var loaded=TrustBook.load(f,old);
        assertFalse(loaded.claimAchievement(2));assertEquals(-1,loaded.takeAchievement());
        assertTrue(loaded.claimAchievement(3));
    }

    @Test void periodAndAchievementRoundTrip()throws IOException{
        var b=new TrustBook(old);
        for(int k=0;k<50;k++)b.record(k,1,false,121,k==14,k%10,k==13);
        b.record(33,1,true,200,false,6,false);
        b.record(49,6,false,30,false,9,false);
        b.record(2,5,false,30,false,3,false);
        b.unlock();assertEquals(0,b.unlock());
        var f=dir.resolve("expanded");b.save(f);var saved=TrustBook.load(f,old);
        assertEquals(50,saved.mastered());assertEquals(50,saved.lifetime.best);
        assertEquals(0,saved.session.sum(-1).seen());assertEquals(53,saved.period(1).sum(-1).seen());
        assertEquals(6,saved.lifetime.actions[9]);assertEquals(1,saved.lifetime.misses[33]);
        assertTrue(saved.earned(8)&&saved.earned(21)&&saved.earned(26)&&saved.earned(27));
        assertFalse(saved.earned(3));assertEquals(b.recent(0),saved.recent(0));
    }
}
