package com.afterglowui.engine.core.animation;

import com.afterglowui.engine.core.reactive.Readable;
import com.afterglowui.engine.core.reactive.ReactiveNode;
import com.afterglowui.engine.core.reactive.Signal;
import com.afterglowui.engine.core.reactive.Subscription;

/**
 * A float value that animates toward a target over time. It IS a reactive
 * {@link Readable}, so reading {@code value()} inside a widget's measure/draw
 * registers a dependency and the UI re-renders automatically as the animation
 * advances — no manual invalidation.
 *
 * <p>Retargeting mid-flight carries the current velocity into the new spec, so
 * springs hand off smoothly. The {@link AnimationManager} ticks it each frame.
 */
public final class Animatable implements Readable<Float> {
    private final Signal<Float> signal;

    private AnimationSpec spec;
    private float from;
    private float to;
    private float startVelocity;
    private float currentVelocity;
    private float elapsed;
    private boolean running;
    private AnimationManager manager;

    public Animatable(float initial) {
        this.signal = Signal.of(initial);
        this.to = initial;
        this.from = initial;
    }

    public void setManager(AnimationManager manager) {
        this.manager = manager;
    }

    /** Begin animating to {@code target} using {@code spec}, preserving the
     *  current velocity for a seamless handoff. */
    public void animateTo(float target, AnimationSpec spec) {
        this.from = signal.peek();
        this.to = target;
        this.spec = spec;
        this.startVelocity = currentVelocity;
        this.elapsed = 0f;
        this.running = true;
        if (manager != null) {
            manager.register(this);
        }
    }

    /** Jump immediately to a value, cancelling any running animation. */
    public void snapTo(float value) {
        this.running = false;
        this.currentVelocity = 0f;
        this.from = value;
        this.to = value;
        signal.set(value);
    }

    public boolean isRunning() {
        return running;
    }

    public float target() {
        return to;
    }

    /** Advance by {@code dt} seconds. Returns true while still animating. */
    public boolean tick(float dt) {
        if (!running || spec == null) {
            return false;
        }
        elapsed += dt;
        AnimationSample s = spec.sample(elapsed, from, to, startVelocity);
        currentVelocity = s.velocity;
        signal.set(s.value);
        if (s.finished) {
            running = false;
            currentVelocity = 0f;
        }
        return running;
    }

    /** Reactive value (registers a dependency when read in a tracked scope). */
    public float value() {
        return signal.get();
    }

    @Override public Float get() { return signal.get(); }
    @Override public Float peek() { return signal.peek(); }
    @Override public Subscription observe(ReactiveNode.Observer observer) {
        return signal.observe(observer);
    }
}
