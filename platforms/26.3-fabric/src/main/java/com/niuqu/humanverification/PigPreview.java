package com.niuqu.humanverification;

import java.util.List;
import net.minecraft.client.renderer.entity.state.PigRenderState;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.PigVariant;
import net.minecraft.world.entity.variant.ModelAndTexture;
import net.minecraft.world.entity.variant.SpawnPrioritySelectors;
import static com.niuqu.humanverification.EntityPreview.Transform;

/** Two cached views, shared by the nine cells. No world, entity instance or custom geometry. */
final class PigPreview implements AutoCloseable {
    private static final PigVariant TEMPERATE=new PigVariant(
        new ModelAndTexture<>(PigVariant.ModelType.NORMAL,Identifier.withDefaultNamespace("entity/pig/pig_temperate")),
        new ClientAsset.ResourceTexture(Identifier.withDefaultNamespace("entity/pig/pig_temperate_baby")),
        SpawnPrioritySelectors.EMPTY);
    private static PigRenderState state(){
        var pig=new PigRenderState();
        pig.entityType=EntityTypes.PIG; pig.variant=TEMPERATE;
        pig.lightCoords=0xf000f0; pig.boundingBoxHeight=.9f; pig.boundingBoxWidth=.9f;
        return pig;
    }
    private static Transform move(String part,float y,float z){
        return new Transform(part,0,y,z,0,0,0,1,1,1);
    }
    // The vanilla torso is rotated 90° around X: its local Y is length, local Z is height.
    private static final List<Transform> SWAP=List.of(
        new Transform("body",0,-7,-1,0,0,0,1,.5f,2),
        // Head center (0,-2,0): its underside meets the torso top at Y=2.
        move("head",-14,10),
        move("right_front_leg",0,3),move("left_front_leg",0,3),
        move("right_hind_leg",0,-5),move("left_hind_leg",0,-5));
    private static EntityPreview view(boolean swap){
        return new EntityPreview(new EntityPreview.View(PigPreview::state,swap?104:117,swap?.94f:.46f,
            2.23f,-.23f,swap?SWAP:List.of(),List.of()),256);
    }
    final EntityPreview normal=view(false),swapped=view(true);
    boolean ready(){return normal.ready()&&swapped.ready();}
    void prepare(){normal.prepare();swapped.prepare();}
    void draw(Panel p,int x,int y,boolean odd,boolean flip){
        if(!ready())return;
        p.c.save();
        try{
            p.c.translate(x,y);
            if(flip)p.c.scale(-1,1);
            (odd?swapped:normal).draw(p,new Hit(-44,-44,88,88));
        }finally{p.c.restore();}
    }
    @Override public void close(){normal.close();swapped.close();}
}
