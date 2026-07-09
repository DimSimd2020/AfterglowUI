package com.afterglowui.engine.core.reactive;

import java.util.ArrayDeque;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Automatic dependency tracking. When a {@link Computed} or {@link Effect}
 * runs its body, it pushes a fresh collection frame; every reactive read
 * ({@code Readable.get()}) registers its node into the top frame via
 * {@link #track}. Popping the frame yields the exact dependency set.
 *
 * <p>Single-threaded by design (Minecraft client render thread). Call
 * {@link #assertClientThread()} if you need a guard in dev.
 */
public final class Tracker {
    private static final ArrayDeque<Set<ReactiveNode>> STACK = new ArrayDeque<Set<ReactiveNode>>();

    /** Depth guard against runaway reactive cycles (effect → write → effect …). */
    private static int depth = 0;
    private static final int MAX_DEPTH = 100;

    private Tracker() { }

    public static void begin() {
        STACK.addLast(new LinkedHashSet<ReactiveNode>());
    }

    public static Set<ReactiveNode> end() {
        return STACK.removeLast();
    }

    /** Register a node as a dependency of the current tracking frame, if any.
     *  No-op when reads happen outside any tracked scope (e.g. event handlers). */
    public static void track(ReactiveNode node) {
        Set<ReactiveNode> frame = STACK.peekLast();
        if (frame != null) {
            frame.add(node);
        }
    }

    /** Runs {@code body} with tracking suspended, so reads inside do not become
     *  dependencies. Mirrors Solid's {@code untrack}. */
    public static void untracked(Runnable body) {
        STACK.addLast(new LinkedHashSet<ReactiveNode>());
        try {
            body.run();
        } finally {
            STACK.removeLast();
        }
    }

    static void enterRun() {
        if (++depth > MAX_DEPTH) {
            depth = 0;
            throw new IllegalStateException(
                "AfterglowUI reactive cycle detected (depth > " + MAX_DEPTH + "): "
                + "an effect or computed is triggering itself transitively. "
                + "Break the loop or guard the write.");
        }
    }

    static void exitRun() {
        if (depth > 0) depth--;
    }
}
