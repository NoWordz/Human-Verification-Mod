package com.niuqu.humanverification;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.*;
import java.nio.file.*;
import java.util.*;
import java.io.IOException;

final class Timings {
    private static final class Sample {
        String name;
        long cpu,frame,gpu;
    }
    private final List<Sample> samples=new ArrayList<>();
    private final Sample[] pending=new Sample[16];
    private final GpuQueryPool pool;
    private final float period;
    Timings(boolean instrument){
        pool=instrument?RenderSystem.getDevice().createTimestampQueryPool(32):null;
        period=instrument?RenderSystem.getDevice().getDeviceInfo().timestampPeriod():0;
    }
    private CommandEncoder encoder;
    private int slot;
    private long start,last;
    private Sample previous;
    // Adjacent runTick tails include presentation, pacing and game logic.
    void frame(){
        long now=System.nanoTime();
        if(previous!=null)previous.frame=now-last;
        last=now;
        previous=null;
        if(scene==null)return;
        previous=new Sample();previous.name=scene;samples.add(previous);
    }
    private Sample current;
    String scene;
    void poll(){
        if(pool==null)return;
        for(int i=0;i<pending.length;i++)if(pending[i]!=null){
            var pair=pool.getValues(i*2,2);
            if(pair[0].isPresent()&&pair[1].isPresent()){
                pending[i].gpu=Math.round((pair[1].getAsLong()-pair[0].getAsLong())*(double)period);
                pending[i]=null;
            }
        }
    }
    void mark(boolean before){
        if(before){
            poll();
            current=previous;
            if(current==null)return;
            slot=(slot+1)%pending.length;
            if(pending[slot]==null){
                encoder=RenderSystem.getDevice().createCommandEncoder();
                encoder.writeTimestamp(pool,slot*2);
            }
            // Wall time around GameRenderer.render(), excluding our timestamp writes.
            start=System.nanoTime();
        }else if(current!=null){
            current.cpu=System.nanoTime()-start;
            if(encoder!=null){
                encoder.writeTimestamp(pool,slot*2+1);
                pending[slot]=current;encoder=null;
            }
        }
    }
    void save(Path dir)throws IOException{
        poll();if(pool!=null)pool.close();
        var rows=new ArrayList<String>();rows.add(pool==null?"scene,frame_ns":"scene,cpu_ns,gpu_ns,frame_ns");
        var byScene=new LinkedHashMap<String,List<Sample>>();
        for(var s:samples){
            rows.add(pool==null?s.name+","+s.frame:s.name+","+s.cpu+","+s.gpu+","+s.frame);
            byScene.computeIfAbsent(s.name,k->new ArrayList<>()).add(s);
        }
        Files.write(dir.resolve("frames.csv"),rows);
        rows.clear();rows.add("scene,metric,n,total,p50_ns,p95_ns,p99_ns");
        for(var e:byScene.entrySet())for(String key:pool==null?List.of("frame"):List.of("cpu","gpu","frame")){
            long[] a=e.getValue().stream().mapToLong(s->switch(key){case "cpu"->s.cpu;case "gpu"->s.gpu;default->s.frame;}).filter(x->x>0).sorted().toArray();
            int n=a.length;
            rows.add(e.getKey()+","+key+","+n+","+e.getValue().size()+","+(n==0?",,":a[(n-1)/2]+","+a[(95*n-1)/100]+","+a[(99*n-1)/100]));
        }
        Files.write(dir.resolve("percentiles.csv"),rows);
    }
}
