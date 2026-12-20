package com.niuqu.humanverification;

import java.util.Arrays;

/** Presentation only. Reversals start at the current interpolated value. */
final class PanelMotion {
    private final float[] from = new float[144], goal = new float[144];
    private final long[] since = new long[144];
    long time;
    boolean enabled, held;
    int x, y;

    void clear() {
        Arrays.fill(from, 0);
        Arrays.fill(goal, 0);
    }

    static float ease(long elapsed, int duration) {
        float u = 1 - Math.clamp(elapsed / (float)duration, 0f, 1f);
        return 1 - u*u*u;
    }

    float tween(int id, boolean active, int duration) {
        float target = active ? 1 : 0;
        float v = from[id] + (goal[id]-from[id])*ease(time-since[id],duration);
        if (!enabled) v = target;
        if (!enabled || goal[id] != target) {
            since[id] = time;
            from[id] = v;
            goal[id] = target;
        }
        return v;
    }

    boolean inside(int left,int top,int width,int height) {
        return x>=left && x<left+width && y>=top && y<top+height;
    }

    // 0..47 hover, 48..95 press, 96..120 selection (maze uses 25), 112+ status on other screens.
    float interaction(int id, boolean hot) {
        return .62f*tween(id,hot,145) + .38f*tween(id+48,hot && held,85);
    }
}
