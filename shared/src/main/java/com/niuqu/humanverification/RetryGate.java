package com.niuqu.humanverification;

import java.util.function.BooleanSupplier;

/** One explicit retry of the original action. Never replays input. */
final class RetryGate {
    record Target(int action, Object input, BooleanSupplier valid) {}
    private Target pending;

    void arm(Target target) { pending = target; }
    void clear() { pending = null; }
    void validate() {
        if (pending != null && !pending.valid().getAsBoolean()) clear();
    }
    boolean waitingFor(int action) {
        return pending != null && pending.action() == action;
    }
    boolean consume(int action, Object input) {
        Target target = pending;
        clear();
        return target != null && target.action() == action && target.input().equals(input)
            && target.valid().getAsBoolean();
    }
}
