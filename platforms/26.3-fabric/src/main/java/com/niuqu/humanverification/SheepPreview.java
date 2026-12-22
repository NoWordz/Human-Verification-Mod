package com.niuqu.humanverification;

import java.util.List;
import net.minecraft.client.renderer.entity.state.SheepRenderState;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;

/** Both snapshots go through the vanilla sheep renderer, including its wool layer. */
final class SheepPreview implements AutoCloseable {
    private static EntityPreview view(DyeColor color){
        return new EntityPreview(new EntityPreview.View(()->{
            var state=new SheepRenderState();
            state.entityType=EntityTypes.SHEEP;state.woolColor=color;
            state.lightCoords=0xf000f0;state.boundingBoxHeight=1.3f;state.boundingBoxWidth=.9f;
            return state;
        },122,.66f,(float)Math.PI,-.12f,List.of(),List.of()),256);
    }
    private final EntityPreview white=view(DyeColor.WHITE),pink=view(DyeColor.PINK);
    void prepare(){white.prepare();pink.prepare();}
    boolean ready(){return white.ready()&&pink.ready();}
    void draw(Panel p,int x,int y,boolean star){
        if(!ready())return;
        (star?pink:white).draw(p,new Hit(x-48,y-48,96,96));
        if(star){
            int black=0xff161422;
            p.box(x-11,y-24,22,2,black);
            for(int dx:new int[]{-10,1}){
                p.box(x+dx,y-23,9,5,black);p.box(x+dx+1,y-18,7,1,black);
                p.box(x+dx+2,y-22,3,1,0xffbebacf);
            }
        }
    }
    public void close(){white.close();pink.close();}
}
