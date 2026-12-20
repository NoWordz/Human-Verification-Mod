package com.niuqu.humanverification;

import java.io.*;
import java.nio.file.*;
import java.util.Arrays;
import static java.nio.file.StandardCopyOption.*;

/** One terminal result per real check, not per round. */
final class TrustBook {
    static final int COUNT=Challenge.COUNT;
    static final int[] BRANDS={0,4,5,6};
    static int brand(int k){return k==14?3:Math.max(0,Challenge.service(k)-3);}
    record Stats(long seen,long passed,long clean,long quit,long hurt,long millis) {
        Stats {
            if(seen<0 || passed<0 || passed>seen || clean<0 || clean>passed || quit<0 || quit>seen-passed
                    || hurt<0 || hurt>seen-passed-quit || millis<0) throw new IllegalArgumentException("Invalid outcomes");
        }
        Stats plus(Stats b){
            return new Stats(Math.addExact(seen,b.seen),passed+b.passed,clean+b.clean,quit+b.quit,hurt+b.hurt,Math.addExact(millis,b.millis));
        }
    }
    static final Stats EMPTY=new Stats(0,0,0,0,0,0);
    private final Stats[] rows=new Stats[COUNT];
    private final long[] legacy;
    private int reviews;
    private boolean restored;
    private int achievements;
    int pendingAchievement=-1;
    boolean restored(){return restored;}
    boolean claimAchievement(int id){int bit=1<<id;if((achievements&bit)!=0)return false;achievements|=bit;pendingAchievement=id;return true;}
    int takeAchievement(){int id=pendingAchievement;pendingAchievement=-1;return id;}
    TrustBook(long[] history){
        if(history.length!=7 || Arrays.stream(history).anyMatch(n->n<0) || history[1]>history[0] || history[4]>history[3]
                || history[5]>history[0]-history[1] || history[6]>history[0]-history[1]-history[5])
            throw new IllegalArgumentException("Invalid history");
        legacy=history.clone();
        Arrays.fill(rows,EMPTY);
    }
    long legacy(int index){return legacy[index];}
    Stats get(int kind){return rows[kind];}
    Stats sum(int provider){
        Stats result=EMPTY;
        for(int i=0;i<COUNT;i++)if(provider<0 || brand(i)==provider)result=result.plus(rows[i]);
        return result;
    }
    boolean known(int k){return k>=0 && k<COUNT && rows[k].seen>0;}
    int discovered(){return (int)Arrays.stream(rows).filter(s->s.seen>0).count();}
    int mastered(){return (int)Arrays.stream(rows).filter(s->s.passed>0).count();}
    boolean countered(){return rows[13].passed>0;}
    boolean reviewed(int b){return (reviews & (1<<b))!=0;}
    void review(int b){
        if(b<0 || b>=4 || sum(b).seen==0)throw new IllegalArgumentException("Unknown provider");
        reviews|=1<<b;
    }
    void record(int k,int reason,boolean missed,long ms,boolean appeal){
        if(!valid(k,reason))throw new IllegalArgumentException("Unknown result");
        var delta=new Stats(1,reason==1?1:0,reason==1&&!missed?1:0,reason==5?1:0,reason==6?1:0,ms);
        sum(-1).plus(delta);
        rows[k]=rows[k].plus(delta);
        if(k==14 && reason==1 && appeal)restored=true;
    }
    private boolean valid(int k,int reason){return k>=0 && k<COUNT && (reason==0 || reason==1 || reason==5 || reason==6);}
    static TrustBook load(Path file,long[] history)throws IOException {
        if(Files.notExists(file,LinkOption.NOFOLLOW_LINKS))return new TrustBook(history);
        try(var in=new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))){
            int version=in.readInt();if(version<1||version>4)throw new IOException("Unsupported trust version");
            long[] old=new long[7];
            for(int i=0;i<7;i++)old[i]=in.readLong();
            var book=new TrustBook(old);
            int entries=switch(version){case 1->15;case 2,3->32;default->38;};
            for(int k=0;k<entries;k++)book.rows[k]=new Stats(in.readLong(),in.readLong(),in.readLong(),in.readLong(),in.readLong(),in.readLong());
            if(version>=3)book.achievements=in.readInt();
            if(book.achievements<0||book.achievements>=1<<5)throw new IOException("Invalid achievement flags");
            book.sum(-1);
            int mask=in.readUnsignedByte();
            book.restored=(mask&16)!=0;
            if(mask>=32 || book.restored && book.rows[14].passed==0 || in.read()!=-1)throw new IOException("Invalid trust record");
            for(int i=0;i<4;i++)if((mask&(1<<i))!=0)book.review(i);
            return book;
        }
    }
    static TrustBook clear(Path file)throws IOException {
        var empty=new TrustBook(new long[7]);
        empty.save(file);
        return empty;
    }
    void save(Path file)throws IOException {
        Path tmp=Files.createTempFile(file.getParent(),"hv-trust-",".tmp");
        try{
            try(var out=new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(tmp)))){
                out.writeInt(4);
                for(long n:legacy)out.writeLong(n);
                for(var s:rows){
                    out.writeLong(s.seen);out.writeLong(s.passed);out.writeLong(s.clean);
                    out.writeLong(s.quit);out.writeLong(s.hurt);out.writeLong(s.millis);
                }
                out.writeInt(achievements);
                out.writeByte(reviews|(restored?16:0));
            }
            Files.move(tmp,file,ATOMIC_MOVE,REPLACE_EXISTING);
        }catch(IOException e){
            try{Files.deleteIfExists(tmp);}catch(IOException cleanup){e.addSuppressed(cleanup);}
            throw e;
        }
    }
}
