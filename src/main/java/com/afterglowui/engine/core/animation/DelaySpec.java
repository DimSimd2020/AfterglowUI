package com.afterglowui.engine.core.animation;

/**
 * Wraps another spec with a leading delay: holds at {@code from} for
 * {@code delaySeconds}, then plays {@code inner} normally. Lets you stagger
 * animations without changing their internal timing.
 */
public final class DelaySpec implements AnimationSpec {
    private final float delaySeconds;
    private final AnimationSpec inner;

    public DelaySpec(float delaySeconds, AnimationSpec inner) {
        this.delaySeconds = Math.max(0f, delaySeconds);
        this.inner = inner;
    }

    public static DelaySpec of(float delaySeconds, AnimationSpec inner) {
        return new DelaySpec(delaySeconds, inner);
    }

    @Override
    public AnimationSample sample(float time, float from, float to, float startVelocity) {
        if (time < delaySeconds) {
            return new AnimationSample(from, 0f, false);
        }
        return inner.sample(time - delaySeconds, from, to, startVelocity);
    }
}
