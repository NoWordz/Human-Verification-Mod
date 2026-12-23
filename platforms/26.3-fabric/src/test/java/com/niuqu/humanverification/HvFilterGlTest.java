package com.niuqu.humanverification;

import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL33C.*;
import static org.junit.jupiter.api.Assertions.*;

class HvFilterGlTest {
    @Test void closeWithDetachedContextDoesNotInterruptCleanup() {
        assertTrue(glfwInit());
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        long window = glfwCreateWindow(64,64,"HV teardown",0,0);
        try {
            assertNotEquals(0,window);
            glfwMakeContextCurrent(window);
            GL.createCapabilities();
            var shell = new HvShell();
            shell.open(0);
            var frame = shell.frame(1000,HvShell.Mode.FULL);
            int texture = glGenTextures();
            glBindTexture(GL_TEXTURE_2D,texture);
            glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,64,64,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);
            var filter = new HvFilter();
            assertEquals(frame.passes(),filter.render(texture,64,64,frame,1));
            glDeleteTextures(texture);
            glfwMakeContextCurrent(0);
            GL.setCapabilities(null);
            assertThrows(IllegalStateException.class, () -> filter.render(texture,64,64,frame,1));
            assertDoesNotThrow(filter::close);
        } finally {
            GL.setCapabilities(null);
            if (window != 0) glfwDestroyWindow(window);
            glfwTerminate();
        }
    }

    @Test void realShaderAndCache() {
        assertTrue(glfwInit());
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        long window = glfwCreateWindow(64,64,"HV offscreen",0,0);
        try {
            assertNotEquals(0,window);
            glfwMakeContextCurrent(window);
            GL.createCapabilities();
            System.out.println(glGetString(GL_RENDERER));
            int texture = glGenTextures();
            glBindTexture(GL_TEXTURE_2D,texture);
            var pixels = java.nio.ByteBuffer.allocateDirect(64*64*4);
            for(int i=0;i<4096;i++) {
                pixels.put(i*4,(byte)(i%64 < 32 ? 255 : 0));
                pixels.put(i*4+3,(byte)77);
            }
            glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,64,64,0,GL_RGBA,GL_UNSIGNED_BYTE,pixels);
            glEnable(GL_SCISSOR_TEST);
            glScissor(0,0,1,1);
            glViewport(1,2,3,4);
            try (var filter = new HvFilter()) {
                HvShell shell = new HvShell();
                shell.open(0);
                var full = shell.frame(1000,HvShell.Mode.FULL);
                assertEquals(full.passes(),filter.render(texture,64,64,full,1));
                assertEquals(texture,glGetInteger(GL_TEXTURE_BINDING_2D));
                assertTrue(glIsEnabled(GL_SCISSOR_TEST));
                int[] viewport = new int[4];
                glGetIntegerv(GL_VIEWPORT,viewport);
                assertArrayEquals(new int[]{1,2,3,4},viewport);
                glGetTexImage(GL_TEXTURE_2D,0,GL_RGBA,GL_UNSIGNED_BYTE,pixels);
                int edge = (32*64+32)*4;
                assertTrue((pixels.get(edge)&255)>0 && (pixels.get(edge)&255)<255);
                assertEquals(77,pixels.get(edge+3));
                assertEquals(0,filter.render(texture,64,64,full,1));
                assertEquals(full.passes(),filter.render(texture,64,64,full,2));
                var low = shell.frame(1001,HvShell.Mode.OFF);
                assertEquals(0,filter.render(texture,64,64,low,2));
                for (int i=0;i<2;i++) assertEquals(low.passes(),filter.render(texture,64,64,low,HvKawase.DYNAMIC));
                assertEquals(full.passes(),filter.render(texture,64,64,shell.frame(1002,HvShell.Mode.OFF),2));
                glDisable(GL_SCISSOR_TEST);
                for (int height : new int[]{720,1080,1440,2160}) {
                    int width = height*16/9;
                    glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,width,height,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);
                    benchmark(filter,texture,width,height,full,HvKawase.DYNAMIC);
                    benchmark(filter,texture,width,height,low,HvKawase.DYNAMIC);
                    benchmark(filter,texture,width,height,full,3);
                }
                assertEquals(GL_NO_ERROR,glGetError());
                filter.close();
                filter.close();
                assertEquals(GL_NO_ERROR,glGetError(),"Repeated close must not delete stale names");
                assertThrows(IllegalStateException.class, () -> filter.render(texture,64,64,full,1));
            } finally { glDeleteTextures(texture); }
        } finally {
            GL.setCapabilities(null);
            if (window != 0) glfwDestroyWindow(window);
            glfwTerminate();
        }
    }

    // Synchronous query isolates the pass. No swap, game workload or frame pacing.
    private static void benchmark(HvFilter filter, int texture, int width, int height,
                                  HvShell.Frame frame, long revision) {
        int query = glGenQueries();
        long[] cpu = new long[120], gpu = new long[120];
        try {
            for (int i=-30; i<cpu.length; i++) {
                glBeginQuery(GL_TIME_ELAPSED,query);
                long start = System.nanoTime();
                int passes = filter.render(texture,width,height,frame,revision);
                long nanos = System.nanoTime()-start;
                glEndQuery(GL_TIME_ELAPSED);
                long elapsed = glGetQueryObjectui64(query,GL_QUERY_RESULT);
                if (i>=0) {
                    assertEquals(revision == HvKawase.DYNAMIC ? frame.passes() : 0,passes);
                    cpu[i]=nanos;
                    gpu[i]=elapsed;
                }
            }
            System.out.printf("%dp %s %s CPU(us) %s GPU(us) %s%n", height,frame.mode(),
                revision == HvKawase.DYNAMIC ? "dynamic" : "cached", percentiles(cpu),percentiles(gpu));
        } finally { glDeleteQueries(query); }
    }

    private static String percentiles(long[] values) {
        java.util.Arrays.sort(values);
        return java.util.stream.IntStream.of(50,95,99)
            .mapToObj(p -> Long.toString(values[Math.ceilDiv(values.length*p,100)-1]/1000))
            .collect(java.util.stream.Collectors.joining("/"));
    }
}
