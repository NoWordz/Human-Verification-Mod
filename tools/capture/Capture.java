import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

public class Capture {
    static final long SEED=612193;
    static Minecraft mc;
    static void client(Runnable r){ mc.submit(r).join(); }
    public static void main(String[] args){
        Thread.ofPlatform().daemon().start(()->{
            try {run();} catch(Throwable t){t.printStackTrace();}
        });
        net.minecraft.client.main.Main.main(args);
    }
    static void run() throws Exception {
        while((mc=Minecraft.getInstance())==null || mc.gui==null || !(mc.gui.screen() instanceof TitleScreen)) Thread.sleep(200);
        Thread.sleep(2500);
        client(()->mc.createWorldOpenFlows().createFreshLevel("Capture-"+System.currentTimeMillis(),
            new LevelSettings("Capture",GameType.SPECTATOR,LevelSettings.DifficultySettings.DEFAULT,true,WorldDataConfiguration.DEFAULT),
            new WorldOptions(SEED,true,false),WorldPresets::createNormalWorldDimensions,mc.gui.screen()));
        while(mc.player==null || mc.gui.screen()!=null)Thread.sleep(200);
        client(()->{if(!mc.gui.hud.isHidden())mc.gui.hud.toggle();});
        var server=mc.getSingleplayerServer();
        var level=server.overworld();
        var keys=List.of(Biomes.ICE_SPIKES,Biomes.MUSHROOM_FIELDS,Biomes.BAMBOO_JUNGLE,Biomes.ERODED_BADLANDS,Biomes.SUNFLOWER_PLAINS,Biomes.FROZEN_OCEAN);
        int id=0;
        for(int n=0;n<10;n++)for(int k=0;k<keys.size();k++){
            var key=keys.get(k);
            var origin=new BlockPos(16384*n,72,12000*k);
            var found=server.submit(()->level.findClosestBiome3d(b->b.is(key),origin,7200,64,64)).join();
            if(found==null)continue;
            var pos=found.getFirst();
            int x=pos.getX(),z=pos.getZ();
            System.out.println("SITE "+key+" "+pos);
            for(int i=0;i<10;i++){
                float yaw=i*36, pitch=i%2==0?21:33;
                double angle=Math.toRadians(yaw), radius=i%2==0?13:21;
                double cx=x+.5+radius*Math.sin(angle),cz=z+.5-radius*Math.cos(angle);
                int cy=server.submit(()->{
                    int h=level.getHeight(Heightmap.Types.WORLD_SURFACE,x,z);
                    int y=Math.max(h+9,level.getHeight(Heightmap.Types.WORLD_SURFACE,(int)Math.floor(cx),(int)Math.floor(cz))+5);
                    server.getPlayerList().getPlayers().getFirst().teleportTo(level,cx,y,cz,Set.of(),yaw,pitch,true);
                    return y;
                }).join();
                Thread.sleep(i==0?4800:650);
                String file="wild8_"+(++id)+".png";
                var done=new CompletableFuture<Void>();
                client(()->Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(),img->{
                    try(img){img.writeToFile(Path.of(file));done.complete(null);}catch(Exception e){done.completeExceptionally(e);}
                }));
                done.get(10,TimeUnit.SECONDS);
                Files.writeString(Path.of("raw.tsv"),file+"	"+SEED+":"+x+":"+z+"	"+(24+k)+"	("+cx+", "+cy+", "+cz+") "+yaw+" "+pitch+"	default"+System.lineSeparator(),StandardOpenOption.CREATE,StandardOpenOption.APPEND);
            }
        }
        client(mc::stop);
    }
}
