package com.niuqu.humanverification;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.niuqu.humanverification.HvShell.*;
import static com.niuqu.humanverification.HvTokens.*;

class HvShellTest {
    private final HvShell shell = new HvShell();

    @Test void reverseTwiceWithoutRestarting() {
        shell.open(0);
        var first = shell.frame(70,Mode.FULL);
        assertTrue(first.dy()>0 && first.scale()==1);
        assertTrue(first.group(Group.TITLE)>first.group(Group.NAV));
        assertEquals(0,first.group(Group.FOOTER));
        shell.close(120);
        var back = shell.frame(170,Mode.FULL);
        assertEquals(first,back);
        shell.open(170);
        assertEquals(back,shell.frame(170,Mode.FULL));
        var end = shell.frame(170+MOTION_DURATION,Mode.FULL);
        for (var group : Group.values()) assertEquals(1,end.group(group));
        shell.close(500);
        assertFalse(shell.frame(500+MOTION_DURATION-1,Mode.FULL).closed());
        assertTrue(shell.frame(500+MOTION_DURATION,Mode.FULL).closed());
    }

    @Test void reducedAndInstant() {
        shell.open(0);
        var reduced = shell.frame(MOTION_REDUCED/2,Mode.REDUCED);
        assertTrue(reduced.alpha()>0 && reduced.alpha()<1);
        assertEquals(1,reduced.scale());
        assertEquals(reduced.alpha(), reduced.group(Group.FOOTER));
        assertFalse(reduced.highlight());
        var off = shell.frame(100,Mode.OFF);
        assertEquals(1,off.alpha());
        assertEquals(0,off.passes());
        shell.close(101);
        assertTrue(shell.frame(101,Mode.OFF).closed());
    }

    private Frame windows(int count, double cost) {
        for(int i=0;i<count*PERFORMANCE_WINDOW;i++) shell.sample(cost,1);
        return shell.frame(1000,Mode.FULL);
    }

    @Test void sustainedOverrunsOnlyAndNoAutomaticRecovery() {
        shell.open(0);
        var full = windows(PERFORMANCE_WINDOWS-1,2);
        assertEquals(Quality.FULL,full.quality());
        windows(1,1);
        assertEquals(full,windows(PERFORMANCE_WINDOWS-1,2));
        var low = windows(1,2);
        assertTrue(low.passes()<full.passes() && low.strength()<full.strength());
        assertTrue(low.highlight());
        assertEquals(low,windows(10,0));
        var flat = windows(PERFORMANCE_WINDOWS,2);
        assertFalse(flat.highlight());
        assertEquals(Quality.STATIC_LIGHT,flat.quality());
        assertEquals(Quality.MERGED,windows(PERFORMANCE_WINDOWS,2).quality());
        shell.close(1000);
        var back = shell.frame(1150,Mode.FULL);
        assertEquals(back.group(Group.TITLE),back.group(Group.FOOTER));
        shell.open(1150);
        assertEquals(back,shell.frame(1150,Mode.FULL));
        shell.close(1200);
        shell.open(1600);
        assertEquals(Quality.FULL,shell.frame(1900,Mode.FULL).quality());
    }

    @Test void disabledProtectionAndInvalidTimings() {
        shell.open(0);
        shell.protect(false);
        assertEquals(Quality.FULL,windows(20,2).quality());
        shell.protect(true);
        assertThrows(IllegalArgumentException.class,()->shell.sample(Double.NaN,1));
        assertThrows(IllegalArgumentException.class,()->shell.sample(1,0));
        assertEquals(Quality.LOW_BLUR,windows(PERFORMANCE_WINDOWS,2).quality());
    }
}
