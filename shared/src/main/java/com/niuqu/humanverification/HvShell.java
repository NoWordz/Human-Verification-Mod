package com.niuqu.humanverification;

import static com.niuqu.humanverification.HvTokens.*;

/** One monotonic clock per screen. Conditions affect presentation only. */
final class HvShell {
    enum Mode { FULL, OFF }
    enum Group { SHELL, TITLE, NAV, CONTENT, CONTROLS, FOOTER }

    record Frame(float progress, Mode mode, boolean closed) {
        private static float curve(float t) {
            // Quintic smoothstep: zero velocity and acceleration at both endpoints.
            if(t>.5f)return 1-curve(1-t);
            return t*t*t*(10+t*(6*t-15));
        }
        boolean full() { return mode == Mode.FULL; }
        float alpha() { return curve(progress); }
        static float travel(float t){
            // Front-load the displacement, leaving a long, subpixel settling tail.
            // Cubic deceleration with a soft start and zero slope at both ends.
            float u=1-t;
            return 1-u*u*u*(1+3*t);
        }
        float dy() { return full() ? MOTION_TRAVEL * (1 - travel(progress)) : 0; }
        float scale() { return full() ? MOTION_ZOOM + (1 - MOTION_ZOOM) * alpha() : 1; }
        boolean highlight() { return full(); }
        float group(Group group) {return group(group,0);}
        float group(Group group,int index) {
            if (!full() || group == Group.SHELL) return alpha();
            float start = group.ordinal() * MOTION_DELAY + Math.min(index,8)*MOTION_STEP;
            float span = MOTION_DURATION - Group.FOOTER.ordinal() * MOTION_DELAY - 8*MOTION_STEP;
            return travel(Math.clamp((progress * MOTION_DURATION - start) / span, 0f, 1f));
        }
        float groupScale(Group group) {
            if (group == Group.SHELL) return scale();
            return full() ? MOTION_GROUP_ZOOM + (1 - MOTION_GROUP_ZOOM) * group(group) : 1;
        }
        int passes(){return BLUR_PASSES;}
        int downsample(){return BLUR_DOWNSAMPLE;}
        float radius(){return BLUR_RADIUS;}
        float strength(){return alpha()*BLUR_STRENGTH;}
    }

    private long last;
    private static final int UNITS=MOTION_DURATION;
    private int progress;
    private boolean opening;
    private Mode mode = Mode.FULL;

    private void advance(long now) {
        if (mode == Mode.OFF) progress = opening ? UNITS : 0;
        else {
            int delta = Math.clamp(now-last,0,MOTION_DURATION);
            progress = Math.clamp(progress + (opening ? delta : -delta), 0, UNITS);
        }
        last = now;
    }

    void open(long now) {
        if (opening) return;
        advance(now);
        opening = true;
    }

    void close(long now) {
        advance(now);
        opening = false;
    }

    Frame frame(long now, Mode mode) {
        this.mode = java.util.Objects.requireNonNull(mode);
        advance(now);
        return new Frame(progress/(float)UNITS, mode, !opening && progress == 0);
    }

}
