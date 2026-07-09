package com.afterglowui.engine.core.reactive;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Batches reactive notifications. While a batch is open (depth &gt; 0) stale
 * observers are queued instead of run immediately, deduplicated by identity,
 * and flushed once when the outermost batch closes. This collapses N writes in
 * one frame into a single recompute per dependent.
 */
public final class ReactiveScope {
    private static int batchDepth = 0;
    private static final LinkedHashSet<Runnable> PENDING = new LinkedHashSet<Runnable>();

    private ReactiveScope() { }

    public static void batch(Runnable block) {
        batchDepth++;
        try {
            block.run();
        } finally {
            batchDepth--;
            if (batchDepth == 0) {
                flush();
            }
        }
    }

    /** Schedule a notification. Runs immediately outside a batch, else queued. */
    public static void schedule(Runnable effect) {
        if (batchDepth > 0) {
            PENDING.add(effect);
        } else {
            effect.run();
        }
    }

    private static void flush() {
        // Copy-and-clear so effects scheduling new work re-enter cleanly.
        while (!PENDING.isEmpty()) {
            List<Runnable> toRun = new ArrayList<Runnable>(PENDING);
            PENDING.clear();
            for (Runnable r : toRun) {
                r.run();
            }
        }
    }
}
