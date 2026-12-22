package com.niuqu.humanverification;

import io.github.humbleui.skija.*;
import io.github.humbleui.skija.svg.SVGDOM;
import java.util.*;
import java.io.*;

final class GalleryIcons implements AutoCloseable {
    private static final String[] ICONS="check grid refresh split turn slide shield target order item/ender_pearl item/cookie item/honeycomb item/cod swap letter item/diamond item/enchanted_book item/rotten_flesh item/ender_pearl item/bell block/piston_top item/bundle item/redstone block/bricks block/diamond_ore item/gunpowder item/coal sort item/wheat item/goat_horn item/emerald item/map item/ender_eye item/water_bucket item/flint_and_steel item/copper_ingot item/spyglass item/porkchop item/iron_pickaxe block/crafting_table_top item/redstone item/water_bucket block/lectern_front block/sand block/red_wool item/diamond_pickaxe item/slime_ball block/oak_log block/obsidian save block/pink_wool block/torch block/iron_block block/lectern_front block/gilded_blackstone item/hopper block/obsidian item/diamond block/red_wool item/oak_door item/name_tag block/stone item/golden_boots item/milk_bucket item/water_bucket item/experience_bottle item/enchanted_book block/bookshelf block/tnt_side item/lava_bucket item/bundle".split(" ");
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
