package com.niuqu.humanverification;

import java.util.List;
import net.minecraft.client.renderer.entity.state.*;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.chicken.ChickenVariant;
import net.minecraft.world.entity.animal.cow.CowVariant;
import net.minecraft.world.entity.variant.ModelAndTexture;
import net.minecraft.world.entity.variant.SpawnPrioritySelectors;

final class FeedingPreview {
    private static final String COW="entity/cow/cow_temperate",CHICKEN="entity/chicken/chicken_temperate";
    private static ClientAsset.ResourceTexture baby(String path){
        return new ClientAsset.ResourceTexture(Identifier.withDefaultNamespace(path+"_baby"));
    }
    private static LivingEntityRenderState state(int id){
        LivingEntityRenderState animal=switch(id){
            case 0 -> {
                var cow=new CowRenderState();cow.entityType=EntityTypes.COW;
                cow.variant=new CowVariant(new ModelAndTexture<>(CowVariant.ModelType.NORMAL,Identifier.withDefaultNamespace(COW)),baby(COW),SpawnPrioritySelectors.EMPTY);
                cow.boundingBoxHeight=1.4f;cow.boundingBoxWidth=.9f;yield cow;
            }
            case 1 -> PigPreview.state();
            case 2 -> {
                var chicken=new ChickenRenderState();chicken.entityType=EntityTypes.CHICKEN;
                chicken.variant=new ChickenVariant(new ModelAndTexture<>(ChickenVariant.ModelType.NORMAL,Identifier.withDefaultNamespace(CHICKEN)),baby(CHICKEN),SpawnPrioritySelectors.EMPTY);
                chicken.boundingBoxHeight=.7f;chicken.boundingBoxWidth=.4f;yield chicken;
            }
            case 3 -> {
                var cat=new CatRenderState();cat.entityType=EntityTypes.CAT;
                cat.texture=Identifier.withDefaultNamespace("textures/entity/cat/cat_tabby.png");
                cat.boundingBoxHeight=.7f;cat.boundingBoxWidth=.6f;yield cat;
            }
            default -> throw new IllegalArgumentException("Unknown animal "+id);
        };
        animal.lightCoords=0xf000f0;return animal;
    }
    static EntityPreview.View view(int id){
        float scale=switch(id){case 0->102;case 1->117;case 2->200;default->115;};
        float lift=switch(id){case 0->.72f;case 1->.46f;case 2->.4f;default->.36f;};
        return new EntityPreview.View(()->state(id),scale,lift,2.23f,-.23f,List.of(),List.of());
    }
}
