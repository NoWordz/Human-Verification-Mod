package com.niuqu.humanverification;
import com.google.gson.Gson;
import java.nio.file.*;
import java.time.LocalDate;
import net.fabricmc.loader.api.FabricLoader;

final class LocalData {
 static final Gson gson=new Gson();
 static final Path path=FabricLoader.getInstance().getConfigDir().resolve("human-verification-client.json");
 static final Path storage=FabricLoader.getInstance().getGameDir().resolve("human-verification");
 static Path source(Path current,Path legacy){
    return Files.notExists(current)&&!Files.notExists(legacy)?legacy:current;
 }
 static final System.Logger log=System.getLogger("humanverification");
 transient Challenge.Draws draws=new Challenge.Draws();
 Policy config=new Policy(),custom;
 long[] today=new long[7],history=new long[7];
 transient long[] session=new long[7];
 String date=LocalDate.now().toString();
 transient boolean broken;
 static LocalData load(){
    try{
        Path input=source(path,path.resolveSibling("humanverification.json"));
        if(Files.notExists(input))return new LocalData();
        var d=gson.fromJson(Files.readString(input),LocalData.class);
        d.config.migrate();if(d.custom!=null)d.custom.migrate();
        if(d.today.length!=7||d.history.length!=7||d.date==null)throw new IllegalArgumentException("statistics");
        d.midnight();return d;
    }catch(Exception e){log.log(System.Logger.Level.ERROR,"Invalid local data; preserving original, using session defaults",e);var d=new LocalData();d.broken=true;return d;}
 }
 void midnight(){String day=LocalDate.now().toString();if(!day.equals(date)){date=day;today=new long[7];}}
 void record(int i,long count){midnight();session[i]+=count;today[i]+=count;history[i]+=count;}
 boolean save(){
    if(broken)return false;
    try{
       config.validate();Path tmp=Files.createTempFile(path.getParent(),"hv-",".tmp");
       try{
          Files.writeString(tmp,gson.toJson(this));
          Files.move(tmp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);return true;
       }catch(Exception e){
          try{Files.deleteIfExists(tmp);}catch(Exception cleanup){e.addSuppressed(cleanup);}
          throw e;
       }
    }catch(Exception e){log.log(System.Logger.Level.ERROR,"Cannot save local data",e);return false;}
 }
 static Policy copy(Policy from){return gson.fromJson(gson.toJson(from),Policy.class);}
}
