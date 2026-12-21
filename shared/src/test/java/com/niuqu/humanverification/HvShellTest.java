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

    @Test void instantModeKeepsBlurIndependent() {
        shell.open(0);
        var off=shell.frame(0,Mode.OFF);
        assertEquals(1,off.alpha());
        assertEquals(BLUR_PASSES,off.passes());
        assertTrue(off.strength()>0);
        shell.close(1);
        assertTrue(shell.frame(1,Mode.OFF).closed());
        assertEquals(0,shell.frame(1,Mode.OFF).strength());
    }
}
