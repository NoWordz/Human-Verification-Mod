package com.niuqu.humanverification;

import static com.niuqu.humanverification.HvTokens.*;

/** One monotonic clock per screen. Conditions affect presentation only. */
final class HvShell {
    enum Mode { FULL, REDUCED, OFF }
    enum Group { SHELL, TITLE, NAV, CONTENT, CONTROLS, FOOTER }
    enum Quality { FULL, LOW_BLUR, STATIC_LIGHT, MERGED }

    record Frame(float progress, Mode mode, Quality quality, boolean closed) {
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
        boolean highlight() { return full() && quality.ordinal() < Quality.STATIC_LIGHT.ordinal(); }
        float group(Group group) {return group(group,0);}
        float group(Group group,int index) {
            if (!full() || quality == Quality.MERGED || group == Group.SHELL) return alpha();
            float start = group.ordinal() * MOTION_DELAY + Math.min(index,8)*MOTION_STEP;
            float span = MOTION_DURATION - Group.FOOTER.ordinal() * MOTION_DELAY - 8*MOTION_STEP;
            return travel(Math.clamp((progress * MOTION_DURATION - start) / span, 0f, 1f));
        }
        float groupScale(Group group) {
            if (group == Group.SHELL) return scale();
            return full() ? MOTION_GROUP_ZOOM + (1 - MOTION_GROUP_ZOOM) * group(group) : 1;
        }
        private boolean low() { return !full() || quality != Quality.FULL; }
        int passes() { return mode == Mode.OFF ? 0 : low() ? BLUR_LOW_PASSES : BLUR_PASSES; }
        int downsample() { return low() ? BLUR_LOW_DOWNSAMPLE : BLUR_DOWNSAMPLE; }
        float radius() { return low() ? BLUR_LOW_RADIUS : BLUR_RADIUS; }
        float strength() { return passes() == 0 ? 0 : alpha() * (low() ? BLUR_LOW_STRENGTH : BLUR_STRENGTH); }
    }

    private long last;
    private static final int UNITS=MOTION_DURATION*MOTION_REDUCED;
    private int progress;
    private boolean opening, protection = true;
    private Mode mode = Mode.FULL;
    private Quality quality = Quality.FULL;
    private int samples, over;
    private double total, budget;

    private void advance(long now) {
        if (mode == Mode.OFF) progress = opening ? UNITS : 0;
        else {
            int delta = Math.clamp(now-last,0,MOTION_DURATION)*(mode==Mode.FULL?MOTION_REDUCED:MOTION_DURATION);
            progress = Math.clamp(progress + (opening ? delta : -delta), 0, UNITS);
        }
        last = now;
    }

    void open(long now) {
        if (opening) return;
        advance(now);
        if (progress == 0) {
            quality = Quality.FULL;
            resetWindow();
        }
        opening = true;
    }

    void close(long now) {
        advance(now);
        opening = false;
    }

    Frame frame(long now, Mode mode) {
        this.mode = java.util.Objects.requireNonNull(mode);
        advance(now);
        return new Frame(progress/(float)UNITS, mode, quality, !opening && progress == 0);
    }

    void protect(boolean enabled) {
        if (enabled != protection) resetWindow();
        protection = enabled;
    }

    private void resetWindow() {
        samples = over = 0;
        total = budget = 0;
    }

    /** Positive frame-time budget; measured overhead may be negative after baseline subtraction. */
    void sample(double extraMs, double budgetMs) {
        if (!Double.isFinite(extraMs) || !Double.isFinite(budgetMs) || budgetMs <= 0)
            throw new IllegalArgumentException("Invalid frame timing");
        if (!opening || !protection || mode == Mode.OFF || quality == Quality.MERGED) return;
        if (budget != budgetMs) resetWindow();
        budget = budgetMs;
        total += extraMs;
        if (++samples < PERFORMANCE_WINDOW) return;
        over = total / samples > budget ? over + 1 : 0;
        samples = 0;
        total = 0;
        if (over == PERFORMANCE_WINDOWS) {
            quality = Quality.values()[quality.ordinal() + 1];
            over = 0;
        }
    }
}
