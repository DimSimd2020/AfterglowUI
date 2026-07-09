package com.afterglowui.engine.core.animation;

/**
 * Result of sampling an animation at a point in time: the current value, the
 * current velocity (units per second), and whether the animation has settled.
 * Carrying velocity is what lets a spring be interrupted and retargeted
 * smoothly — the missing piece in Luminous's spring.
 */
public final class AnimationSample {
    public final float value;
    public final float velocity;
    public final boolean finished;

    public AnimationSample(float value, float velocity, boolean finished) {
        this.value = value;
        this.velocity = velocity;
        this.finished = finished;
    }
}
