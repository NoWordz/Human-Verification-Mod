package com.niuqu.humanverification;

import java.io.*;
import java.nio.file.*;
import java.util.Arrays;
import static java.nio.file.StandardCopyOption.*;

/** One terminal result per real check, not per round. */
final class TrustBook {
    static final int COUNT=Challenge.COUNT;
    static final int[] BRANDS={0,4,5,6};
    static int brand(int k){return Challenge.provider(k);}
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

    private final long[] legacy;
    private int reviews;
    private boolean restored;
    private int achievements;
    enum Event {
        FIRST, TRICK, GALLERY, ALL;
        int bit(){return 1<<ordinal();}
    }
    private int pendingEvents;
    int pendingEvents(){return pendingEvents;}
    void shown(int events){pendingEvents&=~events;}
    private int milestones(){
        int result=0;
        if(sum(-1).passed()>0)result|=Event.FIRST.bit();
        if(countered()||restored)result|=Event.TRICK.bit();
        if(discovered()==COUNT||earned(11))result|=Event.GALLERY.bit();
        for(int[] branch:BRANCHES)for(int id:branch)if(!earned(id))return result;
        return result|Event.ALL.bit();
    }
    int settle(int k,int reason,boolean missed,long ms,boolean appeal,int action,boolean direct,long night){
        if(action<4)return 0;
        int before=milestones();
        record(k,reason,missed,ms,appeal,action,direct,night);
        int fresh=unlock();
        pendingEvents|=milestones()&~before;
        return fresh;
    }
    static final class Period {
        final Stats[] rows=new Stats[COUNT];
        final long[] misses=new long[COUNT],actions=new long[10];
        long streak,best;
        Period(){Arrays.fill(rows,EMPTY);}
        Stats sum(int provider){
            Stats result=EMPTY;
            for(int i=0;i<COUNT;i++)if(provider<0||brand(i)==provider)result=result.plus(rows[i]);
            return result;
        }
        void add(int k,int action,boolean missed,Stats delta){
            rows[k]=rows[k].plus(delta);
            if(action>=0)actions[action]++;
            if(missed)misses[k]++;
            streak=delta.clean()==1?streak+1:0;
            best=Math.max(streak,best);
        }
        void save(DataOutputStream out,boolean includeRows)throws IOException{
            if(includeRows)for(Stats r:rows){out.writeLong(r.seen);out.writeLong(r.passed);out.writeLong(r.clean);out.writeLong(r.quit);out.writeLong(r.hurt);out.writeLong(r.millis);}
            for(long n:misses)out.writeLong(n);
            for(long n:actions)out.writeLong(n);
            out.writeLong(streak);out.writeLong(best);
        }
        void load(DataInputStream in,boolean includeRows,int entries)throws IOException{
            if(includeRows)for(int i=0;i<entries;i++)rows[i]=new Stats(in.readLong(),in.readLong(),in.readLong(),in.readLong(),in.readLong(),in.readLong());
            for(int i=0;i<entries;i++){
                misses[i]=in.readLong();
                if(misses[i]<0||misses[i]>rows[i].seen)throw new IOException("Invalid misses");
            }
            long n=0;
            for(int i=0;i<actions.length;i++){
                actions[i]=in.readLong();
                if(actions[i]<0)throw new IOException("Invalid action");
                n=Math.addExact(n,actions[i]);
            }
            streak=in.readLong();best=in.readLong();
            if(streak<0||best<streak||best>sum(-1).clean||n>sum(-1).seen)throw new IOException("Invalid totals");
        }
    }
    final Period lifetime=new Period(),session=new Period();
    private Period today=new Period();
    private long date=java.time.LocalDate.now().toEpochDay();
    private final int[] recent={-1,-1,-1};
    int recent(int index){return recent[index];}
    Period period(int i){
        long now=java.time.LocalDate.now().toEpochDay();
        if(now!=date){date=now;today=new Period();}
        return i==0?session:i==1?today:lifetime;
    }
    boolean earned(int id){return (achievements&(1<<id))!=0;}
    static final int[] GOALS={1,5,COUNT,4,1,10,50,100,10,5,Math.ceilDiv(COUNT,2),COUNT,1,1,1,1,1,1,1,2,5,3,1,3,1,1,10,3};
    static final int[][] BRANCHES={{0,1,5,6,7,8},{9,10,11,2},{12,13,14,15,16,17},{18,4,19,20,21},{22,23,24,25,26,27}};
    long progress(int id){
        Stats all=sum(-1);
        return switch(id){
            case 0->all.seen;case 2->mastered();case 4->restored?1:0;
            case 5,6,7->all.passed;case 1,8->lifetime.best;case 9,10,11->discovered();
            case 12,13,14,15,16,17->get(new int[]{32,33,35,36,37,30}[id-12]).passed;
            case 18,20->get(13).passed;case 19->(countered()?1:0)+(restored?1:0);
            case 21->directCounters;
            case 22->Arrays.stream(lifetime.misses).sum();case 23->all.passed-all.clean;
            case 24->all.hurt;case 25->all.quit;case 26->lifetime.actions[6];case 27->bedStreak;
            default->0;
        };
    }
    private int directCounters,bedStreak;
    private long lastNight=-1;
    // A daytime thunderstorm may allow sleep, but does not create another night.
    static long bedNight(long ticks,boolean dark){
        return dark&&ticks%24000>=12000?ticks/24000:-1;
    }
    int unlock(){
        int fresh=0;
        for(int[] branch:BRANCHES)for(int id:branch)if(!earned(id)&&progress(id)>=GOALS[id]){
            claimAchievement(id);fresh|=1<<id;
            recent[2]=recent[1];recent[1]=recent[0];recent[0]=id;
        }
        return fresh;
    }
    int pendingAchievement=-1;
    boolean restored(){return restored;}
    boolean claimAchievement(int id){int bit=1<<id;if((achievements&bit)!=0)return false;achievements|=bit;pendingAchievement=id;return true;}
    int takeAchievement(){int id=pendingAchievement;pendingAchievement=-1;return id;}
    TrustBook(long[] history){
        if(history.length!=7 || Arrays.stream(history).anyMatch(n->n<0) || history[1]>history[0] || history[4]>history[3]
                || history[5]>history[0]-history[1] || history[6]>history[0]-history[1]-history[5])
            throw new IllegalArgumentException("Invalid history");
        legacy=history.clone();

    }
    long legacy(int index){return legacy[index];}
    Stats get(int kind){return lifetime.rows[kind];}
    Stats sum(int provider){return lifetime.sum(provider);}
    boolean known(int k){return k>=0&&k<COUNT&&get(k).seen>0;}
    int discovered(){return (int)Arrays.stream(lifetime.rows).filter(s->s.seen>0).count();}
    int mastered(){return (int)Arrays.stream(lifetime.rows).filter(s->s.passed>0).count();}
    boolean countered(){return get(13).passed>0;}
    boolean reviewed(int b){return (reviews & (1<<b))!=0;}
    void review(int b){
        if(b<0 || b>=4 || sum(b).seen==0)throw new IllegalArgumentException("Unknown provider");
        reviews|=1<<b;
    }
    void record(int k,int reason,boolean missed,long ms,boolean appeal){
        record(k,reason,missed,ms,appeal,-1,false);
    }
    void record(int k,int reason,boolean missed,long ms,boolean appeal,int action,boolean direct){
        record(k,reason,missed,ms,appeal,action,direct,-1);
    }
    void record(int k,int reason,boolean missed,long ms,boolean appeal,int action,boolean direct,long night){
        if(action < -1||action>=10)throw new IllegalArgumentException("Unknown action");
        if(!valid(k,reason))throw new IllegalArgumentException("Unknown result");
        var delta=new Stats(1,reason==1?1:0,reason==1&&!missed?1:0,reason==5?1:0,reason==6?1:0,ms);
        sum(-1).plus(delta);
        for(int i=0;i<3;i++)period(i).add(k,action,missed,delta);
        if(k==13&&reason==1&&direct&&directCounters<GOALS[21])directCounters++;
        if(action==9&&night>=0&&night!=lastNight){
            bedStreak=night==lastNight+1?Math.min(GOALS[27],bedStreak+1):1;
            lastNight=night;
        }
        if(k==14 && reason==1 && appeal)restored=true;
    }
    private boolean valid(int k,int reason){return k>=0 && k<COUNT && (reason==0 || reason==1 || reason==5 || reason==6);}
    static TrustBook load(Path file,long[] history)throws IOException {
        if(Files.notExists(file,LinkOption.NOFOLLOW_LINKS))return new TrustBook(history);
        try(var in=new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))){
            int version=in.readInt();if(version<1||version>9)throw new IOException("Unsupported trust version");
            long[] old=new long[7];
            for(int i=0;i<7;i++)old[i]=in.readLong();
            var book=new TrustBook(old);
            int entries=switch(version){case 1->15;case 2,3->32;case 4->38;case 5->50;case 6,7,8->66;default->COUNT;};
            for(int k=0;k<entries;k++)book.lifetime.rows[k]=new Stats(in.readLong(),in.readLong(),in.readLong(),in.readLong(),in.readLong(),in.readLong());
            if(version>=3)book.achievements=in.readInt();
            if(book.achievements<0||book.achievements>=1<<(version<5?5:GOALS.length))throw new IOException("Invalid achievement flags");
            book.sum(-1);
            int mask=in.readUnsignedByte();
            book.restored=(mask&16)!=0;
            if(version>=5){
                book.lifetime.load(in,false,entries);book.date=in.readLong();book.today.load(in,true,entries);
                if(version<7)book.directCounters=in.readBoolean()?1:0;
                else{
                    book.directCounters=in.readUnsignedByte();book.bedStreak=in.readUnsignedByte();book.lastNight=in.readLong();
                    if(book.directCounters>GOALS[21]||book.directCounters>book.get(13).passed||book.bedStreak>GOALS[27]
                        ||book.bedStreak>book.lifetime.actions[9]||book.lastNight< -1||(book.lastNight==-1)!=(book.bedStreak==0))
                        throw new IOException("Invalid achievement counters");
                }
                for(int i=0;i<3;i++){
                    int id=in.readByte();
                    if(id < -1||id>=GOALS.length||id>=0&&!book.earned(id))throw new IOException("Invalid recent badge");
                    book.recent[i]=id;
                }
            }else{
                for(int k=0;k<entries;k++)book.lifetime.misses[k]=book.get(k).passed-book.get(k).clean;
                if(entries>=15&&book.discovered()>=Math.ceilDiv(entries,2))book.claimAchievement(10);
            }
            if(version>=8){
                book.pendingEvents=in.readUnsignedByte();
                if((book.pendingEvents&~book.milestones())!=0)throw new IOException("Invalid pending milestone");
            }
            if(mask>=32 || book.restored && book.lifetime.rows[14].passed==0 || in.read()!=-1)throw new IOException("Invalid trust record");
            book.reviews=mask&15;
            book.unlock();book.pendingAchievement=-1;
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
                out.writeInt(9);
                for(long n:legacy)out.writeLong(n);
                for(var s:lifetime.rows){
                    out.writeLong(s.seen);out.writeLong(s.passed);out.writeLong(s.clean);
                    out.writeLong(s.quit);out.writeLong(s.hurt);out.writeLong(s.millis);
                }
                out.writeInt(achievements);
                out.writeByte(reviews|(restored?16:0));
                lifetime.save(out,false);out.writeLong(date);today.save(out,true);
                out.writeByte(directCounters);out.writeByte(bedStreak);out.writeLong(lastNight);
                for(int id:recent)out.writeByte(id);
                out.writeByte(pendingEvents);
            }
            Files.move(tmp,file,ATOMIC_MOVE,REPLACE_EXISTING);
        }catch(IOException e){
            try{Files.deleteIfExists(tmp);}catch(IOException cleanup){e.addSuppressed(cleanup);}
            throw e;
        }
    }
}
