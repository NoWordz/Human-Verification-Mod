package com.niuqu.humanverification;

import com.atom.lib.client.render.GlContext;
import com.atom.lib.client.render.GlStateScope;
import com.atom.lib.client.render.SkijaRenderBridge;
import org.lwjgl.opengl.GL;
import static org.lwjgl.opengl.GL33C.*;

/** Two downsampled targets; the last pass is reusable while only opacity changes. */
final class HvFilter implements AutoCloseable {
    private record Key(int source, int width, int height, int divisor, int passes, float radius, long revision) {}
    private Key cached;
    private boolean closed;
    private final int[] textures = new int[2];
    private int program, vao, fbo, sampler, offset, opacity, w, h;
    private final long context = GlContext.current();
    private final boolean indexed = GL.getCapabilities().OpenGL41 || GL.getCapabilities().GL_ARB_viewport_array;

    private static int shader(int type, String text) {
        int id = glCreateShader(type);
        glShaderSource(id, text);
        glCompileShader(id);
        if (glGetShaderi(id, GL_COMPILE_STATUS) == GL_FALSE) {
            String error = glGetShaderInfoLog(id);
            glDeleteShader(id);
            throw new IllegalStateException(error);
        }
        return id;
    }

    private void init() {
        program = glCreateProgram();
        int vertex = shader(GL_VERTEX_SHADER, """
            #version 330 core
            out vec2 uv;
            void main(){
                uv = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
                gl_Position = vec4(uv * 2.0 - 1.0, 0.0, 1.0);
            }
            """);
        glAttachShader(program, vertex);
        glDeleteShader(vertex);
        int fragment = shader(GL_FRAGMENT_SHADER, """
            #version 330 core
            in vec2 uv;
            uniform sampler2D src;
            uniform float radius, opacity;
            out vec4 color;
            void main(){
                if (radius == 0.0) {
                    color = vec4(texture(src,uv).rgb, opacity);
                    return;
                }
                vec2 d = vec2(radius) / vec2(textureSize(src,0));
                vec2 e = vec2(d.x,-d.y);
                vec3 sum = texture(src,uv).rgb + texture(src,uv+d).rgb + texture(src,uv-d).rgb
                         + texture(src,uv+e).rgb + texture(src,uv-e).rgb;
                color = vec4(sum * 0.2, 1.0);
            }
            """);
        glAttachShader(program, fragment);
        glDeleteShader(fragment);
        glLinkProgram(program);
        if (glGetProgrami(program, GL_LINK_STATUS) == GL_FALSE)
            throw new IllegalStateException(glGetProgramInfoLog(program));
        offset = glGetUniformLocation(program, "radius");
        opacity = glGetUniformLocation(program, "opacity");
        vao = glGenVertexArrays();
        fbo = glGenFramebuffers();
        sampler = glGenSamplers();
        glSamplerParameteri(sampler, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glSamplerParameteri(sampler, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glSamplerParameteri(sampler, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glSamplerParameteri(sampler, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        glGenTextures(textures);
    }

    private void attach(int texture) {
        glFramebufferTexture2D(GL_DRAW_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, texture, 0);
        int status = glCheckFramebufferStatus(GL_DRAW_FRAMEBUFFER);
        if (status != GL_FRAMEBUFFER_COMPLETE) throw new IllegalStateException("Kawase framebuffer: " + status);
    }

    private void viewport(int width, int height) {
        if (indexed) org.lwjgl.opengl.GL41C.glViewportIndexedf(0, 0, 0, width, height);
        else glViewport(0, 0, width, height);
    }

    private void checkContext() {
        if (context == 0 || GlContext.current() != context) throw new IllegalStateException("Wrong GL context");
        SkijaRenderBridge.assertOutsideSkijaPass();
    }

    /** Returns the number of filter passes actually submitted, excluding composition. */
    int render(int source, int width, int height, HvShell.Frame frame, long revision) {
        return render(source,width,height,frame,revision,1f);
    }
    int render(int source,int width,int height,HvShell.Frame frame,long revision,float multiplier) {
        if (closed) throw new IllegalStateException("Kawase filter already closed");
        if (frame.strength() <= 0) return 0;
        checkContext();
        Key key = new Key(source,width,height,frame.downsample(),frame.passes(),frame.radius()*multiplier,revision);
        boolean reuse = revision != HvKawase.DYNAMIC && key.equals(cached);
        try (var ignored = GlStateScope.captureBackdrop()) {
            if (program == 0) init();
            glActiveTexture(GL_TEXTURE0);
            glBindSampler(0, sampler);
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER, fbo);
            glBindVertexArray(vao);
            glUseProgram(program);
            if (indexed) glDisablei(GL_SCISSOR_TEST, 0); else glDisable(GL_SCISSOR_TEST);
            for (int cap : new int[]{GL_DEPTH_TEST, GL_STENCIL_TEST, GL_CULL_FACE, GL_RASTERIZER_DISCARD,
                    GL_FRAMEBUFFER_SRGB, GL_DITHER, GL_SAMPLE_ALPHA_TO_COVERAGE, GL_SAMPLE_COVERAGE,
                    GL_SAMPLE_MASK, GL_COLOR_LOGIC_OP, GL_BLEND}) glDisable(cap);
            for (int i = glGetInteger(GL_MAX_CLIP_DISTANCES); i > 0; i--) glDisable(GL_CLIP_DISTANCE0 + i - 1);
            glPolygonMode(GL_FRONT_AND_BACK, GL_FILL);
            glColorMask(true,true,true,true);
            if (!reuse) {
                cached = null;
                int sw = Math.ceilDiv(width,key.divisor), sh = Math.ceilDiv(height,key.divisor);
                if (w != sw || h != sh) {
                    glBindBuffer(GL_PIXEL_UNPACK_BUFFER, 0);
                    for (int texture : textures) {
                        glBindTexture(GL_TEXTURE_2D, texture);
                        glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,sw,sh,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);
                    }
                    w = sw;
                    h = sh;
                }
                viewport(w,h);
                int input = source;
                for (int i = 0; i < key.passes; i++) {
                    int output = textures[i & 1];
                    attach(output);
                    glBindTexture(GL_TEXTURE_2D, input);
                    glUniform1f(offset, (2f + i * 1.5f) * key.radius / (i == 0 ? 1 : key.divisor));
                    glDrawArrays(GL_TRIANGLES, 0, 3);
                    input = output;
                }
                cached = key;
            }
            attach(source);
            viewport(width,height);
            glBindTexture(GL_TEXTURE_2D, textures[(key.passes-1) & 1]);
            glEnable(GL_BLEND);
            glBlendEquation(GL_FUNC_ADD);
            glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
            glColorMask(true,true,true,false);
            glUniform1f(offset,0);
            glUniform1f(opacity,frame.strength());
            glDrawArrays(GL_TRIANGLES,0,3);
            glFramebufferTexture2D(GL_DRAW_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, 0, 0);
            return reuse ? 0 : key.passes;
        }
    }

    @Override public void close() {
        if (closed) return;
        if (program == 0) {
            closed = true;
            return;
        }
        long current = GlContext.current();
        if (current != context) {
            // GL names may refer to unrelated objects here. The owner will reclaim them on teardown.
            closed = true;
            System.getLogger("humanverification").log(System.Logger.Level.WARNING,
                "Skipping Kawase deletion outside owning GL context: owner=" + context + ", current=" + current);
            return;
        }
        SkijaRenderBridge.assertOutsideSkijaPass();
        closed = true;
        glDeleteFramebuffers(fbo);
        glDeleteTextures(textures);
        glDeleteSamplers(sampler);
        glDeleteVertexArrays(vao);
        glDeleteProgram(program);
    }
}
