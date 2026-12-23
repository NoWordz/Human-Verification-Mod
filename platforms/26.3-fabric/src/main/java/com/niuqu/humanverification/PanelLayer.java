package com.niuqu.humanverification;

import com.atom.lib.client.render.BorrowedFramePainter;
import com.atom.lib.client.render.GuiTextureLayer;
import com.atom.lib.client.render.MinecraftRenderBridge;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import io.github.humbleui.skija.*;
import io.github.humbleui.types.Rect;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import net.minecraft.client.Minecraft;

public final class PanelLayer implements AutoCloseable {
    private GuiTextureLayer layer;
    private GpuTextureView view;
    private RuntimeEffect effect;

    public boolean enabled() { return MinecraftRenderBridge.usesVulkan(); }
    public boolean pending() { return view!=null; }
    public boolean matches(GpuTextureView texture) { return view==texture; }
    public void reserve() {
        if (!enabled()) return;
        if (layer==null) layer=new GuiTextureLayer("Human Verification");
        view=layer.reserveReplacement(Minecraft.getInstance().gameRenderer.gameRenderState().guiRenderState);
    }

    void paint(HvShell.Frame frame, int amount, BorrowedFramePainter painter) {
        if (!enabled()) {
            MinecraftRenderBridge.get().drawFrame(painter);
            return;
        }
        view=null;
        if (amount>0 && frame.strength()>0) {
            try (var base=layer.captureVulkanReplacementBase()) {
                if (base!=null) layer.drawVulkanBackdrop((canvas,access)->
                        blur(canvas,access.context(),base,frame,amount));
            }
        }
        layer.prepareVulkanReplacementColor();
        layer.draw(painter);
    }

    // Same five samples, physical spacing and downsample grid as HvFilter.
    private void blur(Canvas canvas, DirectContext context, Image base, HvShell.Frame frame, int amount) {
        if (effect==null) effect=RuntimeEffect.makeForShader("""
            uniform shader src;
            uniform float4 grid;
            half4 main(float2 p) {
                float2 uv=p*grid.xy, d=grid.zw, e=float2(d.x,-d.y);
                return half4((src.eval(uv)+src.eval(uv+d)+src.eval(uv-d)+src.eval(uv+e)+src.eval(uv-e)).rgb*0.2,1);
            }
            """);
        int div=frame.downsample(), w=Math.ceilDiv(base.getWidth(),div), h=Math.ceilDiv(base.getHeight(),div);
        var info=new ImageInfo(w,h,ColorType.RGBA_8888,ColorAlphaType.OPAQUE);
        try (var a=Surface.makeRenderTarget(context,false,info,1,SurfaceOrigin.TOP_LEFT,null);
             var b=Surface.makeRenderTarget(context,false,info,1,SurfaceOrigin.TOP_LEFT,null);
             var paint=new Paint().setBlendMode(BlendMode.SRC)) {
            Surface dest=a;
            for (int i=0;i<frame.passes();i++) {
                float r=(2f+i*1.5f)*frame.radius()*amount/2f/(i==0?1:div);
                var data=ByteBuffer.allocate(16).order(ByteOrder.nativeOrder());
                data.putFloat(i==0?(float)base.getWidth()/w:1).putFloat(i==0?(float)base.getHeight()/h:1).putFloat(r).putFloat(r);
                try (var snapshot=i==0?null:(dest==a?b:a).makeImageSnapshot();
                     var child=(i==0?base:snapshot).makeShader(FilterTileMode.CLAMP,FilterTileMode.CLAMP,SamplingMode.LINEAR,null);
                     var uniforms=Data.makeFromBytes(data.array());
                     var shader=effect.makeShader(uniforms,new Shader[]{child})) {
                    dest.getCanvas().drawPaint(paint.setShader(shader));
                    paint.setShader(null);
                }
                dest=dest==a?b:a;
            }
            try (var image=(dest==a?b:a).makeImageSnapshot()) {
                canvas.drawImageRect(image,Rect.makeWH(w,h),Rect.makeWH(base.getWidth(),base.getHeight()),
                        SamplingMode.LINEAR,paint.setAlphaf(frame.strength()),true);
            }
        }
    }

    public void close() {
        view=null;
        if (layer!=null) { layer.close(); layer=null; }
        if (effect!=null) { effect.close(); effect=null; }
    }
}
