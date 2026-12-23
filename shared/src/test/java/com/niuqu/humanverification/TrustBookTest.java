package com.niuqu.humanverification;

import java.nio.file.*;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class TrustBookTest {
    @Test void previousProviderReviewsStayWithBrandWhileRowsRegroup()throws IOException{
        var b=new TrustBook(old);var file=dir.resolve("providers");
        for(int k:new int[]{53,58})b.record(k,1,false,100,false,4,false);
        b.save(file);
        // v9: version, seven legacy counters, six longs per kind, achievements, review mask.
        try(var data=new java.io.RandomAccessFile(file.toFile(),"rw")){
            assertEquals(9,data.readInt());data.seek(4+7*8+71*6*8+4);data.writeByte(1<<3);
        }
        b=TrustBook.load(file,old);
        assertEquals(2,b.sum(-1).passed());assertEquals(2,b.discovered());
        assertEquals(1,b.sum(0).passed());assertEquals(1,b.sum(1).passed());assertEquals(0,b.sum(3).seen());
        assertTrue(b.reviewed(3));assertFalse(b.reviewed(0));b.review(0);b.review(1);
        b.save(file);var saved=TrustBook.load(file,old);
        assertTrue(saved.reviewed(0)&&saved.reviewed(1)&&saved.reviewed(3));
        for(int k:new int[]{53,58})assertEquals(1,saved.get(k).passed());
    }
    @Test void halfGalleryNeeds36DistinctDiscoveries()throws IOException{
        var b=new TrustBook(old);var file=dir.resolve("half");
        for(int k=0;k<35;k++)b.settle(k,5,false,1,false,4,false,-1);
        assertFalse(b.earned(10));
        b.save(file);b=TrustBook.load(file,old);
        b.settle(34,5,false,1,false,4,false,-1);
        assertFalse(b.earned(10));
        assertEquals(1<<10,b.settle(35,5,false,1,false,4,false,-1)&(1<<10));
        assertTrue(b.earned(10));assertEquals(0,b.mastered());
    }
    @Test void existingHalfGalleryAt35IsRetainedWithoutReaward()throws IOException{
        var b=new TrustBook(old);var file=dir.resolve("previous-half");
        for(int k=0;k<35;k++)b.record(k,5,false,1,false);
        b.claimAchievement(10);b.save(file);
        b=TrustBook.load(file,old);assertTrue(b.earned(10));
        assertEquals(0,b.settle(35,5,false,1,false,4,false,-1)&(1<<10));
    }
    @Test void legacyHalfGalleryRoundsUpOnlyForOddCatalogues()throws IOException{
        for(int size:new int[]{15,32})for(int seen:new int[]{7,8,15,16}){
            if(seen>size)continue;
            var file=dir.resolve("legacy-"+size+"-"+seen);
            try(var out=new java.io.DataOutputStream(Files.newOutputStream(file))){
                out.writeInt(size==15?1:2);
                for(long n:old)out.writeLong(n);
                for(int i=0;i<size;i++)for(long n:new long[]{i<seen?1:0,0,0,0,0,0})out.writeLong(n);
                out.writeByte(0);
            }
            var b=TrustBook.load(file,old);
            assertEquals(seen>=(size==15?8:16),b.earned(10),seen+"/"+size);
            b.save(file);assertEquals(b.earned(10),TrustBook.load(file,old).earned(10));
        }
    }
    @Test void noticesArePerBookAndOnlyForNewMilestones()throws IOException{
        var b=new TrustBook(old);var path=dir.resolve("pending");
        for(int action=-1;action<4;action++)b.settle(13,1,false,1,false,action,true,-1);
        b.settle(13,5,false,1,false,6,false,-1);
        assertEquals(0,b.pendingEvents());
        b.settle(14,1,false,1,false,6,false,-1);
        assertEquals(TrustBook.Event.FIRST.bit(),b.pendingEvents());
        b.settle(14,1,false,1,true,6,false,-1);
        int both=TrustBook.Event.FIRST.bit()|TrustBook.Event.TRICK.bit();
        assertEquals(both,b.pendingEvents());
        b.save(path);b=TrustBook.load(path,old);assertEquals(both,b.pendingEvents());
        b.shown(both);b.save(path);b=TrustBook.load(path,old);
        b.settle(13,1,false,1,false,6,true,-1);assertEquals(0,b.pendingEvents());
        b=TrustBook.clear(path);b.settle(13,1,false,1,false,6,true,-1);assertEquals(both,b.pendingEvents());
    }
    @Test void galleryIsDiscoveryAndAllIgnoresRetiredBadge(){
        var b=new TrustBook(old);
        for(int k=0;k<TrustBook.COUNT-1;k++)b.settle(k,5,false,10,false,4,false,-1);
        assertEquals(0,b.pendingEvents());
        b.settle(TrustBook.COUNT-1,5,false,10,false,4,false,-1);
        assertEquals(TrustBook.Event.GALLERY.bit(),b.pendingEvents());assertEquals(0,b.mastered());
        b.shown(b.pendingEvents());
        for(var branch:TrustBook.BRANCHES)for(int id:branch)if(id!=24)b.claimAchievement(id);
        b.settle(0,6,false,1,false,6,false,-1);
        assertEquals(TrustBook.Event.ALL.bit(),b.pendingEvents());assertFalse(b.earned(3));
        b.shown(b.pendingEvents());b.settle(0,6,false,1,false,6,false,-1);assertEquals(0,b.pendingEvents());
    }
    @Test void firstUtilityCheckOnlyUnlocksFirstRecord(){
        var b=new TrustBook(old);
        b.record(0,1,false,100,false,6,false);
        assertEquals(1,b.unlock());
        for(int n=2;n<=10;n++){
            b.record(0,1,false,100,false,6,false);
            assertEquals(n==5?1<<1:n==10?(1<<5)|(1<<8)|(1<<26):0,b.unlock());
        }
    }
    @Test void mistakesBreakStreakAndRecoveryNeedsThreePasses(){
        var b=new TrustBook(old);
        for(int i=0;i<3;i++){
            for(int n=0;n<4;n++)b.record(0,1,false,1,false);
            b.record(0,1,true,1,false);b.unlock();
            assertFalse(b.earned(1));assertTrue(b.earned(22));assertEquals(i==2,b.earned(23));
        }
    }
    @Test void bothTricksAndRepeatedDirectCountersAreDistinct()throws IOException{
        var b=new TrustBook(old);
        b.record(13,1,false,1,false,6,true);b.unlock();
        assertTrue(b.earned(18));assertFalse(b.earned(19));assertFalse(b.earned(21));
        b.record(14,1,false,1,true);b.unlock();assertTrue(b.earned(19));
        b.record(13,1,false,1,false,6,false);
        b.record(13,1,false,1,false,6,true);b.unlock();assertFalse(b.earned(21));
        var file=dir.resolve("counter");b.save(file);b=TrustBook.load(file,old);
        b.record(13,1,false,1,false,6,true);assertEquals((1<<21)|(1<<1),b.unlock());
        b.record(13,1,false,1,false,6,false);assertEquals(1<<20,b.unlock());
    }
    @Test void sleepUsesDistinctConsecutiveGameNightsAcrossReload()throws IOException{
        var b=new TrustBook(old);var file=dir.resolve("sleep");
        assertEquals(-1,TrustBook.bedNight(6000,true));
        assertEquals(-1,TrustBook.bedNight(12500,false));
        for(long ticks:new long[]{13000,18000,23000,24000,37000})
            b.record(0,1,false,10,false,9,false,TrustBook.bedNight(ticks,true));
        b.unlock();assertEquals(2,b.progress(27));assertFalse(b.earned(27));
        b.record(0,5,false,10,false,9,false,3);assertEquals(1,b.progress(27));
        b.record(0,1,false,10,false,9,false,4);b.unlock();b.save(file);
        b=TrustBook.load(file,old);assertEquals(2,b.progress(27));
        b.record(0,1,false,10,false,9,false,5);assertEquals(1<<27,b.unlock());
        b.save(file);assertEquals(0,TrustBook.load(file,old).unlock());
    }
    @Test void v6KeepsAwardsWithoutInventingNights()throws IOException{
        var file=dir.resolve("v6");
        try(var out=new java.io.DataOutputStream(Files.newOutputStream(file))){
            out.writeInt(6);for(long n:old)out.writeLong(n);
            for(int period=0;period<2;period++){
                if(period==1)out.writeLong(java.time.LocalDate.now().toEpochDay());
                for(int k=0;k<66;k++)for(long n:new long[]{k==13?4:0,k==13?4:0,0,0,0,0})out.writeLong(n);
                if(period==0){out.writeInt((1<<1)|(1<<21)|(1<<27));out.writeByte(0);}
                for(int k=0;k<66;k++)out.writeLong(k==13?4:0);
                for(int a=0;a<10;a++)out.writeLong(a==9?4:0);
                out.writeLong(0);out.writeLong(0);
            }
            out.writeBoolean(true);out.writeByte(27);out.writeByte(21);out.writeByte(1);
        }
        var b=TrustBook.load(file,old);assertEquals(0,b.progress(27));assertEquals(1,b.progress(21));
        assertEquals(0,b.pendingEvents());
        b.save(file);b=TrustBook.load(file,old);
        assertTrue(b.earned(1)&&b.earned(21)&&b.earned(27));assertEquals(0,b.unlock());
        assertFalse(b.earned(19));
    }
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
        assertThrows(IllegalArgumentException.class,()->b.record(Challenge.COUNT,1,false,1,false));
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
        assertTrue(saved.earned(8));assertEquals(1,saved.progress(21));assertEquals(6,saved.progress(26));
        assertFalse(saved.earned(21)||saved.earned(26)||saved.earned(27));
        assertFalse(saved.earned(3));assertEquals(b.recent(0),saved.recent(0));
        for(int i=0;i<4;i++)saved.record(13,1,false,1,false,6,true);
        for(int i=0;i<3;i++)saved.record(0,1,false,1,false,9,false,i);
        saved.unlock();assertEquals(27,saved.recent(0));saved.save(f);saved=TrustBook.load(f,old);
        assertTrue(saved.earned(8)&&saved.earned(21)&&saved.earned(26)&&saved.earned(27));
        assertFalse(saved.earned(3));assertEquals(27,saved.recent(0));
    }
}
