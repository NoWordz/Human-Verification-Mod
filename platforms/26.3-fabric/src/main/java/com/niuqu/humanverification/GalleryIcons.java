package com.niuqu.humanverification;

import io.github.humbleui.skija.*;
import io.github.humbleui.skija.svg.SVGDOM;
import java.util.*;
import java.io.*;

final class GalleryIcons implements AutoCloseable {
    private static final String[] ICONS="check grid refresh split turn slide shield target order number item/cookie item/honeycomb item/cod swap letter item/diamond item/enchanted_book item/rotten_flesh item/ender_pearl item/bell item/compass_00 pair pen block/bricks item/book item/gunpowder scale sort link item/goat_horn item/emerald item/map item/ender_eye item/water_bucket item/flint_and_steel item/copper_ingot item/spyglass item/porkchop item/iron_pickaxe block/crafting_table_top item/redstone item/water_bucket block/lectern_front block/sand block/red_wool item/diamond_pickaxe item/slime_ball block/oak_log block/obsidian save".split(" ");
    private final Map<String,SVGDOM> paths=new HashMap<>();
    private final Panel p;
    GalleryIcons(Panel p){this.p=p;}
    void draw(int id,int x,int y,int size){
        String key=id<0?"lock":ICONS[id];
        if(key.contains("/"))p.variant.image(key,x,y,size);
        else svg(key,x,y,size);
    }
    void svg(String key,int x,int y,int size){
        SVGDOM icon=paths.computeIfAbsent(key,name->{
            try(var stream=Objects.requireNonNull(getClass().getResourceAsStream("/assets/humanverification/icons/"+name+".svg"));
                Data bytes=Data.makeFromBytes(stream.readAllBytes())){return new SVGDOM(bytes);}
            catch(IOException ex){throw new UncheckedIOException(ex);}
        });
        p.c.save();
        try{p.c.translate(x-size*.5f,y-size*.5f);icon.setContainerSize(size,size);icon.render(p.c);}
        finally{p.c.restore();}
    }
    public void close(){paths.values().forEach(SVGDOM::close);paths.clear();}
}
