package com.niuqu.humanverification;

import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RetryGateTest {
    private final RetryGate gate = new RetryGate();

    @Test void zeroCooldownAllowsExactlyOneRetryEvenAtFullChance() {
        var policy = new Policy();
        var rng = new Random(39);
        policy.settings[1] = 0;
        for (int action : new int[]{4, 5, 7}) {
            policy.chance[action] = 100;
            policy.success(1000);
            gate.arm(new RetryGate.Target(action, "input", () -> true));
            assertTrue(gate.consume(action, "input"));
            assertFalse(gate.consume(action, "input"));
            assertTrue(policy.request(action, 1000, rng) >= 0);
        }
    }

    @Test void changingInputOrActionForfeitsRetry() {
        var target = new RetryGate.Target(5, "main", () -> true);
        gate.arm(target);
        assertFalse(gate.consume(5, "off"));
        assertFalse(gate.consume(5, "main"));
        gate.arm(target);
        assertFalse(gate.consume(4, "main"));
        assertFalse(gate.waitingFor(5));
    }

    @Test void losingTargetInvalidatesEvenIfItReturns() {
        boolean[] valid = {true};
        var target = new RetryGate.Target(7, "slot", () -> valid[0]);
        gate.arm(target);
        valid[0] = false;
        gate.validate();
        valid[0] = true;
        assertFalse(gate.consume(7, "slot"));
        gate.arm(target);
        valid[0] = false;
        assertFalse(gate.consume(7, "slot"));
    }
}
