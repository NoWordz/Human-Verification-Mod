package com.niuqu.humanverification;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import io.github.humbleui.skija.ColorAlphaType;
import io.github.humbleui.skija.ColorType;
import io.github.humbleui.skija.Image;
import io.github.humbleui.skija.ImageInfo;
import io.github.humbleui.types.Rect;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import com.niuqu.humanverification.mixin.PreviewModelAccess;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.UvMapping;
import org.joml.Quaternionf;
import org.joml.Vector4f;

/** A static, screen-owned snapshot. Supply a fresh, fully initialized GUI render state. */
final class EntityPreview implements AutoCloseable {
    record Transform(String path,float x,float y,float z,float pitch,float yaw,float roll,float sx,float sy,float sz){
        ModelPart resolve(ModelPart root){
            if(path.isEmpty())return root;
            for(String name:path.split("/",-1))root=root.getChild(name);
            return root;
        }
        void apply(ModelPart part){
            part.x+=x;part.y+=y;part.z+=z;
            part.xRot+=pitch;part.yRot+=yaw;part.zRot+=roll;
            part.xScale*=sx;part.yScale*=sy;part.zScale*=sz;
        }
    }
    /** An additional material pass over a named part of the submitted model. */
    record Layer(String path,RenderType material,int argb){}
    record View(Supplier<? extends EntityRenderState> state,float scale,float lift,float yaw,float pitch,
                List<Transform> transforms,List<Layer> layers){
        View {transforms=List.copyOf(transforms);layers=List.copyOf(layers);}
    }
    private record Saved(PartPose pose,boolean visible,boolean skip){
        Saved(ModelPart p){this(new PartPose(p.x,p.y,p.z,p.xRot,p.yRot,p.zRot,p.xScale,p.yScale,p.zScale),p.visible,p.skipDraw);}
        void restore(ModelPart p){p.loadPose(pose);p.visible=visible;p.skipDraw=skip;}
    }
    private static final class Submits extends SubmitNodeStorage {
        final IdentityHashMap<ModelPart,Saved> original=new IdentityHashMap<>();
        final View view;
        final EntityRenderState owner;
        boolean base;
        Submits(View view,EntityRenderState owner){this.view=view;this.owner=owner;}
        void restore(){original.forEach((part,pose)->pose.restore(part));}
        @Override public SubmitNodeCollection order(int index){
            var collection=getSubmitsPerOrder().get(index);
            if(collection==null){
                collection=new SubmitNodeCollection(false,seeThrough()){
                    @Override public <S> void submitModel(Model<? super S> model,S state,PoseStack pose,RenderType type,
                            int light,int overlay,int tint,UvMapping uv,int outline){
                        for(var part:model.allParts())original.computeIfAbsent(part,Saved::new);
                        super.submitModel(model,state,pose,type,light,overlay,tint,uv,outline);
                    }
                };
                getSubmitsPerOrder().put(index,collection);
            }
            return collection;
        }
        private <S> Model<S> decorated(Model<? super S> source,Layer layer){
            // Resolve paths before the feature dispatcher begins a frame.
            var targets=view.transforms.stream().map(t->t.resolve(source.root())).toList();
            ModelPart selected=source.root();
            if(layer!=null&&!layer.path.isEmpty())for(String name:layer.path.split("/",-1))selected=selected.getChild(name);
            ModelPart target=selected;
            return new Model<S>(source.root(),source.renderType()){
                @Override public void setupAnim(S state){
                    restore();
                    source.setupAnim(state);
                    for(int i=0;i<targets.size();i++)view.transforms.get(i).apply(targets.get(i));
                    if(layer!=null&&!layer.path.isEmpty()){
                        for(var part:allParts())if(part!=target)part.skipDraw=true;
                    }
                }
            };
        }
        @Override public <S> void submitModel(Model<? super S> model,S state,PoseStack pose,RenderType type,
                                               int light,int overlay,int tint,UvMapping uv,int outline){
            if(base||state!=owner){super.submitModel(model,state,pose,type,light,overlay,tint,uv,outline);return;}
            base=true;
            super.submitModel(decorated(model,null),state,pose,type,light,overlay,tint,uv,outline);
            int order=1;
            for(var layer:view.layers)order(order++).submitModel(decorated(model,layer),state,pose,layer.material,
                    light,overlay,layer.argb,uv,0);
        }
    }
    private final View view;
    private final int size;
    private Image image;
    private Object models;
    private int generation;
    private boolean closed;
    private volatile byte[] pixels;
    private volatile RuntimeException failure;
    private boolean pending;
    EntityPreview(View view,int size){
        if(size<=0||size>2048)throw new IllegalArgumentException("preview size: "+size);
        this.view=view;this.size=size;
    }
    boolean ready(){return image!=null;}
    void prepare(){
        RenderSystem.assertOnRenderThread();
        if(closed)throw new IllegalStateException("Closed preview");
        var mc=Minecraft.getInstance();
        if(models!=mc.getEntityModels()){
            invalidate();models=mc.getEntityModels();
        }
        if(failure!=null)throw failure;
        if(image!=null)return;
        if(pixels!=null){
            image=Image.makeRasterFromBytes(new ImageInfo(size,size,ColorType.RGBA_8888,ColorAlphaType.PREMUL),pixels,size*4L);
            pixels=null;pending=false;return;
        }
        if(pending)return;
        var state=Objects.requireNonNull(view.state.get());
        Objects.requireNonNull(state.entityType,"preview entity type");
        var queue=new Submits(view,state);
        var camera=new CameraRenderState();
        camera.orientation=new Quaternionf().rotateY((float)Math.PI);
        var pose=new PoseStack();
        pose.translate(size/2f,size/2f,0);
        pose.scale(view.scale,view.scale,-view.scale);
        pose.translate(0,view.lift,0);
        pose.rotate(new Quaternionf().rotateZ((float)Math.PI).rotateX(view.pitch).rotateY(view.yaw));
        var previous=RenderSystem.getProjectionMatrixBuffer();
        var type=RenderSystem.getProjectionType();
        var lights=RenderSystem.getShaderLights();
        var renderer=mc.getEntityRenderDispatcher().getRenderer(state);
        var previousModel=renderer instanceof LivingEntityRenderer<?,?,?> living?living.getModel():null;
        var target=new TextureTarget("HV preview",size,size,GpuFormat.RGBA8_UNORM,GpuFormat.D32_FLOAT);
        try(var matrix=new ProjectionMatrixBuffer("HV preview")){
            var projection=new Projection();projection.setupOrtho(-1000,1000,size,size,true);
            RenderSystem.setProjectionMatrix(matrix.getBuffer(projection),ProjectionType.ORTHOGRAPHIC);
            mc.gameRenderer.lighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
            mc.getEntityRenderDispatcher().submit(state,camera,0,0,0,pose,queue);
            if(!queue.base&&(!view.transforms.isEmpty()||!view.layers.isEmpty()))
                throw new IllegalArgumentException("Renderer did not submit a transformable model: "+state.entityType);
            var encoder=RenderSystem.getDevice().createCommandEncoder();
            try(var features=new FeatureRenderDispatcher(mc.gameRenderer.renderBuffers(),mc.getModelManager(),mc.getAtlasManager(),mc.font,mc.gameRenderer.gameRenderState());
                var frame=features.prepareFrame(queue);
                var pass=encoder.createRenderPass(()->"HV preview",target.getColorTextureView(),Optional.of(new Vector4f(0,0,0,0)),
                        target.getDepthTextureView(),OptionalDouble.of(0))){
                RenderSystem.bindDefaultUniforms(pass);
                FeatureRenderDispatcher.renderAllFeatures(pass,frame);
            }
            readback(target);
        }finally{
            queue.restore();
            if(previousModel!=null)((PreviewModelAccess)renderer).hv$restoreModel(previousModel);
            RenderSystem.setShaderLights(lights);RenderSystem.setProjectionMatrix(previous,type);
            target.destroyBuffers();
        }
    }
    private void readback(TextureTarget target){
        int ticket=generation;
        var device=RenderSystem.getDevice();
        var buffer=device.createBuffer(()->"HV preview read",GpuBuffer.USAGE_MAP_READ|GpuBuffer.USAGE_COPY_DST,size*size*4L);
        pending=true;
        try{
            device.createCommandEncoder().copyTextureToBuffer(target.getColorTexture(),buffer,0,()->{
                try(buffer;var mapped=buffer.map(true,false)){
                    byte[] data=new byte[size*size*4];
                    for(int y=0;y<size;y++)mapped.data().get(y*size*4,data,(size-1-y)*size*4,size*4);
                    synchronized(this){if(ticket==generation)pixels=data;}
                }catch(RuntimeException ex){synchronized(this){if(ticket==generation)failure=ex;}}
            },0);
        }catch(RuntimeException ex){pending=false;buffer.close();throw ex;}
    }
    void draw(Panel panel,Hit bounds){
        if(image!=null)panel.c.drawImageRect(image,Rect.makeXYWH(bounds.x(),bounds.y(),bounds.w(),bounds.h()));
    }
    synchronized void invalidate(){
        generation++;pending=false;pixels=null;failure=null;
        if(image!=null){image.close();image=null;}
    }
    @Override public void close(){closed=true;invalidate();}
}
