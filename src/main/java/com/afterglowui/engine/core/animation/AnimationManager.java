package com.afterglowui.engine.core.animation;

import com.afterglowui.engine.core.reactive.ReactiveScope;

import java.util.ArrayList;
import java.util.List;

/**
 * Drives all active {@link Animatable}s once per frame. The mount layer calls
 * {@link #tick} with the wall-clock delta; finished animations are dropped from
 * the active set. All value writes happen inside a single reactive batch, so a
 * frame with many advancing animations triggers at most one coalesced
 * recompute pass.
 */
public final class AnimationManager {
    private final List<Animatable> active = new ArrayList<Animatable>();
    private float lastTimeSeconds = Float.NaN;

    /** Register an animatable to be ticked. Idempotent. */
    public void register(Animatable a) {
        if (!active.contains(a)) {
            active.add(a);
        }
    }

    public void unregister(Animatable a) {
        active.remove(a);
    }

    /** Advance all animations to the given absolute time (seconds). */
    public void tickTo(final float nowSeconds) {
        if (Float.isNaN(lastTimeSeconds)) {
            lastTimeSeconds = nowSeconds;
            return;
        }
        final float dt = nowSeconds - lastTimeSeconds;
        lastTimeSeconds = nowSeconds;
        if (Float.isNaN(dt) || dt <= 0f) {
            return;
        }
        ReactiveScope.batch(new Runnable() {
            @Override public void run() {
                List<Animatable> snapshot = new ArrayList<Animatable>(active);
                for (Animatable a : snapshot) {
                    boolean stillRunning = a.tick(dt);
                    if (!stillRunning) {
                        active.remove(a);
                    }
                }
            }
        });
    }

    public int activeCount() {
        return active.size();
    }

    public void clear() {
        active.clear();
    }
}
