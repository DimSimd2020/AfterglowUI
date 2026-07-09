package com.afterglowui.engine.core.reactive;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * A reactive side effect. Runs its body immediately, tracking dependencies;
 * re-runs whenever any dependency changes. Before every re-run (and on
 * {@link #dispose()}) any registered cleanups run, so subscriptions/timers
 * opened by the body are released deterministically.
 */
public final class Effect implements Subscription {
    private final EffectBody body;
    private final List<Subscription> depSubs = new ArrayList<Subscription>(4);
    private final List<Runnable> cleanups = new ArrayList<Runnable>(2);
    private boolean disposed = false;
    private boolean scheduled = false;

    private final ReactiveNode.Observer onDepChanged = new ReactiveNode.Observer() {
        @Override public void onChanged() {
            if (disposed || scheduled) return;
            scheduled = true;
            ReactiveScope.schedule(new Runnable() {
                @Override public void run() {
                    scheduled = false;
                    if (!disposed) Effect.this.run();
                }
            });
        }
    };

    private final EffectBody.EffectScope scope = new EffectBody.EffectScope() {
        @Override public void onCleanup(Runnable cleanup) {
            cleanups.add(cleanup);
        }
    };

    private Effect(EffectBody body) {
        this.body = body;
        run();
    }

    /** Create and immediately run an effect. Keep the handle to dispose it. */
    public static Effect create(EffectBody body) {
        return new Effect(body);
    }

    private void run() {
        runCleanups();
        clearDeps();
        Tracker.begin();
        Tracker.enterRun();
        try {
            body.run(scope);
        } finally {
            Tracker.exitRun();
            Set<ReactiveNode> deps = Tracker.end();
            for (ReactiveNode dep : deps) {
                depSubs.add(dep.observe(onDepChanged));
            }
        }
    }

    private void runCleanups() {
        if (cleanups.isEmpty()) return;
        // Run in reverse registration order, like nested resource teardown.
        for (int i = cleanups.size() - 1; i >= 0; i--) {
            cleanups.get(i).run();
        }
        cleanups.clear();
    }

    private void clearDeps() {
        for (Subscription s : depSubs) {
            s.dispose();
        }
        depSubs.clear();
    }

    @Override
    public void dispose() {
        if (disposed) return;
        disposed = true;
        runCleanups();
        clearDeps();
    }
}
